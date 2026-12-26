package net.ctd.ctdmod.formation.fusion.room;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** What one cannot do in a secret room. Guests only touch what is there with the right to use the Storage. */
@EventBusSubscriber(modid = CTDMod.MODID)
final class RoomRules {
    private RoomRules() {
    }

    private static boolean isSpace(Level level) {
        return level.dimension() == SecretRoom.DIMENSION;
    }

    private static Optional<SecretRoom> roomAt(ServerLevel level, Vec3 position) {
        return SecretRooms.of(level.getServer()).at(position);
    }

    // LEAVING

    /** Only the gate and the commands of the game take someone out. */
    @SubscribeEvent
    static void onTeleport(EntityTeleportEvent event) {
        boolean isCommand = event instanceof EntityTeleportEvent.TeleportCommand
                || event instanceof EntityTeleportEvent.SpreadPlayersCommand;
        if (!isCommand && event.getEntity().level() instanceof ServerLevel level && isSpace(level)
                && roomAt(level, event.getEntity().position()).filter(room -> room.inside()
                        .isInside(BlockPos.containing(event.getTarget()))).isEmpty()) {
            event.setCanceled(true);
        }
    }

    /** A pearl thrown before its owner took the gate would bring them back. */
    @SubscribeEvent
    static void onPearl(EntityTeleportEvent.EnderPearl event) {
        Level from = event.getPearlEntity().level();
        Level to = event.getPlayer().level();
        if (from != to && (isSpace(from) || isSpace(to))) {
            event.setCanceled(true);
        }
    }

    /** One lives again at their usual bed. */
    @SubscribeEvent
    static void onSetSpawn(PlayerSetSpawnEvent event) {
        if (event.getSpawnLevel() == SecretRoom.DIMENSION && event.getNewSpawn() != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onDimensionChanged(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getFrom() == SecretRoom.DIMENSION) {
            event.getEntity().removeData(CTDAttachments.ROOM_VISIT);
        }
    }

    // WHAT THE GUESTS TOUCH

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onBreak(BlockEvent.BreakEvent event) {
        protect(event, event.getPlayer());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onPlace(BlockEvent.EntityPlaceEvent event) {
        protect(event, event.getEntity());
        if (!event.isCanceled() && event.getLevel() instanceof ServerLevel level && isSpace(level)
                && roomAt(level, Vec3.atCenterOf(event.getPos()))
                        .filter(room -> room.doorstep().isInside(event.getPos())).isPresent()) {
            event.setCanceled(true);
            tell(event.getEntity(), Component.translatable("message.ctdmod.secret_room.doorstep"));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        protect(event, event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        protect(event, event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onAttack(AttackEntityEvent event) {
        if (!(event.getTarget() instanceof Player)) {
            protect(event, event.getEntity());
        }
    }

    private static void protect(ICancellableEvent event, Entity actor) {
        if (actor instanceof ServerPlayer player && isSpace(player.level()) && !maySettle(player)) {
            event.setCanceled(true);
            tell(player, Component.translatable("message.ctdmod.formation.no_right"));
        }
    }

    private static boolean maySettle(ServerPlayer player) {
        return player.isCreative() || SecretRooms.of(player.server).ownerAt(player.position())
                .filter(owner -> FormationFriends.hasRight(owner, player, GuestRight.STORAGE)).isPresent();
    }

    private static void tell(Entity actor, Component message) {
        if (actor instanceof ServerPlayer player) {
            FormationRunner.tell(player, message);
        }
    }
}
