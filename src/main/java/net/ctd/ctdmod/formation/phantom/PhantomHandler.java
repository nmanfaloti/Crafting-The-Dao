package net.ctd.ctdmod.formation.phantom;

import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.rune.effect.StopProjectilesEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Has the server treat the phantom blocks a player sees as if they were in its world. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class PhantomHandler {
    private PhantomHandler() {
    }

    // CLICKS

    /** Clicking on a phantom block does nothing, and gives away nothing of what is really there. */
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide() && PhantomWalls.isSeenBy(event.getEntity(), event.getPos())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void onAttack(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getLevel().isClientSide() && PhantomWalls.isSeenBy(event.getEntity(), event.getPos())) {
            event.setCanceled(true);
        }
    }

    /** The place looks taken to whoever clicks on a real block next to it. */
    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()
                && PhantomWalls.isSeenBy(player, event.getPos())) {
            event.setCanceled(true);
        }
    }

    // PROJECTILES

    /** With the right rune, the projectiles of the enemies do not go through. */
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof Projectile projectile) || projectile.level().isClientSide()
                || projectile.getDeltaMovement().lengthSqr() == 0) {
            return;
        }
        Vec3 from = projectile.position();
        Vec3 to = from.add(projectile.getDeltaMovement());
        for (ActiveFormation formation : FormationManager.onTheWay(projectile.level(), from, to)) {
            Optional<PhantomWallEffect> effect = PhantomWalls.effectOf(formation);
            if (effect.isPresent() && formation.runes().effects(StopProjectilesEffect.class).findAny().isPresent()
                    && projectile.getOwner() instanceof LivingEntity shooter
                    && FormationFriends.isEnemy(formation, shooter)) {
                Optional<Vec3> hit = hit(projectile, effect.get().shownBy(formation), from, to);
                if (hit.isPresent()) {
                    stop(projectile, hit.get());
                    return;
                }
            }
        }
    }

    /** Where a projectile meets the first block on its way, if it does. */
    private static Optional<Vec3> hit(Projectile projectile, Map<BlockPos, BlockState> blocks, Vec3 from, Vec3 to) {
        return BlockGetter.traverseBlocks(from, to, blocks, (all, pos) -> {
            BlockState state = all.get(pos);
            BlockHitResult hit = state == null ? null
                    : state.getCollisionShape(projectile.level(), pos).clip(from, to, pos);
            return hit == null ? null : Optional.of(hit.getLocation());
        }, all -> Optional.empty());
    }

    /** Arrows fall at the foot of the wall. What flies by itself would push against it for ever, and goes out. */
    private static void stop(Projectile projectile, Vec3 place) {
        if (projectile instanceof AbstractHurtingProjectile || projectile.isNoGravity()) {
            projectile.discard();
            return;
        }
        Vec3 back = projectile.getDeltaMovement().normalize().scale(projectile.getBbWidth());
        projectile.setPos(place.subtract(back));
        projectile.setDeltaMovement(Vec3.ZERO);
        projectile.hurtMarked = true; // Sends its new speed
    }
}
