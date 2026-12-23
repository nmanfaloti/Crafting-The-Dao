package net.ctd.ctdmod.alchemy;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.minigame.MiniGame;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.minigame.MiniGameStatus;
import net.ctd.ctdmod.minigame.MiniGameType;
import net.ctd.ctdmod.minigame.MiniGameTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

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
 * The first half is the Extraction (wide, slow zone), the second the Condensation (narrow, fast
 * zone). Higher pill ranks make the zone narrower and faster. The grade comes from the share of
 * time spent in the green zone, ticks in the red zone counting double.
 * <p>
 * All numbers come from the recipe's {@link RefiningProfile}; the {@link AlchemyFlame} speeds up
 * the refining or slows down the temperature. Several players can share the cauldron: the
 * temperature rises while any of them heats.
 */
public final class RefiningGame implements MiniGame<RefiningGame.State> {
    public enum Stage {
        EXTRACTION, CONDENSATION;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Zone {
        COLD, STABLE, HOT
    }

    /**
     * What the client needs to draw the game.
     *
     * @param danger how close the cauldron is to exploding, from 0 to 1
     */
    public record State(float temperature, float zoneCenter, float zoneWidth, float progress, float mastery,
            float danger, Stage stage, boolean heating) {

        private static final StreamCodec<ByteBuf, Stage> STAGE_CODEC =
                ByteBufCodecs.VAR_INT.map(i -> Stage.values()[i], Stage::ordinal);

        public static final StreamCodec<ByteBuf, State> STREAM_CODEC = StreamCodec.of(
                (buf, s) -> {
                    buf.writeFloat(s.temperature());
                    buf.writeFloat(s.zoneCenter());
                    buf.writeFloat(s.zoneWidth());
                    buf.writeFloat(s.progress());
                    buf.writeFloat(s.mastery());
                    buf.writeFloat(s.danger());
                    STAGE_CODEC.encode(buf, s.stage());
                    buf.writeBoolean(s.heating());
                },
                buf -> new State(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                        buf.readFloat(), STAGE_CODEC.decode(buf), buf.readBoolean()));

        public Zone zone() {
            return zoneOf(temperature, zoneCenter, zoneWidth);
        }
    }

    /** The cauldron can share the refining with up to this many players. */
    private static final int MAX_PLAYERS = 4;

    private final RefiningProfile profile;
    private final int rank;
    private final AlchemyFlame flame;
    /** How much wider the cauldron makes the green zone (0.1 = +10 %). */
    private final float greenZoneBonus;
    private final float requiredProgress;
    private final Set<UUID> heaters = new HashSet<>();

    private float temperature;
    private float phase;
    private float greenProgress;
    private int greenTicks;
    private int totalTicks;
    private int hotTicks;
    private int hotStreak;

    /**
     * @param requiredTicks ticks to spend in the green zone to finish (the recipe's craft time)
     * @param greenZoneBonus how much wider the cauldron makes the green zone (0.1 = +10 %)
     * @param rank          pill rank, 1 to 4
     */
    public RefiningGame(RefiningProfile profile, int requiredTicks, int rank, AlchemyFlame flame, float greenZoneBonus) {
        this.profile = profile;
        this.requiredProgress = Math.max(1, requiredTicks);
        this.rank = Mth.clamp(rank, 1, 4);
        this.flame = flame;
        this.greenZoneBonus = Math.max(0f, greenZoneBonus);
        // Start just below the zone, so that the player has to heat a little first
        this.temperature = Math.max(0f, zoneCenter() - zoneWidth() / 2f - 0.05f);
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
        totalTicks++;
        float rate = isHeating() ? profile.heatRate() : -profile.coolRate();
        temperature = Mth.clamp(temperature + rate * flame.temperatureMultiplier(), 0f, 1f);
        float speed = stage() == Stage.EXTRACTION ? profile.extractionSpeed() : profile.condensationSpeed();
        phase += speed * (1f + profile.rankSpeedup() * (rank - 1));

        switch (zoneOf(temperature, zoneCenter(), zoneWidth())) {
            case STABLE -> {
                greenTicks++;
                greenProgress += flame.progressMultiplier();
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
        return greenProgress >= requiredProgress ? MiniGameStatus.COMPLETED : MiniGameStatus.RUNNING;
    }

    @Override
    public void onInput(UUID player, MiniGameInput input) {
        if (input.isPress(MiniGameInput.PRIMARY)) {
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
        return new State(temperature, zoneCenter(), zoneWidth(), progress(), mastery(),
                (float) hotStreak / profile.explosionTicks(), stage(), isHeating());
    }

    // RULES

    public boolean isHeating() {
        return !heaters.isEmpty();
    }

    public Stage stage() {
        return greenProgress * 2 < requiredProgress ? Stage.EXTRACTION : Stage.CONDENSATION;
    }

    /** Centre of the green zone, drifting smoothly between about 0.2 and 0.8. */
    private float zoneCenter() {
        return 0.5f + 0.24f * Mth.sin(phase) + 0.06f * Mth.sin(phase * 2.3f + 1f);
    }

    private float zoneWidth() {
        float base = stage() == Stage.EXTRACTION ? profile.extractionWidth() : profile.condensationWidth();
        return base * (1f - profile.rankNarrowing() * (rank - 1)) * (1f + greenZoneBonus);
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

    /** Share of the time spent in the green zone, ticks in the red zone counting double. */
    public float mastery() {
        return totalTicks == 0 ? 0f : (float) greenTicks / (totalTicks + hotTicks);
    }

    /** Grade of the pill, see {@link RefiningProfile#gradeFor}. */
    public int grade() {
        return profile.gradeFor(mastery());
    }

    public int rank() {
        return rank;
    }

    public AlchemyFlame flame() {
        return flame;
    }
}
