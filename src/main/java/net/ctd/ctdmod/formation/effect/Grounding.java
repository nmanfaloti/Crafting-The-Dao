package net.ctd.ctdmod.formation.effect;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.cultivation.flight.FlyingMount;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Keeps those a formation holds down from flying and gliding. They come down slowly and safely. */
public final class Grounding {
    /** Monsters that fly, and come down where flying is not possible. */
    private static final TagKey<EntityType<?>> FLYING = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "grounded_by_gravity"));
    /** Speed of the monsters coming down, in blocks per tick. */
    private static final double FALL_SPEED = 0.15;
    /** How long a player who left still falls slowly. */
    private static final int SLOW_FALL_TICKS = 20;
    /** The slow fall is given again when it is about to end. */
    private static final int RENEWAL_TICKS = 10;

    /** Players who were flying, until they reach the ground. */
    private final Set<Player> falling = new HashSet<>();

    /** Whether {@link #tick} may do something to an enemy. */
    static boolean canFly(LivingEntity enemy) {
        return enemy instanceof Player || enemy.getType().is(FLYING) && !GravityFieldEffect.isBoss(enemy);
    }

    /** To call at each tick with all those who cannot fly. */
    public void tick(Collection<LivingEntity> held) {
        if (!falling.isEmpty()) {
            falling.retainAll(held);
        }
        held.forEach(this::bringDown);
    }

    private void bringDown(LivingEntity enemy) {
        if (enemy instanceof Player player) {
            bringDown(player);
        } else if (!enemy.onGround() && canFly(enemy)) {
            boolean isFree = enemy.level().noCollision(enemy, enemy.getBoundingBox().move(0, -FALL_SPEED, 0));
            Vec3 speed = enemy.getDeltaMovement();
            enemy.setDeltaMovement(speed.x, isFree ? -FALL_SPEED : 0, speed.z);
            enemy.resetFallDistance();
        }
    }

    /** The player moves by themselves: an effect of the game makes them fall slowly and safely. */
    private void bringDown(Player player) {
        if (player.getVehicle() instanceof FlyingMount mount) {
            mount.holdDown();
            return;
        }
        if (player.isFallFlying()) {
            player.stopFallFlying();
            falling.add(player);
        }
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            falling.add(player);
        }
        if (player.onGround()) {
            falling.remove(player);
        } else if (falling.contains(player)) {
            MobEffectInstance current = player.getEffect(MobEffects.SLOW_FALLING);
            if (current == null || current.endsWithin(RENEWAL_TICKS)) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW_FALL_TICKS, 0, true, false,
                        false));
            }
        }
    }
}
