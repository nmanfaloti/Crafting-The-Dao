package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.effect.FormationPush;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.minecraft.SharedConstants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

/** The stars of a running {@link BlackStarPower}, one after the other. */
final class BlackStar implements FusionTicker {
    private static final int SECOND = SharedConstants.TICKS_PER_SECOND;
    /** Ticks between two looks for what to pull. */
    private static final int LOOK_INTERVAL = 5;
    /** Room it needs under a ceiling. */
    private static final double RADIUS = 1.3;

    private final Fusion fusion;
    private final BlackStarPower power;
    /** When the next one can open. */
    private long nextTime;
    /** Its middle, or {@code null} while there is none. */
    @Nullable
    private Vec3 place;
    private long burstTime;
    private List<Entity> pulled = List.of();

    BlackStar(Fusion fusion, BlackStarPower power) {
        this.fusion = fusion;
        this.power = power;
        // Not at once: merging them again and again must not give more of them
        nextTime = fusion.level().getGameTime() + (long) power.every() * SECOND;
    }

    @Override
    public void tick(ServerLevel level) {
        long time = level.getGameTime();
        if (place == null) {
            if (time >= nextTime && fusion.isLookTime(time) && !fusion.enemies().isEmpty()) {
                open(level);
            }
        } else if (time >= burstTime) {
            burst(level);
        } else {
            if ((burstTime - time) % LOOK_INTERVAL == 0) {
                pulled = findPulled(level);
            }
            for (Entity entity : pulled) {
                if (entity.isAlive()) {
                    FormationPush.drawInto(entity, place, power.pullSpeed());
                }
            }
        }
    }

    private void open(ServerLevel level) {
        long time = level.getGameTime();
        place = findPlace(level);
        burstTime = time + (long) power.pull() * SECOND;
        nextTime = time + (long) power.every() * SECOND;
        fusion.show(level, place);
        playSound(level, SoundEvents.PORTAL_TRIGGER, 0.7f, 0.6f);
    }

    /** Over the place where the zones meet, or lower under a ceiling. */
    private Vec3 findPlace(ServerLevel level) {
        Vec3 ground = fusion.middle();
        Vec3 low = ground.add(0, 1, 0);
        BlockHitResult ceiling = level.clip(new ClipContext(low, ground.add(0, power.height() + RADIUS, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        double height = power.height();
        if (ceiling.getType() != HitResult.Type.MISS) {
            height = Math.max(1, ceiling.getLocation().y - RADIUS - ground.y);
        }
        return ground.add(0, height, 0);
    }

    /** The enemies of the zones, except bosses, their projectiles, and the items. */
    private List<Entity> findPulled(ServerLevel level) {
        List<Entity> found = new ArrayList<>();
        for (LivingEntity enemy : fusion.enemies()) {
            if (!GravityFieldEffect.isBoss(enemy)) {
                found.add(enemy);
            }
        }
        found.addAll(level.getEntities((Entity) null, fusion.zones().bounds(), entity ->
                (entity instanceof ItemEntity || entity instanceof Projectile shot
                        && shot.getOwner() instanceof LivingEntity shooter && fusion.isEnemy(shooter))
                        && fusion.covers(entity.position())));
        return found;
    }

    private void burst(ServerLevel level) {
        List<LivingEntity> caught = fusion.enemies().stream().filter(enemy -> GravityFieldEffect.isBoss(enemy)
                || enemy.getBoundingBox().getCenter().closerThan(place, power.burst())).toList();
        long count = caught.stream().filter(enemy -> !GravityFieldEffect.isBoss(enemy)).count();
        float damage = power.damage() + power.perEnemy() * count;
        caught.forEach(enemy -> fusion.strike(enemy, damage));
        playSound(level, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.7f);
        playSound(level, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2f, 0.6f);
        close();
    }

    private void close() {
        place = null;
        pulled = List.of();
    }

    private void playSound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, place.x, place.y, place.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    @Override
    public void stop() {
        if (place != null) {
            fusion.hide(fusion.level(), place);
            close();
        }
    }
}
