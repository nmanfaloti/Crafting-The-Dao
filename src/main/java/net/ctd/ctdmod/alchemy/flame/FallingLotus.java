package net.ctd.ctdmod.alchemy.flame;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A lotus as wide as a palace comes down from the sky; a ray of light falls from its heart on the whole place, then it
 * crashes.
 *
 * @param descend  ticks it comes down
 * @param ray      ticks the ray lasts
 * @param interval ticks between two blows of the ray
 * @param crash    ticks of its fall
 * @param hit      of the ray
 * @param burst    of the crash
 */
public record FallingLotus(float meditationCost, float radius, int descend, int ray, int interval, int crash, FlameHit hit, FlameHit burst) implements FlameField.Attack {
    /** Ticks its light lasts. */
    private static final int ASHES = 30;
    /** Height where it stops first, compared to its radius, and where it comes from. */
    private static final float HIGH = 0.62f;
    private static final float SKY = 2.2f;
    /** How far in front of the owner it falls, compared to its radius: they must see it, not stand in it. */
    private static final float AHEAD = 0.72f;

    static final MapCodec<FallingLotus> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FlameAttacks.COST.fieldOf("meditation_cost").forGetter(FallingLotus::meditationCost),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(FallingLotus::radius),
            ExtraCodecs.POSITIVE_INT.fieldOf("descend").forGetter(FallingLotus::descend),
            ExtraCodecs.POSITIVE_INT.fieldOf("ray").forGetter(FallingLotus::ray),
            ExtraCodecs.POSITIVE_INT.fieldOf("interval").forGetter(FallingLotus::interval),
            ExtraCodecs.POSITIVE_INT.fieldOf("crash").forGetter(FallingLotus::crash),
            FlameHit.CODEC.fieldOf("hit").forGetter(FallingLotus::hit),
            FlameHit.CODEC.fieldOf("burst").forGetter(FallingLotus::burst)
    ).apply(instance, FallingLotus::new));

    @Override
    public MapCodec<FallingLotus> codec() {
        return CODEC;
    }

    public int burstAt() {
        return descend + ray + crash;
    }

    @Override
    public int duration() {
        return burstAt() + ASHES;
    }

    /** Height of the lotus above the ground at this age, compared to its radius. */
    public float height(float age) {
        float down = Mth.clamp(age / descend, 0, 1);
        float fall = Mth.clamp((age - descend - ray) / crash, 0, 1);
        return Mth.lerp(1 - (1 - down) * (1 - down) * (1 - down), SKY, HIGH) * (1 - fall * fall);
    }

    /** Strength of the ray at this age, 0 to 1. */
    public float shining(float age) {
        return Mth.clamp(Math.min((age - descend) / 6, (descend + ray - age) / 6 + 1), 0, 1);
    }

    /** How far the explosion has gone at this age, from 0 to 1. */
    public float burstProgress(float age) {
        return Mth.clamp((age - burstAt()) / ASHES, 0, 1);
    }

    @Override
    public float violence(float age) {
        return Math.max(0.3f * shining(age), FlameField.blow(age, burstAt(), ASHES));
    }

    @Override
    public float gloom(float age) {
        return 0.8f * Mth.clamp(Math.min(age / descend, (duration() - age) / ASHES), 0, 1);
    }

    @Override
    public Vec3 origin(ServerPlayer player, FlameField field) {
        Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot()).scale(radius * field.size() * AHEAD);
        return FlameField.ground(player.serverLevel(), player.position().add(0, 1, 0).add(ahead), field);
    }

    @Override
    public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
        int age = field.tickCount;
        float reach = radius * field.size();
        Vec3 centre = field.position();
        if (age == 1) {
            field.sound(SoundEvents.BEACON_ACTIVATE, 2, 0.5f);
        }
        if (age == descend) {
            field.sound(SoundEvents.TRIDENT_THUNDER.value(), 1.5f, 0.7f);
        }
        if (age >= descend && age < descend + ray && (age - descend) % interval == 0) {
            FlameTargets.aroundTall(field, owner, centre, reach, reach * HIGH).forEach(foe -> field.strikeInPlace(foe, hit, centre));
        } else if (age == burstAt()) {
            FlameTargets.aroundTall(field, owner, centre, reach, reach * HIGH).forEach(foe -> field.strike(foe, burst, centre));
            FlameScars.crater(level, centre, reach * 0.22f);
            field.sound(SoundEvents.GENERIC_EXPLODE.value(), 4, 0.5f);
            field.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 2, 0.5f);
        }
    }
}
