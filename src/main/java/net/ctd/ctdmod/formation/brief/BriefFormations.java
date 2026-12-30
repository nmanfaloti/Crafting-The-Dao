package net.ctd.ctdmod.formation.brief;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.network.BriefEventPayload;
import net.ctd.ctdmod.network.BriefFormationPayload;
import net.ctd.ctdmod.network.CTDNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The formations that skills drew for a moment: one for a player at most. They leave nothing behind, not even in the save. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class BriefFormations {
    /** How far they are seen from, in blocks. */
    private static final double SEEN = 128;
    /** The zone goes at least this many blocks beyond its corners, as those that are built. */
    private static final int MARGIN = 1;

    /** On the server, by who drew them. */
    private static final Map<UUID, BriefCenter> RUNNING = new HashMap<>();
    /** On the client, with those that are fading. Only used on its thread. */
    private static final Map<BlockPos, BriefCenter> SHOWN = new HashMap<>();

    private BriefFormations() {
    }

    /** The one whose centre is at a position. Works on both sides. */
    public static Optional<BriefCenter> at(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return SHOWN.isEmpty() ? Optional.empty() : Optional.ofNullable(SHOWN.get(pos)).filter(center -> center.getLevel() == level && !center.isOver());
        }
        return RUNNING.isEmpty() ? Optional.empty() : in(level).filter(center -> center.getBlockPos().equals(pos)).findAny();
    }

    private static Stream<BriefCenter> in(Level level) {
        return RUNNING.values().stream().filter(center -> center.getLevel() == level);
    }

    /** The one of a player. On the server. */
    public static Optional<BriefCenter> of(ServerPlayer caster) {
        return Optional.ofNullable(RUNNING.get(caster.getUUID()));
    }

    // ON THE SERVER

    /** The zone of a formation that goes this many blocks from its centre, at its lowest level. */
    public static FormationShape zone(BlockPos core, Formation formation, int blocks) {
        int radius = 1;
        while (formation.zone().reach(radius + 1) + MARGIN < blocks + 1) {
            radius++;
        }
        return new FormationShape(core, radius, formation.height(formation.minLevel()), formation.zone(), Math.max(0, blocks - (int) formation.zone().reach(radius)));
    }

    /** Whether nothing keeps a player from drawing one there: neither the formation of another, nor another centre. */
    public static boolean isFree(ServerPlayer caster, FormationShape zone) {
        ServerLevel level = caster.serverLevel();
        return !(level.getBlockEntity(zone.core()) instanceof FormationCenter)
                && in(level).noneMatch(center -> center.getBlockPos().equals(zone.core()) && !center.runner().isOwner(caster.getUUID()))
                && FormationManager.in(level).stream().noneMatch(other -> !caster.getUUID().equals(other.owner())
                        && !(other instanceof FormationRunner runner && runner.isBrief()) && other.shape().overlaps(zone));
    }

    /** Begins to draw one, which ends the one they had. It does nothing until {@link #act}. */
    public static void draw(ServerPlayer caster, ResourceKey<Formation> plan, FormationShape zone, int drawing, int lasts) {
        end(caster.getUUID());
        Formation formation = caster.registryAccess().registryOrThrow(CTDRegistries.FORMATION).getOrThrow(plan);
        BriefCenter center = new BriefCenter(caster.serverLevel(), plan, formation.minLevel(), zone, drawing, lasts, caster.getYRot(), 0);
        center.runner().drawnBy(caster);
        RUNNING.put(caster.getUUID(), center);
        send(center, center.payload());
    }

    /** It is drawn. Tells whether it acts now. */
    public static boolean act(ServerPlayer caster) {
        BriefCenter center = RUNNING.get(caster.getUUID());
        if (center == null || center.runner().isActive() || center.getLevel() != caster.level() || !isFree(caster, center.shape())) {
            return false;
        }
        center.act();
        return true;
    }

    /** The gesture is over: what was not drawn to the end is lost. */
    public static void giveUp(ServerPlayer caster) {
        of(caster).filter(center -> !center.runner().isActive()).ifPresent(center -> end(caster.getUUID()));
    }

    private static void end(UUID caster) {
        BriefCenter center = RUNNING.get(caster);
        if (center == null) {
            return;
        }
        if (center.runner().isActive()) {
            center.runner().deactivate();
        } else {
            center.onOver();
        }
    }

    static void forget(BriefCenter center) {
        RUNNING.values().remove(center);
    }

    static void send(BriefCenter center, CustomPacketPayload payload) {
        CTDNetworking.sendNear((ServerLevel) center.getLevel(), center.getBlockPos().getCenter(), SEEN, payload);
    }

    static void sendEvent(BriefCenter center, int event) {
        send(center, new BriefEventPayload(center.getBlockPos(), event));
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        if (!RUNNING.isEmpty()) {
            List.copyOf(RUNNING.values()).forEach(BriefCenter::serverTick);
        }
    }

    /** For who comes near while it is there. */
    @SubscribeEvent
    static void onChunkSent(ChunkWatchEvent.Sent event) {
        if (RUNNING.isEmpty()) {
            return;
        }
        ServerPlayer player = event.getPlayer();
        in(event.getLevel()).filter(center -> new ChunkPos(center.getBlockPos()).equals(event.getPos())).forEach(center -> {
            if (player.connection.hasChannel(BriefFormationPayload.TYPE)) {
                PacketDistributor.sendToPlayer(player, center.payload());
            }
        });
    }

    @SubscribeEvent
    static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer) {
            end(event.getEntity().getUUID());
        }
    }

    /** Last: something may still keep them alive. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            end(player.getUUID());
        }
    }

    @SubscribeEvent
    static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        end(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        RUNNING.clear();
    }

    // ON THE CLIENT

    /** What the server told of one. Returns it if it was not known. */
    @Nullable
    public static BriefCenter read(Level level, BriefFormationPayload told) {
        BriefCenter known = SHOWN.get(told.core());
        boolean same = known != null && known.getLevel() == level && !known.isOver() && known.planKey() == told.plan();
        if (told.state().isEmpty()) {
            if (same) {
                known.fade();
            }
            return null;
        }
        if (same) {
            known.read(told.state().get());
            return null;
        }
        Formation formation = level.registryAccess().registryOrThrow(CTDRegistries.FORMATION).get(told.plan());
        if (formation == null) {
            return null;
        }
        FormationShape shape = FormationRunner.loadShape(told.core(), told.state().get());
        BriefCenter center = new BriefCenter(level, told.plan(), formation.minLevel(), shape, told.drawing(), told.lasts(), told.front(), told.age());
        center.read(told.state().get());
        SHOWN.put(told.core(), center);
        return center;
    }

    /** All that are shown in a level, after a tick of each. */
    public static void tickShown(@Nullable Level level) {
        SHOWN.values().removeIf(center -> center.getLevel() != level || center.isOver() && center.formationAnimation().isClosed());
        SHOWN.values().forEach(BriefCenter::clientTick);
    }

    public static Iterable<BriefCenter> shown() {
        return SHOWN.values();
    }
}
