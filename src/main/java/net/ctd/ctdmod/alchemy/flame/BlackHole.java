package net.ctd.ctdmod.alchemy.flame;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.network.PushPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A hole in the world, that draws the enemies and the ground itself in, then collapses.
 *
 * @param grow     ticks it takes to open
 * @param duration ticks before it collapses
 * @param interval ticks between two blows on those near it
 * @param hit      of the hole
 * @param burst    of its collapse
 */
public record BlackHole(float meditationCost, float radius, int grow, int pulling, int interval, FlameHit hit, FlameHit burst) implements FlameField.Attack {
    /** Ticks the explosion lasts. */
    private static final int ASHES = 30;
    /** Ticks it shrinks before it bursts. */
    private static final int COLLAPSE = 10;
    /** Where it opens: blocks in front of the owner, and above the ground. */
    private static final double AHEAD = 13;
    private static final double HIGH = 7;
    /** Size of the hole, and of the place where it bites, compared to its reach. */
    private static final float CORE = 0.16f;
    private static final float BITE = 0.3f;
    /** Speed at which it draws the enemies in, in blocks per tick. */
    private static final double PULL = 0.45;
    /**
     * The same for players, who struggle: what it adds to their motion at each tick, at its rim and at its heart. One who
     * runs gets 0.13 from the ground.
     */
    private static final double RIM = 0.05;
    private static final double HEART = 0.24;
    /** Share of the way a player goes at each tick once in the hole: they stay there. */
    private static final double SWALLOW = 0.3;
    private static final int MOST_DEBRIS = 40;

    static final MapCodec<BlackHole> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FlameAttacks.COST.fieldOf("meditation_cost").forGetter(BlackHole::meditationCost),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(BlackHole::radius),
            ExtraCodecs.POSITIVE_INT.fieldOf("grow").forGetter(BlackHole::grow),
            ExtraCodecs.POSITIVE_INT.fieldOf("duration").forGetter(BlackHole::pulling),
            ExtraCodecs.POSITIVE_INT.fieldOf("interval").forGetter(BlackHole::interval),
            FlameHit.CODEC.fieldOf("hit").forGetter(BlackHole::hit),
            FlameHit.CODEC.fieldOf("burst").forGetter(BlackHole::burst)
    ).apply(instance, BlackHole::new));

    @Override
    public MapCodec<BlackHole> codec() {
        return CODEC;
    }

    @Override
    public int duration() {
        return pulling + ASHES;
    }

    /** Radius of the hole at this age, for an attack of normal size, in blocks. */
    public float core(float age) {
        float open = Mth.clamp(age / grow, 0, 1);
        float left = Mth.clamp((pulling - age) / COLLAPSE, 0, 1);
        return radius * CORE * open * (2 - open) * left * left;
    }

    /** How far the explosion has gone at this age, from 0 to 1. */
    public float burstProgress(float age) {
        return Mth.clamp((age - pulling) / ASHES, 0, 1);
    }

    @Override
    public float violence(float age) {
        return Math.max(age < pulling ? 0.25f * Mth.clamp(age / pulling, 0, 1) : 0, FlameField.blow(age, pulling, ASHES));
    }

    @Override
    public float gloom(float age) {
        return Mth.clamp(Math.min(age / grow, (duration() - age) / ASHES), 0, 1);
    }

    @Override
    public Vec3 origin(ServerPlayer player, FlameField field) {
        Vec3 ahead = player.position().add(0, 1, 0).add(Vec3.directionFromRotation(0, player.getYRot()).scale(AHEAD));
        return FlameField.ground(player.serverLevel(), ahead, field).add(0, HIGH, 0);
    }

    @Override
    public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
        int age = field.tickCount;
        float reach = radius * field.size();
        Vec3 centre = field.position();
        if (age == 1) {
            field.sound(SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.5f);
        }
        if (age < pulling) {
            for (LivingEntity foe : FlameTargets.around(field, owner, centre, reach)) {
                Vec3 way = centre.subtract(foe.getBoundingBox().getCenter());
                double near = way.length() / reach;
                if (foe instanceof ServerPlayer player) {
                    draw(field, player, way, near);
                } else {
                    field.pull(foe, way.normalize().scale(PULL * field.power() * Math.min(1, way.length()) * (1.2 - near)));
                }
                if (near < BITE && field.spared(foe, interval)) {
                    field.strikeInPlace(foe, hit, centre);
                }
            }
            tear(field, level, centre, reach);
        } else if (age == pulling) {
            FlameTargets.around(field, owner, centre, reach).forEach(foe -> field.strike(foe, burst, centre));
            field.debris().forEach(Entity::discard);
            FlameScars.crater(level, FlameField.ground(level, centre, field), reach * 0.2f);
            field.sound(SoundEvents.WARDEN_SONIC_BOOM, 4, 0.5f);
            field.sound(SoundEvents.GENERIC_EXPLODE.value(), 4, 0.4f);
        }
    }

    /** At the rim a player escapes if they run; the nearer the harder, and no one leaves the hole. */
    private static void draw(FlameField field, ServerPlayer player, Vec3 way, double near) {
        if (near < CORE) {
            field.pull(player, way.scale(SWALLOW));
            PushPayload.allowFloating(player);
        } else {
            double left = 1 - Math.min(1, near);
            PushPayload.send(player, way.normalize().scale((RIM + (HEART - RIM) * left * left) * field.power() * FlameEntity.yielding(player)));
        }
    }

    /** Blocks leave the ground, circle the hole and vanish in it. */
    private void tear(FlameField field, ServerLevel level, Vec3 centre, float reach) {
        List<FallingBlockEntity> debris = field.debris();
        if (field.tickCount > grow && field.tickCount % 2 == 0 && debris.size() < MOST_DEBRIS) {
            FlameScars.loose(level, centre, reach * 0.55f).ifPresent(pos -> {
                FallingBlockEntity block = FallingBlockEntity.fall(level, pos, level.getBlockState(pos));
                block.setNoGravity(true);
                block.noPhysics = true;
                block.disableDrop();
                block.dropItem = false;
                block.setPos(block.position().add(0, 1, 0));
                debris.add(block);
            });
        }
        for (FallingBlockEntity block : List.copyOf(debris)) {
            Vec3 way = centre.subtract(block.position());
            if (way.length() < core(field.tickCount) * field.size() * 0.7 + 0.6) {
                block.discard();
                continue;
            }
            Vec3 round = way.cross(new Vec3(0, 1, 0)).normalize();
            block.setDeltaMovement(way.normalize().scale(0.32).add(round.scale(0.22)));
            block.hurtMarked = true;
        }
    }
}
