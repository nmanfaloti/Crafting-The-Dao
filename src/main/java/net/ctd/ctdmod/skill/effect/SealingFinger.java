package net.ctd.ctdmod.skill.effect;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.joml.Vector3f;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.SkillGesture;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * A finger that leaves a point of light on a body. Enough of them seal its Qi, see {@link Seals}.
 *
 * @param reach  in blocks
 * @param arc    how wide it strikes ahead, in degrees
 * @param step   how hard the caster steps ahead first
 * @param touch  what the finger itself does
 */
public record SealingFinger(float reach, float arc, float step, InnerBlast.Force touch, Points points, Hold hold) implements SkillEffect {
    private static final ResourceKey<DamageType> TOUCH = InnerBlast.damage("skill_strike");
    private static final float HEART = 2;

    /**
     * What makes a seal once all of them are lit. After their first one, whoever lights them has to aim at the next.
     *
     * @param places in their order, see {@link SealSpot}
     * @param within how far from the middle of the next one they may aim, in blocks, on a body as wide as a player
     * @param fades  ticks after which they go out, from the last one
     */
    public record Points(List<Vector3f> places, float within, int fades) {
        static final Codec<Points> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.nonEmptyList(ExtraCodecs.VECTOR3F.listOf()).fieldOf("places").forGetter(Points::places),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("within").forGetter(Points::within),
                ExtraCodecs.POSITIVE_INT.fieldOf("fades").forGetter(Points::fades)
        ).apply(in, Points::new));
    }

    /**
     * How long the seal lasts, in ticks.
     *
     * @param players for a player
     * @param growth  what each rank adds
     * @param after   how long a player resists the next one
     */
    public record Hold(int ticks, int players, int growth, int after) {
        static final Codec<Hold> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(Hold::ticks),
                ExtraCodecs.POSITIVE_INT.fieldOf("against_players").forGetter(Hold::players),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("growth").forGetter(Hold::growth),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("resisted_after").forGetter(Hold::after)
        ).apply(in, Hold::new));

        int on(LivingEntity target, int rank) {
            return (target instanceof Player ? players : ticks) + growth * (rank - 1);
        }
    }

    public static final MapCodec<SealingFinger> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(SealingFinger::reach),
            Codec.floatRange(0, 360).fieldOf("arc").forGetter(SealingFinger::arc),
            Codec.floatRange(0, 2).fieldOf("step").forGetter(SealingFinger::step),
            InnerBlast.Force.CODEC.fieldOf("touch").forGetter(SealingFinger::touch),
            Points.CODEC.fieldOf("points").forGetter(SealingFinger::points),
            Hold.CODEC.fieldOf("seal").forGetter(SealingFinger::hold)
    ).apply(in, SealingFinger::new));

    @Override
    public MapCodec<SealingFinger> codec() {
        return CODEC;
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(
                Fact.of("sealing_finger", "touch", touch.damage() / HEART, touch.posture()),
                Fact.of("sealing_finger", "points", points.places().size(), points.fades() / 20f),
                Fact.of("sealing_finger", "seal", (hold.ticks() + hold.growth() * (rank - 1)) / 20f, (hold.players() + hold.growth() * (rank - 1)) / 20f));
    }

    /** A light step: the arm is short for how far it reaches. */
    @Override
    public void begin(ServerPlayer caster, SkillGesture gesture, int rank) {
        Fighter.of(caster).stepAhead(step);
        caster.hurtMarked = true;
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        LivingEntity target = target(caster).orElse(null);
        if (target == null || !touch(caster, target)) {
            return false;
        }
        if (target.isAlive()) {
            Seals.touch(caster, target, this, rank);
        }
        return true;
    }

    /** The enemy whose point they aim at, or else the one ahead nearest to where they look, that no wall hides. */
    private Optional<LivingEntity> target(ServerPlayer caster) {
        Vec3 eyes = caster.getEyePosition();
        return caster.level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(reach), other -> Blows.mayHit(caster, other) && other.isAlive() && !LightningStep.isLeaping(other)
                        && other.getBoundingBox().distanceToSqr(eyes) <= reach * reach && bearing(caster, other) <= arc / 2 && caster.hasLineOfSight(other))
                .stream().min(Comparator.comparingDouble(other -> Seals.isNextAimed(caster, other, points) ? -1 : bearing(caster, other)));
    }

    /** How far aside someone is, in degrees; none against the caster. */
    private static float bearing(ServerPlayer caster, LivingEntity other) {
        Vec3 way = other.position().subtract(caster.position());
        return way.horizontalDistance() < other.getBbWidth() / 2 ? 0
                : Math.abs(Mth.wrapDegrees((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90 - caster.getYRot()));
    }

    /** Tells whether the finger reached the body itself. */
    private boolean touch(ServerPlayer caster, LivingEntity target) {
        Fighter fighter = Fighter.of(target);
        if (fighter != null && Defence.receive(fighter, new Incoming(caster, caster.position(), Signal.NONE, touch.posture(), true, false)) != Defence.Outcome.RECEIVED) {
            return false;
        }
        caster.setLastHurtMob(target);
        return !target.isDamageSourceBlocked(target.damageSources().playerAttack(caster)) && InnerBlast.hurt(caster, target, TOUCH, touch.damage());
    }
}
