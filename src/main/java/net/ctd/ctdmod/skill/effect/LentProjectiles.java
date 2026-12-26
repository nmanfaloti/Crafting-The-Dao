package net.ctd.ctdmod.skill.effect;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The projectiles that a palm sent back. They strike for whoever sent them back, then belong again to the player who threw them. All of it
 * is saved with them.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
final class LentProjectiles {
    private static final String TAG = CTDMod.MODID + ":lent";
    private static final String PASSES = "passes";
    private static final String POWER = "power";
    private static final String THROWER = "thrower";

    /** Those that will have to be given back, and those of them that struck something. */
    private static final Set<Projectile> LENT = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<Projectile> STRUCK = new HashSet<>();

    private LentProjectiles() {
    }

    private static CompoundTag data(Projectile projectile) {
        return projectile.getPersistentData().getCompound(TAG);
    }

    /** How many palms already sent it back. */
    static int passes(Projectile projectile) {
        return data(projectile).getInt(PASSES);
    }

    /** @param power how much stronger it strikes */
    static void lend(Projectile projectile, ServerPlayer to, float power) {
        CompoundTag data = data(projectile);
        data.putInt(PASSES, data.getInt(PASSES) + 1);
        data.putFloat(POWER, power * (data.contains(POWER) ? data.getFloat(POWER) : 1));
        if (!data.hasUUID(THROWER) && projectile.getOwner() instanceof Player thrower) {
            data.putUUID(THROWER, thrower.getUUID());
        }
        projectile.getPersistentData().put(TAG, data);
        if (projectile instanceof AbstractArrow arrow) {
            // the arrows of a creature cannot be picked up; they would, once they belong to a player
            AbstractArrow.Pickup pickup = arrow.pickup;
            arrow.setOwner(to);
            arrow.pickup = pickup;
        } else {
            projectile.setOwner(to);
        }
        LENT.add(projectile);
    }

    private static void giveBack(Projectile projectile) {
        CompoundTag data = data(projectile);
        if (data.hasUUID(THROWER)) {
            CompoundTag saved = projectile.saveWithoutId(new CompoundTag());
            Player thrower = projectile.level().getPlayerByUUID(data.getUUID(THROWER));
            if (thrower != null) {
                projectile.setOwner(thrower);
            } else {
                // they are not there: only their name is kept
                saved.putUUID("Owner", data.getUUID(THROWER));
                projectile.load(saved);
            }
        }
        projectile.getPersistentData().remove(TAG);
        LENT.remove(projectile);
    }

    /** After all that could prevent it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onImpact(ProjectileImpactEvent event) {
        if (!LENT.isEmpty() && LENT.contains(event.getProjectile())) {
            STRUCK.add(event.getProjectile());
            if (event.getRayTraceResult() instanceof EntityHitResult hit) {
                // they come back together: each one counts
                hit.getEntity().invulnerableTime = 0;
            }
        }
    }

    /** Once what it struck has been hurt. */
    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        if (!STRUCK.isEmpty()) {
            Set.copyOf(STRUCK).stream().filter(projectile -> !projectile.isRemoved()).forEach(LentProjectiles::giveBack);
            LENT.removeAll(STRUCK);
            STRUCK.clear();
        }
    }

    /** One that was still flying when its chunk was saved. */
    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && !event.getLevel().isClientSide && event.getEntity() instanceof Projectile projectile
                && projectile.getPersistentData().contains(TAG)) {
            giveBack(projectile);
        }
    }

    @SubscribeEvent
    static void onDamage(LivingIncomingDamageEvent event) {
        if (!LENT.isEmpty() && event.getSource().getDirectEntity() instanceof Projectile projectile && LENT.contains(projectile)) {
            event.setAmount(event.getAmount() * data(projectile).getFloat(POWER));
        }
    }
}
