package net.ctd.ctdmod.formation.effect;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The enemies held by a running {@link GravityFieldEffect}. */
final class GravityField implements FormationTicker {
    /** Monsters that fly, and come down where flying is not possible. */
    private static final TagKey<EntityType<?>> FLYING = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "grounded_by_gravity"));

    /** Ticks between two looks at the zone. */
    private static final int CHECK_INTERVAL = 5;
    /** How long the weight lasts after an enemy left the zone. */
    private static final int EFFECT_TICKS = 20;
    /** The effects are given again when they are about to end. */
    private static final int RENEWAL_TICKS = 10;
    /** Speed of the monsters coming down, in blocks per tick. */
    private static final double FALL_SPEED = 0.15;

    private final ActiveFormation formation;
    private final GravityFieldEffect effect;
    private List<LivingEntity> enemies = List.of();
    /** Players who were flying, until they reach the ground. */
    private final Set<Player> falling = new HashSet<>();

    GravityField(ActiveFormation formation, GravityFieldEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        GravityFieldEffect.Power power = effect.powerOf(formation);
        if (level.getGameTime() % CHECK_INTERVAL == 0) {
            enemies = FormationFriends.enemiesIn(formation);
            falling.retainAll(enemies);
            if (level.getGameTime() % RENEWAL_TICKS == 0) {
                enemies.forEach(enemy -> weighDown(enemy, power));
            }
            if (!enemies.isEmpty()) {
                formation.onUsed();
            }
        }
        if (power.grounds()) {
            enemies.forEach(this::bringDown);
        }
    }

    private void weighDown(LivingEntity enemy, GravityFieldEffect.Power power) {
        float share = formation.efficiency() * GravityFieldEffect.weaknessOf(enemy);
        CTDMobEffects.give(enemy, CTDMobEffects.SLOWED,
                formation.runes().change(RuneValues.SLOWNESS, power.slowness(), 1) * share, EFFECT_TICKS);
        CTDMobEffects.give(enemy, CTDMobEffects.WEIGHED_DOWN, power.jumpWeakness() * share, EFFECT_TICKS);
    }

    private void bringDown(LivingEntity enemy) {
        if (enemy instanceof Player player) {
            bringDown(player);
        } else if (enemy.getType().is(FLYING) && !enemy.onGround() && !GravityFieldEffect.isBoss(enemy)) {
            boolean isFree = enemy.level().noCollision(enemy, enemy.getBoundingBox().move(0, -FALL_SPEED, 0));
            Vec3 speed = enemy.getDeltaMovement();
            enemy.setDeltaMovement(speed.x, isFree ? -FALL_SPEED : 0, speed.z);
            enemy.resetFallDistance();
        }
    }

    /** The player moves by themselves: an effect of the game makes them fall slowly and safely. */
    private void bringDown(Player player) {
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
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, EFFECT_TICKS, 0, true, false, false));
            }
        }
    }
}
