package net.ctd.ctdmod.formation.teleportation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.TeleportationEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The rifts open on the server, in all dimensions. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class SpatialRifts {
    private static final int TICKS_PER_SECOND = 20;

    private static final List<SpatialRift> RIFTS = new ArrayList<>();
    /** The server tick from which each link can be used again. */
    private static final Map<UUID, Integer> COOLDOWNS = new HashMap<>();

    private SpatialRifts() {
    }

    /** Opens a rift from a running formation, or tells the player why not. */
    public static void open(ActiveFormation formation, TeleportationEffect effect, SpatialLink link,
            ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        GlobalPos here = GlobalPos.of(level.dimension(), formation.shape().core());
        if (isBusy(here) || isBusy(link.other())) {
            FormationRunner.tell(player, SpatialLinker.message("busy"));
            return;
        }
        int wait = COOLDOWNS.getOrDefault(link.frequency(), 0) - level.getServer().getTickCount();
        if (wait > 0) {
            FormationRunner.tell(player, SpatialLinker.message("cooldown",
                    Mth.positiveCeilDiv(wait, TICKS_PER_SECOND)));
            return;
        }
        ServerLevel arrival = level.getServer().getLevel(link.other().dimension());
        if (arrival == null) {
            FormationRunner.tell(player, SpatialLinker.message("arrival_lost"));
            return;
        }
        if (!effect.reaches(formation, here, link.other())) {
            FormationRunner.tell(player, TeleportationInsight.tooFar(formation, effect, here, link.other()));
            return;
        }
        RIFTS.add(new SpatialRift(link.frequency(), player, effect, formation,
                new RiftSide(level, here.pos()), new RiftSide(arrival, link.other().pos())));
    }

    /** Whether a formation has a rift open, or opening. */
    static boolean isBusy(GlobalPos center) {
        return RIFTS.stream().anyMatch(rift -> rift.isAt(center));
    }

    /** Called for each block that changes in the game: must be quick. */
    public static void onBlockChanged(ServerLevel level, BlockPos pos) {
        for (SpatialRift rift : RIFTS) {
            rift.onBlockChanged(level, pos);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        int now = event.getServer().getTickCount();
        COOLDOWNS.values().removeIf(end -> end <= now);
        for (SpatialRift rift : RIFTS) {
            rift.tick();
            if (rift.isClosed() && rift.isOpen()) {
                COOLDOWNS.put(rift.frequency(), now + rift.cooldown());
            }
        }
        RIFTS.removeIf(SpatialRift::isClosed);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RIFTS.clear();
        COOLDOWNS.clear();
    }
}
