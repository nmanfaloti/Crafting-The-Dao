package net.ctd.ctdmod.alchemy;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.alchemy.flame.FlameInfluence;
import net.ctd.ctdmod.minigame.MiniGame;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.minigame.MiniGameStatus;
import net.ctd.ctdmod.minigame.MiniGameType;
import net.ctd.ctdmod.minigame.MiniGameTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The alchemy refining mini-game, "Le Souffle du Chaudron".
 * <p>
 * Holding the main control raises the temperature, releasing it lets the temperature fall. A
 * target zone drifts up and down:
 * <ul>
 * <li>green (stable): the refining progresses;</li>
 * <li>blue (too cold): the refining is paused;</li>
 * <li>red (too hot): impurities appear, and after {@link RefiningProfile#explosionTicks()} ticks
 * in a row the cauldron explodes ({@link MiniGameStatus#FAILED}).</li>
 * </ul>
 * The stages follow each other:
 * <ol>
 * <li>Extraction: the first half of the heating (wide, slow zone);</li>
 * <li>Fusion: the fire rests while the ingredients, floating over the pot, are sent back in order (see {@link FusionOrder});</li>
 * <li>Condensation: the second half of the heating (narrow, fast zone);</li>
 * <li>Opening: the lid is lifted at the right moment (see {@link OpeningGesture}).</li>
 * </ol>
 * Higher pill ranks make the zone narrower and faster. The grade comes from the share of time spent
 * in the green zone, ticks in the red zone counting double, less a penalty per mistake of the Fusion.
 * <p>
 * All numbers come from the recipe's {@link RefiningProfile}; the {@link AlchemyFlame} speeds up
 * the refining or slows down the temperature. Several players can share the cauldron: the
 * temperature rises while any of them heats.
 */
public final class RefiningGame implements MiniGame<RefiningGame.State> {
    public enum Stage {
        EXTRACTION, FUSION, CONDENSATION, OPENING;

        /** Whether the players control the temperature. */
        public boolean isHeated() {
            return this == EXTRACTION || this == CONDENSATION;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Zone {
        COLD, STABLE, HOT
    }

    /** The Fusion as one player sees it; empty outside this stage. */
    public record FusionView(BlockPos pos, List<FusionOrder.Step> steps, int mistakes) {
        static final FusionView NONE = new FusionView(BlockPos.ZERO, List.of(), 0);

        private static final StreamCodec<RegistryFriendlyByteBuf, FusionOrder.Step> STEP_CODEC = StreamCodec.composite(
                ItemStack.OPTIONAL_STREAM_CODEC, FusionOrder.Step::stack,
                ByteBufCodecs.BOOL, FusionOrder.Step::added,
                FusionOrder.Step::new);

        static final StreamCodec<RegistryFriendlyByteBuf, FusionView> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, FusionView::pos,
                STEP_CODEC.apply(ByteBufCodecs.list()), FusionView::steps,
                ByteBufCodecs.VAR_INT, FusionView::mistakes,
                FusionView::new);
    }

    /** @param pills pills drawn, 0 until the lid is lifted */
    public record OpeningView(float needle, float zoneCenter, float zoneWidth, boolean ready, int pills, int maxPills) {
        static final StreamCodec<ByteBuf, OpeningView> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, OpeningView::needle,
                ByteBufCodecs.FLOAT, OpeningView::zoneCenter,
                ByteBufCodecs.FLOAT, OpeningView::zoneWidth,
                ByteBufCodecs.BOOL, OpeningView::ready,
                ByteBufCodecs.VAR_INT, OpeningView::pills,
                ByteBufCodecs.VAR_INT, OpeningView::maxPills,
                OpeningView::new);
    }

    /**
     * What the client needs to draw the game.
     *
     * @param danger how close the cauldron is to exploding, from 0 to 1
     */
    public record State(float temperature, float zoneCenter, float zoneWidth, float progress, float mastery,
            float danger, Stage stage, boolean heating, FusionView fusion, OpeningView opening) {

        private static final StreamCodec<ByteBuf, Stage> STAGE_CODEC =
                ByteBufCodecs.VAR_INT.map(i -> Stage.values()[i], Stage::ordinal);

        public static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.of(
                (buf, s) -> {
                    buf.writeFloat(s.temperature());
                    buf.writeFloat(s.zoneCenter());
                    buf.writeFloat(s.zoneWidth());
                    buf.writeFloat(s.progress());
                    buf.writeFloat(s.mastery());
                    buf.writeFloat(s.danger());
                    STAGE_CODEC.encode(buf, s.stage());
                    buf.writeBoolean(s.heating());
                    FusionView.STREAM_CODEC.encode(buf, s.fusion());
                    OpeningView.STREAM_CODEC.encode(buf, s.opening());
                },
                buf -> new State(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                        buf.readFloat(), STAGE_CODEC.decode(buf), buf.readBoolean(),
                        FusionView.STREAM_CODEC.decode(buf), OpeningView.STREAM_CODEC.decode(buf)));

        public Zone zone() {
            return zoneOf(temperature, zoneCenter, zoneWidth);
        }
    }

    /** The cauldron can share the refining with up to this many players. */
    private static final int MAX_PLAYERS = 4;
    /** Ticks between the last ingredient of the Fusion and the Condensation. */
    private static final int SETTLE_TIME = 15;

    private final RefiningProfile profile;
    private final int rank;
    private final Supplier<FlameInfluence> flame;
    /** How much wider the cauldron makes the green zone (0.1 = +10 %). */
    private final float greenZoneBonus;
    private final float requiredProgress;
    private final Set<UUID> heaters = new HashSet<>();
    private final Predicate<UUID> knowsRecipe;
    private final BlockPos pos;
    private final FusionOrder fusion;
    private final OpeningGesture opening;

    private Stage stage = Stage.EXTRACTION;
    private int settleTicks;

    private float temperature;
    private float phase;
    private float greenProgress;
    private int greenTicks;
    private int totalTicks;
    private int hotTicks;
    private int hotStreak;

    /** A refining of heat only, without Fusion nor Opening. */
    public RefiningGame(RefiningProfile profile, int requiredTicks, int rank, AlchemyFlame flame, float greenZoneBonus) {
        this(new RefiningSetup(profile, requiredTicks, rank, flame::influence, greenZoneBonus, BlockPos.ZERO, List.of(), 0,
                player -> false));
    }

    public RefiningGame(RefiningSetup setup) {
        this.profile = setup.profile();
        this.requiredProgress = Math.max(1, setup.requiredTicks());
        this.rank = Mth.clamp(setup.rank(), 1, 4);
        this.flame = setup.flame();
        this.greenZoneBonus = Math.max(0f, setup.greenZoneBonus());
        this.knowsRecipe = setup.knowsRecipe();
        this.pos = setup.pos();
        this.fusion = new FusionOrder(setup.order());
        this.opening = new OpeningGesture(setup.maxPills(), profile.openingSpeed() * rankSpeed(),
                profile.openingWidth() * (1f + greenZoneBonus));
        coolBelowZone();
    }

    /** Puts the temperature just below the zone, so that the player has to heat a little first. */
    private void coolBelowZone() {
        temperature = Math.max(0f, zoneCenter() - zoneWidth() / 2f - 0.05f);
        hotStreak = 0;
    }

    @Override
    public MiniGameType<State> type() {
        return MiniGameTypes.ALCHEMY_REFINING.get();
    }

    @Override
    public int maxPlayers() {
        return MAX_PLAYERS;
    }

    @Override
    public MiniGameStatus tick() {
        return switch (stage) {
            case EXTRACTION, CONDENSATION -> tickHeat();
            case FUSION -> {
                // The last ingredient has to fall in
                if (fusion.isComplete() && ++settleTicks >= SETTLE_TIME) {
                    enter(Stage.CONDENSATION);
                }
                yield MiniGameStatus.RUNNING;
            }
            case OPENING -> opening.tick() ? MiniGameStatus.COMPLETED : MiniGameStatus.RUNNING;
        };
    }

    private MiniGameStatus tickHeat() {
        totalTicks++;
        FlameInfluence influence = flame.get();
        float rate = isHeating() ? profile.heatRate() : -profile.coolRate();
        temperature = Mth.clamp(temperature + rate * influence.temperature(), 0f, 1f);
        float speed = stage == Stage.EXTRACTION ? profile.extractionSpeed() : profile.condensationSpeed();
        phase += speed * rankSpeed() * influence.zoneSpeed();

        switch (zoneOf(temperature, zoneCenter(), zoneWidth())) {
            case STABLE -> {
                greenTicks++;
                greenProgress += influence.progress();
                hotStreak = 0;
            }
            case COLD -> hotStreak = 0;
            case HOT -> {
                hotTicks++;
                hotStreak++;
                if (hotStreak >= profile.explosionTicks()) {
                    return MiniGameStatus.FAILED;
                }
            }
        }
        if (stage == Stage.EXTRACTION && greenProgress * 2 >= requiredProgress) {
            enter(fusion.isNeeded() ? Stage.FUSION : Stage.CONDENSATION);
        } else if (greenProgress >= requiredProgress) {
            // A failed brew has nothing to open
            if (!opening.isNeeded() || grade() == 0) {
                return MiniGameStatus.COMPLETED;
            }
            enter(Stage.OPENING);
        }
        return MiniGameStatus.RUNNING;
    }

    private void enter(Stage next) {
        boolean rested = !stage.isHeated();
        stage = next;
        if (next.isHeated()) {
            if (rested) {
                coolBelowZone();
            }
        } else {
            heaters.clear();                                     // keys must be pressed again afterwards
        }
    }

    @Override
    public void onInput(UUID player, MiniGameInput input) {
        if (stage == Stage.OPENING && input.isPress(MiniGameInput.PRIMARY)) {
            opening.open();
        } else if (stage == Stage.FUSION && input.isPress(MiniGameInput.CHOICE)) {
            fusion.pick((int) input.value());
        } else if (stage.isHeated() && input.isPress(MiniGameInput.PRIMARY)) {
            heaters.add(player);
        } else if (input.isRelease(MiniGameInput.PRIMARY)) {
            heaters.remove(player);
        }
    }

    @Override
    public void onLeave(UUID player) {
        heaters.remove(player);
    }

    @Override
    public State state() {
        return state(false);
    }

    @Override
    public State stateFor(UUID viewer) {
        return state(knowsRecipe.test(viewer));
    }

    private State state(boolean showOrder) {
        return new State(temperature, zoneCenter(), zoneWidth(), progress(), mastery(),
                (float) hotStreak / profile.explosionTicks(), stage, isHeating(),
                stage == Stage.FUSION ? new FusionView(pos, fusion.steps(showOrder), fusion.mistakes()) : FusionView.NONE,
                new OpeningView(opening.needle(), opening.zoneCenter(), opening.zoneWidth(), opening.isReady(),
                        opening.pills(), opening.maxPills()));
    }

    public FusionOrder fusion() {
        return fusion;
    }

    // RULES

    public boolean isHeating() {
        return !heaters.isEmpty();
    }

    public Stage stage() {
        return stage;
    }

    /** Centre of the green zone, drifting smoothly between about 0.2 and 0.8. */
    private float zoneCenter() {
        return 0.5f + 0.24f * Mth.sin(phase) + 0.06f * Mth.sin(phase * 2.3f + 1f);
    }

    private float zoneWidth() {
        float base = stage == Stage.EXTRACTION ? profile.extractionWidth() : profile.condensationWidth();
        return base * (1f - profile.rankNarrowing() * (rank - 1)) * (1f + greenZoneBonus);
    }

    private float rankSpeed() {
        return 1f + profile.rankSpeedup() * (rank - 1);
    }

    public static Zone zoneOf(float temperature, float zoneCenter, float zoneWidth) {
        float half = zoneWidth / 2f;
        if (temperature < zoneCenter - half) {
            return Zone.COLD;
        }
        if (temperature > zoneCenter + half) {
            return Zone.HOT;
        }
        return Zone.STABLE;
    }

    /** Progress of the refining, from 0 to 1. */
    public float progress() {
        return Math.min(1f, greenProgress / requiredProgress);
    }

    /** Share of the time spent in the green zone, ticks in the red zone counting double, less the mistakes. */
    public float mastery() {
        if (totalTicks == 0) {
            return 0f;
        }
        return Math.max(0f, (float) greenTicks / (totalTicks + hotTicks) - fusion.mistakes() * profile.fusionPenalty());
    }

    /** Pills drawn by the Opening; 1 for a recipe without this stage. */
    public int pills() {
        return Math.max(1, opening.pills());
    }

    /** Grade of the pill, see {@link RefiningProfile#gradeFor}. */
    public int grade() {
        return Math.min(profile.gradeFor(mastery()), flame.get().pillGrade());
    }

    public int rank() {
        return rank;
    }
}
