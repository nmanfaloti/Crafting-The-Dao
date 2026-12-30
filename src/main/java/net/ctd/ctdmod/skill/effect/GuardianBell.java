package net.ctd.ctdmod.skill.effect;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.network.BellPayload;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.skill.Resistance;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.ward.Ward;
import net.ctd.ctdmod.skill.ward.Wards;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * A bell of Qi around the caster, that takes the blows for them as long as it is held. Let go, it rings, and gives back some of what it
 * took to all those around.
 *
 * @param stops  share of the damage that it takes
 * @param holds  how much it can take, in half hearts
 * @param growth what each rank adds to it
 * @param cracks posture that the caster loses when it could not take it all
 * @param ring   what it gives back
 */
public record GuardianBell(float stops, float holds, float growth, float cracks, Ring ring) implements SkillEffect {
    private static final ResourceKey<DamageType> WAVE = InnerBlast.damage("bell_wave");
    /** How far it is seen from, in blocks. */
    private static final double SEEN = 64;
    /** Half hearts in a heart. */
    private static final float HEART = 2;

    private static final Map<ServerPlayer, Run> RUNS = new WeakHashMap<>();

    /**
     * @param reach       in blocks
     * @param returns     share of the damage it took
     * @param least       posture it takes when it was hardly struck
     * @param most        and when it took all it could
     * @param push        how hard it throws them back
     * @param playersPush share of that push for a player
     * @param resistance  ticks a player then resists the skills that move them
     */
    public record Ring(float reach, float returns, float least, float most, float push, float playersPush, int resistance) {
        static final Codec<Ring> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(Ring::reach),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("returns").forGetter(Ring::returns),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("least_posture").forGetter(Ring::least),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("most_posture").forGetter(Ring::most),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("push").forGetter(Ring::push),
                Codec.floatRange(0, 1).fieldOf("push_against_players").forGetter(Ring::playersPush),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("resistance").forGetter(Ring::resistance)
        ).apply(in, Ring::new));
    }

    public static final MapCodec<GuardianBell> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Codec.floatRange(0, 1).fieldOf("stops").forGetter(GuardianBell::stops),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("holds").forGetter(GuardianBell::holds),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("growth").forGetter(GuardianBell::growth),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("cracks").forGetter(GuardianBell::cracks),
            Ring.CODEC.fieldOf("ring").forGetter(GuardianBell::ring)
    ).apply(in, GuardianBell::new));

    /** One bell. */
    private static final class Run implements Ward {
        private final GuardianBell bell;
        private final float room;
        private float taken;
        private boolean cracked;

        private Run(GuardianBell bell, float room) {
            this.bell = bell;
            this.room = room;
        }

        /** What it cannot take goes through. */
        @Override
        public float suffers(ServerPlayer body, DamageSource source, float amount, boolean counts) {
            float stopped = amount * bell.stops;
            if (cracked || !counts || amount <= 0) {
                return amount - (cracked ? 0 : stopped);
            }
            float kept = Math.min(stopped, room - taken);
            taken += kept;
            cracked = stopped > kept;
            tell(body, cracked ? BellPayload.State.CRACKED : BellPayload.State.STRUCK, way(body, source));
            if (cracked) {
                RUNS.remove(body);
                Wards.drop(body, this);
                Fighter.of(body).losePosture(bell.cracks);
            }
            return amount - kept;
        }

        @Override
        public float yields() {
            return 0;
        }

        @Override
        public boolean keepsOut() {
            return true;
        }

        private float filled() {
            return taken / room;
        }

        private void tell(ServerPlayer body, BellPayload.State state, Vec3 way) {
            CTDNetworking.sendNear(body.serverLevel(), body.position(), SEEN, new BellPayload(body.getId(), state, filled(), way, bell.ring.reach));
        }

        /** From the middle of the body to where the blow comes from. */
        private static Vec3 way(ServerPlayer body, DamageSource source) {
            Vec3 from = source.getSourcePosition();
            Vec3 way = from == null ? Vec3.ZERO : from.subtract(body.position()).multiply(1, 0, 1).normalize();
            return way == Vec3.ZERO ? new Vec3(0, 1, 0) : way;
        }
    }

    @Override
    public MapCodec<GuardianBell> codec() {
        return CODEC;
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(
                Fact.of("guardian_bell", "stops", stops * 100),
                Fact.of("guardian_bell", "holds", room(rank) / HEART),
                Fact.of("guardian_bell", "ring", ring.returns * 100, ring.reach));
    }

    private float room(int rank) {
        return holds + growth * (rank - 1);
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        Run run = new Run(this, room(rank));
        RUNS.put(caster, run);
        Wards.raise(caster, run);
        run.tell(caster, BellPayload.State.OPEN, Vec3.ZERO);
        return false;
    }

    /** One that has cracked is not held any more. */
    @Override
    public boolean hold(ServerPlayer caster, int rank, int held) {
        return RUNS.containsKey(caster);
    }

    @Override
    public boolean release(ServerPlayer caster, int rank) {
        Run run = RUNS.remove(caster);
        if (run == null) {
            return false;
        }
        Wards.drop(caster, run);
        run.tell(caster, BellPayload.State.RUNG, Vec3.ZERO);
        if (run.taken <= 0) {
            return false;
        }
        caster.level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(ring.reach), other -> Blows.mayHit(caster, other) && other.isAlive() && isReached(caster, other))
                .forEach(other -> strike(caster, other, run));
        return true;
    }

    private boolean isReached(ServerPlayer caster, LivingEntity other) {
        Fighter fighter = Fighter.of(other);
        return other.getBoundingBox().distanceToSqr(caster.position()) <= ring.reach * ring.reach && !LightningStep.isLeaping(other)
                && (fighter == null || !fighter.isUntouched()) && caster.hasLineOfSight(other);
    }

    private void strike(ServerPlayer caster, LivingEntity other, Run run) {
        InnerBlast.hurt(caster, other, WAVE, run.taken * ring.returns);
        if (!other.isAlive()) {
            return;
        }
        Fighter fighter = Fighter.of(other);
        if (fighter != null) {
            fighter.losePosture(Wards.yields(other, Mth.lerp(run.filled(), ring.least, ring.most)));
        }
        if (!other.getType().is(Tags.EntityTypes.BOSSES) && Resistance.overcome(other, 0, ring.resistance)) {
            other.knockback(ring.push * (other instanceof Player ? ring.playersPush : 1), caster.getX() - other.getX(), caster.getZ() - other.getZ());
            other.hurtMarked = true;
        }
    }

    /** One that did not ring goes away. */
    @Override
    public void end(ServerPlayer caster) {
        Run run = RUNS.remove(caster);
        if (run != null) {
            Wards.drop(caster, run);
            run.tell(caster, BellPayload.State.GONE, Vec3.ZERO);
        }
    }
}
