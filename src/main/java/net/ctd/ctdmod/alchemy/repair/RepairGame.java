package net.ctd.ctdmod.alchemy.repair;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.ctd.ctdmod.alchemy.HeatGauge;
import net.ctd.ctdmod.alchemy.OpeningGesture;
import net.ctd.ctdmod.alchemy.RefiningGame.OpeningView;
import net.ctd.ctdmod.minigame.MiniGame;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.minigame.MiniGameStatus;
import net.ctd.ctdmod.minigame.MiniGameType;
import net.ctd.ctdmod.minigame.MiniGameTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * The repair of a worn cauldron. Each round melts one item, keeping the heat in the green zone, then seals the cracks with
 * one press while the needle crosses the golden zone. A round gives back one point of durability, or two when both went
 * well. Rounds follow each other until nothing is left to melt or to repair. Too hot for too long, the metal boils over
 * and the repair stops ({@link MiniGameStatus#FAILED}).
 * <p>
 * Only the rules: who hosts the game takes the items and changes the cauldron, at each {@link #pollSealed()}.
 */
public final class RepairGame implements MiniGame<RepairGame.State> {
    public enum Stage {
        MELTING, SEALING
    }

    /** What the client needs to draw the game. */
    public record State(float temperature, float zoneCenter, float zoneWidth, float danger, Stage stage, float melted,
            OpeningView seal, ItemStack material, int durability, int maxDurability) implements HeatGauge.View {
        public static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.of(
                (buf, s) -> {
                    buf.writeFloat(s.temperature);
                    buf.writeFloat(s.zoneCenter);
                    buf.writeFloat(s.zoneWidth);
                    buf.writeFloat(s.danger);
                    buf.writeEnum(s.stage);
                    buf.writeFloat(s.melted);
                    OpeningView.STREAM_CODEC.encode(buf, s.seal);
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, s.material);
                    buf.writeVarInt(s.durability);
                    buf.writeVarInt(s.maxDurability);
                },
                buf -> new State(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readEnum(Stage.class),
                        buf.readFloat(), OpeningView.STREAM_CODEC.decode(buf), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                        buf.readVarInt(), buf.readVarInt()));
    }

    /** One item seals at best this many cracks. */
    public static final int MOST_POINTS = 2;
    private static final int MAX_PLAYERS = 4;

    private final RepairProfile profile;
    private final RepairSetup setup;
    private final HeatGauge gauge;
    private final Set<UUID> heaters = new HashSet<>();
    private final ItemStack material;

    private Stage stage = Stage.MELTING;
    private int durability;
    private float melted;
    private OpeningGesture seal;
    /** Whether the result of the current sealing was counted. */
    private boolean counted;
    private int news;

    public RepairGame(RepairSetup setup) {
        this.setup = setup;
        this.profile = setup.profile();
        this.material = setup.material().copy();
        this.durability = setup.durability();
        this.gauge = new HeatGauge(profile.heatRate(), profile.coolRate(), profile.boilOverTicks());
        this.seal = newSeal(1);
        gauge.coolBelowZone(zoneWidth());
    }

    private OpeningGesture newSeal(int points) {
        return new OpeningGesture(points, profile.sealSpeed(), profile.sealWidth() * (1 + setup.greenZoneBonus()));
    }

    @Override
    public MiniGameType<State> type() {
        return MiniGameTypes.CAULDRON_REPAIR.get();
    }

    @Override
    public int maxPlayers() {
        return MAX_PLAYERS;
    }

    @Override
    public MiniGameStatus tick() {
        return stage == Stage.MELTING ? melt() : seal();
    }

    private MiniGameStatus melt() {
        var influence = setup.flame().get();
        HeatGauge.Zone zone = gauge.tick(!heaters.isEmpty(), influence, profile.zoneSpeed(), zoneWidth());
        if (gauge.hasBoiledOver()) {
            return MiniGameStatus.FAILED;
        }
        if (zone == HeatGauge.Zone.STABLE) {
            melted += influence.progress() / profile.meltTime();
        }
        if (melted >= 1) {
            int best = gauge.mastery() >= profile.goodMastery() ? MOST_POINTS : 1;
            seal = newSeal(Math.min(best, missing()));
            counted = false;
            heaters.clear();                                     // the key must be pressed again
            stage = Stage.SEALING;
        }
        return MiniGameStatus.RUNNING;
    }

    private MiniGameStatus seal() {
        boolean over = seal.tick();
        countSeal();
        if (!over) {
            return MiniGameStatus.RUNNING;
        }
        if (material.isEmpty() || missing() == 0) {
            return MiniGameStatus.COMPLETED;
        }
        melted = 0;
        gauge.resetCount();
        gauge.coolBelowZone(zoneWidth());
        stage = Stage.MELTING;
        return MiniGameStatus.RUNNING;
    }

    private void countSeal() {
        if (!counted && seal.isOpened()) {
            counted = true;
            material.shrink(1);
            durability += seal.pills();
            news += seal.pills();
        }
    }

    /**
     * Points gained since the last call, each time from one item: there are {@code OpeningGesture} pauses between two
     * sealings, so calling this every tick never mixes two of them.
     */
    public int pollSealed() {
        int points = news;
        news = 0;
        return points;
    }

    @Override
    public void onInput(UUID player, MiniGameInput input) {
        if (input.isRelease(MiniGameInput.PRIMARY)) {
            heaters.remove(player);
        } else if (input.isPress(MiniGameInput.PRIMARY)) {
            if (stage == Stage.MELTING) {
                heaters.add(player);
            } else {
                seal.open();
                countSeal();
            }
        }
    }

    @Override
    public void onLeave(UUID player) {
        heaters.remove(player);
    }

    @Override
    public State state() {
        return new State(gauge.temperature(), gauge.zoneCenter(), zoneWidth(), gauge.danger(), stage, Math.min(1, melted),
                OpeningView.of(seal), material.copy(), durability, setup.maxDurability());
    }

    private int missing() {
        return setup.maxDurability() - durability;
    }

    private float zoneWidth() {
        return profile.zoneWidth() * (1 + setup.greenZoneBonus());
    }
}
