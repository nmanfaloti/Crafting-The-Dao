package net.ctd.ctdmod.forge;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.ctd.ctdmod.forge.trial.Melting;
import net.ctd.ctdmod.forge.trial.Quenching;
import net.ctd.ctdmod.forge.trial.Shaping;
import net.ctd.ctdmod.forge.trial.Trial;
import net.ctd.ctdmod.forge.trial.Veins;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.minigame.MiniGame;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.minigame.MiniGameStatus;
import net.ctd.ctdmod.minigame.MiniGameType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;

/**
 * Forging a weapon, one {@link Trial} after the other: the metals are melted, the piece is shaped, its veins of Qi are
 * opened from Heavenly on, and it is quenched from Earthly on. A smith who shaped it well may fold the metal and shape it
 * again, harder, for a stronger weapon. Mistakes cost ranks; when the elements fight they also add up until everything explodes.
 */
public final class ForgingGame implements MiniGame<ForgingGame.State> {
    public enum Stage {
        MELTING, SHAPING, CHOICE, VEINS, QUENCHING, EXPLODING, OVER
    }

    /** What the world sees of the game. The first three are the ones of {@link Trial.Event}. */
    public enum Event {
        PERFECT, GOOD, MISS, FUSE, DONE
    }

    /**
     * What the screen shows.
     *
     * @param view of the current trial, null between them
     * @param rank the weapon would have if nothing more went wrong
     */
    public record State(Stage stage, @Nullable Trial.View view, int weapon, int rank, int folds, int reds, int maxReds, boolean mastered) {
        public static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.of((buf, s) -> {
            buf.writeEnum(s.stage);
            if (s.view != null) {
                s.view.write(buf);
            }
            buf.writeByte(s.weapon);
            buf.writeByte(s.rank);
            buf.writeByte(s.folds);
            buf.writeByte(s.reds);
            buf.writeByte(s.maxReds);
            buf.writeBoolean(s.mastered);
        }, buf -> {
            Stage stage = buf.readEnum(Stage.class);
            Trial.View view = switch (stage) {
                case MELTING -> Melting.View.read(buf);
                case SHAPING -> Shaping.View.read(buf);
                case VEINS -> Veins.View.read(buf);
                case QUENCHING -> Quenching.View.read(buf);
                default -> null;
            };
            return new State(stage, view, buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readBoolean());
        });
    }

    /** Ticks during which the metal goes mad before the explosion. */
    public static final int FUSE = 16;
    /** Value of {@link MiniGameInput#CHOICE}: fold the metal again, or go on. */
    public static final int FOLD = 0;
    public static final int KEEP = 1;

    /** Ticks to read what comes before each trial, before a choice counts, and at the end. */
    private static final int LEAD_IN = 24;
    private static final int CHOICE_LEAD_IN = 12;
    private static final int RESULT_TIME = 50;

    private static final float WELL_SHAPED = 0.6f;
    private static final float SPOILT_FOLD = 0.75f;
    /** Quality under which one rank is lost, then two. */
    private static final float ONE_RANK_LOST = 0.6f;
    private static final float TWO_RANKS_LOST = 0.33f;
    private static final float MASTERPIECE = 0.9f;
    private static final float CONFLICT = 0.08f;

    private final SpiritWeaponItem weapon;
    private final ForgeElement element;
    private final ForgeConditions conditions;
    private final RandomSource random;
    private final Consumer<Event> events;
    /** Of each trial by the order of its stage; 1 until it is played, 0 when the smith leaves it. */
    private final float[] scores = {1, 1, 0, 1, 1};

    private Stage stage = Stage.MELTING;
    private Trial trial;
    private int wait = LEAD_IN;
    private int folds;
    private boolean folding;
    private int reds;
    private boolean started;

    /** @param element of the material the smith chose, or null */
    public ForgingGame(SpiritWeaponItem weapon, List<Melting.Metal> metals, @Nullable ForgeElement element, ForgeConditions conditions,
            RandomSource random, Consumer<Event> events) {
        this.weapon = weapon;
        this.element = element == null ? ForgeElement.METAL : element;
        this.conditions = conditions;
        this.random = random;
        this.events = events;
        this.trial = new Melting(metals, target(), conditions, random, this::onTrial);
    }

    private int target() {
        return weapon.rank().ordinal();
    }

    @Override
    public MiniGameType<State> type() {
        return Forge.FORGING.get();
    }

    @Override
    public MiniGameStatus tick() {
        if (wait > 0) {
            wait--;
        } else if (stage == Stage.EXPLODING) {
            return MiniGameStatus.FAILED;
        } else if (stage == Stage.OVER) {
            return MiniGameStatus.COMPLETED;
        } else if (trial != null) {
            trial.tick();
            if (stage != Stage.EXPLODING && trial.isOver()) {
                endTrial();
            }
        }
        return MiniGameStatus.RUNNING;
    }

    @Override
    public void onInput(UUID player, MiniGameInput input) {
        if (trial != null) {
            trial.onInput(input);
        } else if (stage == Stage.CHOICE && wait == 0 && input.isPress(MiniGameInput.CHOICE)) {
            folding = input.value() == FOLD;
            begin(folding ? Stage.SHAPING : afterShaping());
        }
    }

    private void onTrial(Trial.Event event) {
        started = true;
        if (event == Trial.Event.PERFECT) {
            reds = Math.max(0, reds - 1);
        } else if (event == Trial.Event.MISS) {
            reds++;
        }
        events.accept(Event.values()[event.ordinal()]);
        if (conditions.maxReds() > 0 && reds >= conditions.maxReds()) {
            trial = null;
            stage = Stage.EXPLODING;
            wait = FUSE;
            events.accept(Event.FUSE);
        }
    }

    private void endTrial() {
        started = true;
        float score = trial.score();
        if (folding) {
            folds += score >= WELL_SHAPED ? 1 : 0;
            scores[stage.ordinal()] *= score >= WELL_SHAPED ? 1 : SPOILT_FOLD;
        } else {
            scores[stage.ordinal()] = score;
        }
        switch (stage) {
            case MELTING -> begin(Stage.SHAPING);
            case SHAPING -> begin(score >= WELL_SHAPED && folds < conditions.folds() ? Stage.CHOICE : afterShaping());
            case VEINS -> begin(Stage.QUENCHING);
            default -> begin(Stage.OVER);
        }
    }

    private Stage afterShaping() {
        return target() >= Veins.FIRST_RANK ? Stage.VEINS : target() >= Quenching.FIRST_RANK ? Stage.QUENCHING : Stage.OVER;
    }

    private void begin(Stage next) {
        stage = next;
        wait = next == Stage.OVER ? RESULT_TIME : next == Stage.CHOICE ? CHOICE_LEAD_IN : LEAD_IN;
        trial = switch (next) {
            case SHAPING -> new Shaping(weapon.kind(), target(), folding ? folds + 1 : 0, conditions, random, this::onTrial);
            case VEINS -> new Veins(element, target(), conditions, random, this::onTrial);
            case QUENCHING -> new Quenching(target(), conditions, this::onTrial);
            default -> null;
        };
        if (next == Stage.OVER) {
            events.accept(Event.DONE);
        }
    }

    /** The smith left: what was not finished counts as ruined, or leaving would undo mistakes. */
    public void giveUp() {
        for (int i = stage.ordinal(); i < scores.length; i++) {
            scores[i] = 0;
        }
    }

    /** Whether the metal was touched at all. */
    public boolean isStarted() {
        return started;
    }

    public Stage stage() {
        return stage;
    }

    public boolean isExploding() {
        return stage == Stage.EXPLODING;
    }

    public SpiritWeaponItem weapon() {
        return weapon;
    }

    public ForgeElement element() {
        return element;
    }

    private float quality() {
        float quality = 0.3f * scores[Stage.MELTING.ordinal()] + 0.4f * scores[Stage.SHAPING.ordinal()];
        float whole = 0.7f;
        if (target() >= Veins.FIRST_RANK) {
            quality += 0.2f * scores[Stage.VEINS.ordinal()];
            whole += 0.2f;
        }
        if (target() >= Quenching.FIRST_RANK) {
            quality += 0.2f * scores[Stage.QUENCHING.ordinal()];
            whole += 0.2f;
        }
        return quality / whole + (conditions.mastered() ? CONFLICT : conditions.maxReds() > 0 ? -CONFLICT : 0);
    }

    /** Rank of the weapon as it is now. */
    public WeaponRank rank() {
        float quality = quality();
        return WeaponRank.values()[Math.max(0, target() - (quality >= ONE_RANK_LOST ? 0 : quality >= TWO_RANKS_LOST ? 1 : 2))];
    }

    /** What the weapon hits harder than another of its rank (0.1 = 10 %). */
    public float bonus() {
        return 0.05f * folds + (conditions.mastered() ? 0.1f : 0) + (quality() >= MASTERPIECE ? 0.05f : 0);
    }

    /** How close the explosion is, 0 to 1. */
    public float danger() {
        return conditions.maxReds() == 0 ? 0 : Math.min(1, (float) reds / conditions.maxReds());
    }

    @Override
    public State state() {
        return new State(stage, trial == null ? null : trial.view(), weapon.code(), rank().ordinal(), folds, reds, conditions.maxReds(), conditions.mastered());
    }
}
