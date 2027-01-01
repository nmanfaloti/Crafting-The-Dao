package net.ctd.ctdmod.forge;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.ctd.ctdmod.forge.trial.Heating;
import net.ctd.ctdmod.forge.trial.Pouring;
import net.ctd.ctdmod.forge.trial.Quenching;
import net.ctd.ctdmod.forge.trial.Shaping;
import net.ctd.ctdmod.forge.trial.Trial;
import net.ctd.ctdmod.forge.trial.Veins;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.forge.weapon.Workmanship;
import net.ctd.ctdmod.forge.weapon.Workmanship.Stat;
import net.ctd.ctdmod.minigame.MiniGame;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.minigame.MiniGameStatus;
import net.ctd.ctdmod.minigame.MiniGameType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * One stay of a {@link Billet} at a station, one {@link Trial} after the other: at the hearth the metals melt; on the anvil the
 * metal is poured, shaped, and its veins of Qi are opened from Heavenly on; in the water it is quenched and born. A smith who shaped it well may fold the metal and shape it
 * again, harder, for a stronger weapon. Mistakes cost ranks; when the elements fight they also add up until everything explodes.
 */
public final class ForgingGame implements MiniGame<ForgingGame.State> {
    public enum Stage {
        MELTING, POURING, SHAPING, CHOICE, VEINS, QUENCHING, EXPLODING, OVER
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
     * @param quality of the weapon as it is now, 0 to 1
     * @param made    the finished weapon, empty before
     */
    public record State(Stage stage, @Nullable Trial.View view, int weapon, int rank, int folds, int reds, int maxReds, boolean mastered, float quality, ItemStack made) {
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
            buf.writeFloat(s.quality);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, s.made);
        }, buf -> {
            Stage stage = buf.readEnum(Stage.class);
            Trial.View view = switch (stage) {
                case MELTING -> Heating.View.read(buf);
                case POURING -> Pouring.View.read(buf);
                case SHAPING -> Shaping.View.read(buf);
                case VEINS -> Veins.View.read(buf);
                case QUENCHING -> Quenching.View.read(buf);
                default -> null;
            };
            return new State(stage, view, buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readBoolean(), buf.readFloat(),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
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
    private static final int RESULT_TIME = 260;

    private static final float WELL_SHAPED = 0.6f;
    private static final float SPOILT_FOLD = 0.75f;
    /** Quality under which one rank is lost, then two. */
    private static final float ONE_RANK_LOST = 0.6f;
    private static final float TWO_RANKS_LOST = 0.33f;
    public static final float MASTERPIECE = 0.9f;
    private static final float FOLDED = 0.05f;
    private static final float MASTERED = 0.1f;
    private static final float CONFLICT = 0.08f;

    private final SpiritWeaponItem weapon;
    private final Billet billet;
    private final ForgeElement element;
    private final ForgeConditions conditions;
    private final RandomSource random;
    private final Consumer<Event> events;
    /** Of each trial by the order of its stage; 1 until it is played, 0 when the smith leaves it. */
    private final float[] scores;

    private Stage stage;
    private Trial trial;
    private int wait = LEAD_IN;
    private int folds;
    private boolean folding;
    private int reds;
    private boolean started;
    private boolean finished;
    private ItemStack made = ItemStack.EMPTY;

    /**
     * @param first  what is played first: the melting at the hearth, the pouring on the anvil, or the quench
     * @param metals to melt, from the first to the last; only for the hearth
     */
    public ForgingGame(Billet billet, Stage first, List<ItemStack> metals, ForgeConditions conditions, RandomSource random, Consumer<Event> events) {
        this.billet = billet;
        this.weapon = billet.result();
        this.element = billet.element().orElse(ForgeElement.METAL);
        this.conditions = conditions;
        this.random = random;
        this.events = events;
        this.scores = new float[billet.scores().size()];
        for (int i = 0; i < scores.length; i++) {
            scores[i] = billet.scores().get(i);
        }
        this.folds = billet.folds();
        this.reds = billet.reds();
        this.stage = first;
        this.trial = trial(first, metals);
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
                if (finished) {
                    return MiniGameStatus.COMPLETED;
                }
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
            if (folding) {
                begin(Stage.SHAPING);
            } else {
                openVeins();
            }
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
            case MELTING -> finished = true;
            case POURING -> begin(Stage.SHAPING);
            case SHAPING -> {
                if (score >= WELL_SHAPED && folds < conditions.folds()) {
                    begin(Stage.CHOICE);
                } else {
                    openVeins();
                }
            }
            case VEINS -> finished = true;
            default -> begin(Stage.OVER);
        }
    }

    /** The last thing done on the anvil, for the ranks that have veins. */
    private void openVeins() {
        if (target() >= Veins.FIRST_RANK) {
            begin(Stage.VEINS);
        } else {
            finished = true;
        }
    }

    private void begin(Stage next) {
        stage = next;
        wait = next == Stage.OVER ? RESULT_TIME : next == Stage.CHOICE ? CHOICE_LEAD_IN : LEAD_IN;
        trial = trial(next, List.of());
        if (next == Stage.OVER) {
            events.accept(Event.DONE);
        }
    }

    @Nullable
    private Trial trial(Stage of, List<ItemStack> metals) {
        return switch (of) {
            case MELTING -> new Heating(metals, target(), conditions, random, this::onTrial);
            case POURING -> new Pouring(weapon.kind(), target(), conditions, random, this::onTrial);
            case SHAPING -> new Shaping(weapon.kind(), target(), folding ? folds + 1 : 0, conditions, random, this::onTrial);
            case VEINS -> new Veins(element, target(), conditions, random, this::onTrial);
            case QUENCHING -> new Quenching(target(), conditions, this::onTrial);
            default -> null;
        };
    }

    /** The metal as it leaves the station. */
    public Billet billet() {
        List<Float> all = new ArrayList<>();
        for (float score : scores) {
            all.add(Mth.clamp(score, 0, 1));
        }
        return new Billet(billet.weapon(), billet.element(), all, folds, reds, billet.flame(), billet.power(), stage != Stage.MELTING);
    }

    /** The smith left: what was not finished at this station counts as ruined, or leaving would undo mistakes. */
    public void giveUp() {
        int last = (stage == Stage.MELTING ? Stage.MELTING : stage == Stage.QUENCHING ? Stage.QUENCHING : Stage.VEINS).ordinal();
        for (int i = stage.ordinal(); i <= last; i++) {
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

    public float quality() {
        float quality = 0.2f * scores[Stage.MELTING.ordinal()] + 0.15f * scores[Stage.POURING.ordinal()] + 0.4f * scores[Stage.SHAPING.ordinal()];
        quality += 0.2f * scores[Stage.QUENCHING.ordinal()];
        float whole = 0.95f;
        if (target() >= Veins.FIRST_RANK) {
            quality += 0.2f * scores[Stage.VEINS.ordinal()];
            whole += 0.2f;
        }
        return Mth.clamp(quality / whole + (conditions.mastered() ? CONFLICT : conditions.maxReds() > 0 ? -CONFLICT : 0), 0, 1);
    }

    /** Whether the flame kept the materials whole in the explosion. */
    boolean spares() {
        return random.nextFloat() < conditions.flame().gifts().spared();
    }

    /** Rank of the weapon as it is now. */
    public WeaponRank rank() {
        float quality = quality();
        return ForgeWeapons.of(weapon.kind(), WeaponRank.values()[Math.max(0, target() - (quality >= ONE_RANK_LOST ? 0 : quality >= TWO_RANKS_LOST ? 1 : 2))]).rank();
    }

    /** What each trial gave the weapon. {@code quenchedIn}: the element it took, or null; {@code mastery}: how much further than usual the best goes. */
    public Workmanship work(@Nullable ForgeElement quenchedIn, String smith, float mastery) {
        float quality = quality();
        ForgeFlame.Gifts gifts = conditions.flame().gifts();
        return new Workmanship(quality,
                Stat.DAMAGE.of(scores[Stage.SHAPING.ordinal()], mastery) + FOLDED * folds + (conditions.mastered() ? MASTERED : 0) + gifts.damage(),
                Stat.GUARD.of((scores[Stage.MELTING.ordinal()] + scores[Stage.POURING.ordinal()]) / 2, mastery) + gifts.guard(),
                Stat.SPEED.of(scores[Stage.QUENCHING.ordinal()], mastery) + gifts.speed(),
                Stat.RECHARGE.of(target() >= Veins.FIRST_RANK ? scores[Stage.VEINS.ordinal()] : -1, mastery) + gifts.recharge(),
                Workmanship.engrave(rank(), quality, quenchedIn, conditions.climate(), gifts, random), smith, conditions.flame().id());
    }

    /** Shows the smith the weapon they made, before the end. */
    void show(ItemStack weapon) {
        made = weapon;
    }

    ItemStack made() {
        return made;
    }

    /** Where the last gesture was on the piece, from the handle (0) to the tip (1). */
    public float along() {
        return trial == null ? 0.5f : trial.along();
    }

    /** How close the explosion is, 0 to 1. */
    public float danger() {
        return conditions.maxReds() == 0 ? 0 : Math.min(1, (float) reds / conditions.maxReds());
    }

    @Override
    public State state() {
        return new State(stage, trial == null ? null : trial.view(), weapon.code(), rank().ordinal(), folds, reds, conditions.maxReds(), conditions.mastered(), quality(), made);
    }
}
