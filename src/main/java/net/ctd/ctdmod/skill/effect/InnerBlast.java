package net.ctd.ctdmod.skill.effect;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.ward.Wards;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * A palm that leaves a core of Qi in a body, even through a guard. A moment later it bursts, and nothing they wear or hold helps.
 *
 * @param reach   in blocks
 * @param arc     how wide it strikes ahead, in degrees
 * @param touch   what the palm itself does
 * @param delay   ticks before the core bursts
 * @param burst   what the core does
 * @param growth  what each rank adds to the damage of the core, as a share of it
 * @param players share of that damage that a player takes
 * @param splash  for those around someone who dies with the core in them
 */
public record InnerBlast(float reach, float arc, Force touch, int delay, Force burst, float growth, float players, Splash splash) implements SkillEffect {
    /** The palm can be stopped by an armour; the core cannot. */
    private static final ResourceKey<DamageType> TOUCH = damage("skill_strike");
    private static final ResourceKey<DamageType> BURST = damage("inner_blast");
    /** Half hearts in a heart. */
    private static final float HEART = 2;

    /** @param damage in half hearts @param posture what it takes from someone who has one */
    public record Force(float damage, float posture) {
        static final Codec<Force> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(Force::damage),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("posture").forGetter(Force::posture)
        ).apply(in, Force::new));
    }

    /** @param radius in blocks @param share of the damage of the core */
    public record Splash(float radius, float share) {
        static final Codec<Splash> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(Splash::radius),
                Codec.floatRange(0, 1).fieldOf("share").forGetter(Splash::share)
        ).apply(in, Splash::new));
    }

    public static final MapCodec<InnerBlast> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(InnerBlast::reach),
            Codec.floatRange(0, 360).fieldOf("arc").forGetter(InnerBlast::arc),
            Force.CODEC.fieldOf("touch").forGetter(InnerBlast::touch),
            ExtraCodecs.POSITIVE_INT.fieldOf("delay").forGetter(InnerBlast::delay),
            Force.CODEC.fieldOf("burst").forGetter(InnerBlast::burst),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("growth").forGetter(InnerBlast::growth),
            Codec.floatRange(0, 1).fieldOf("against_players").forGetter(InnerBlast::players),
            Splash.CODEC.fieldOf("splash").forGetter(InnerBlast::splash)
    ).apply(in, InnerBlast::new));

    static ResourceKey<DamageType> damage(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name));
    }

    @Override
    public MapCodec<InnerBlast> codec() {
        return CODEC;
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(
                fact("reach", reach),
                fact("burst", burstDamage(rank) / HEART, burst.posture()),
                fact("delay", delay / 20f));
    }

    private static Fact fact(String name, float... amounts) {
        return Fact.of("inner_blast", name, amounts);
    }

    // ------------------------------------------------------------------ the palm

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        LivingEntity target = target(caster).orElse(null);
        if (target == null || !touch(caster, target) || Wards.keepsOut(target)) {
            return false;
        }
        InnerCores.leave(caster, target, this, rank);
        return true;
    }

    /** The nearest enemy ahead that no wall hides. */
    private Optional<LivingEntity> target(ServerPlayer caster) {
        Vec3 eyes = caster.getEyePosition();
        return caster.level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(reach), other -> Blows.mayHit(caster, other) && other.isAlive() && !LightningStep.isLeaping(other)
                        && other.getBoundingBox().distanceToSqr(eyes) <= reach * reach && isAhead(caster, other) && caster.hasLineOfSight(other))
                .stream().min(Comparator.comparingDouble(caster::distanceToSqr));
    }

    private boolean isAhead(ServerPlayer caster, LivingEntity other) {
        Vec3 way = other.position().subtract(caster.position());
        float bearing = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90 - caster.getYRot();
        return Math.abs(Mth.wrapDegrees(bearing)) <= arc / 2 || way.horizontalDistance() < other.getBbWidth() / 2;
    }

    /** Tells whether the palm reached the body, be it through a guard. */
    private boolean touch(ServerPlayer caster, LivingEntity target) {
        if (Wards.avoids(target, target.damageSources().playerAttack(caster))) {
            return false;
        }
        Fighter fighter = Fighter.of(target);
        Defence.Outcome outcome = fighter == null ? Defence.Outcome.RECEIVED
                : Defence.receive(fighter, new Incoming(caster, caster.position(), Signal.NONE, Wards.yields(target, touch.posture()), true, false));
        if (outcome == Defence.Outcome.DODGED || outcome == Defence.Outcome.DEFLECTED) {
            return false;
        }
        caster.setLastHurtMob(target);
        float damage = touch.damage() * (outcome == Defence.Outcome.GUARDED ? fighter.rules().guard().damage() : 1);
        // a shield of the game stops the hand, not the Qi
        return damage <= 0 || target.isDamageSourceBlocked(target.damageSources().playerAttack(caster)) || hurt(caster, target, TOUCH, damage);
    }

    // ------------------------------------------------------------------ the core

    float burstDamage(int rank) {
        return burst.damage() * (1 + growth * (rank - 1));
    }

    /** @param share of the whole blow */
    void burst(ServerPlayer caster, LivingEntity target, int rank, float share) {
        hurt(caster, target, BURST, burstDamage(rank) * share * (target instanceof Player ? players : 1));
        Fighter fighter = Fighter.of(target);
        if (fighter != null && target.isAlive()) {
            float lost = burst.posture() * share;
            // what is already inside a bell is not stopped by it
            fighter.losePosture(Wards.keepsOut(target) ? lost : Wards.yields(target, lost));
        }
    }

    /** The source tells no place: the fight has already judged the blow, or has nothing to say. */
    static boolean hurt(ServerPlayer caster, LivingEntity target, ResourceKey<DamageType> type, float damage) {
        target.invulnerableTime = 0;
        return target.hurt(new DamageSource(target.damageSources().source(type).typeHolder(), null, caster), damage);
    }
}
