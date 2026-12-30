package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.stream.Stream;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.cultivation.flight.ArtifactFlight;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.MoultFilmPayload;
import net.ctd.ctdmod.network.MoultPayload;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.ward.Ward;
import net.ctd.ctdmod.skill.ward.Wards;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * For a very short time, the next blow only strikes an empty skin: whoever was in it is already behind the one who gave it.
 *
 * @param window  ticks it waits for a blow
 * @param growth  what each rank adds to them
 * @param behind  how far behind the attacker they come out, in blocks
 * @param far     farther than this, in blocks, they only step back
 * @param back    how far they step back then, in blocks
 * @param stride  what stops them on their way
 * @param blow    what they give by themselves once behind the attacker, if anything
 * @param skin    what stays
 */
public record CicadaMoult(int window, int growth, float behind, float far, float back, Stride stride, Optional<Blow> blow, Skin skin) implements SkillEffect {
    /** What it does not avoid, though someone gives it: what strikes all around, or by itself. */
    private static final TagKey<DamageType> PASSES = TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "passes_moult"));
    /** How far it is seen from, in blocks. */
    private static final double SEEN = 64;
    /** Half the width of a player, in blocks. */
    private static final double HALF = 0.3;
    /** So near to where they meant to go, they are there. */
    private static final double THERE = 0.1;
    private static final float TICKS = 20;
    private static final float HEART = 2;

    private static final Map<ServerPlayer, Run> RUNS = new WeakHashMap<>();

    /** @param life in ticks @param fools how far the monsters that wanted the caster are fooled, in blocks */
    public record Skin(int life, float fools) {
        static final Codec<Skin> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("life").forGetter(Skin::life),
                Codec.floatRange(0, 128).fieldOf("fools").forGetter(Skin::fools)
        ).apply(in, Skin::new));
    }

    /**
     * @param delay   ticks before it lands
     * @param reach   in blocks
     * @param growth  what each rank adds to the damage, as a share
     * @param players share of the damage that a player takes
     */
    public record Blow(int delay, float reach, InnerBlast.Force force, float growth, float players) {
        static final Codec<Blow> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("delay").forGetter(Blow::delay),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(Blow::reach),
                InnerBlast.Force.CODEC.fieldOf("force").forGetter(Blow::force),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("growth").forGetter(Blow::growth),
                Codec.floatRange(0, 1).fieldOf("against_players").forGetter(Blow::players)
        ).apply(in, Blow::new));

        float damage(int rank) {
            return force.damage() * (1 + growth * (rank - 1));
        }
    }

    public static final MapCodec<CicadaMoult> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("window").forGetter(CicadaMoult::window),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("growth").forGetter(CicadaMoult::growth),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("behind").forGetter(CicadaMoult::behind),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("far").forGetter(CicadaMoult::far),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("back").forGetter(CicadaMoult::back),
            Codec.doubleRange(0, 16).fieldOf("climb").forGetter(moult -> moult.stride.climb()),
            Codec.doubleRange(0, 64).fieldOf("drop").forGetter(moult -> moult.stride.drop()),
            Blow.CODEC.optionalFieldOf("blow").forGetter(CicadaMoult::blow),
            Skin.CODEC.fieldOf("skin").forGetter(CicadaMoult::skin)
    ).apply(in, (window, growth, behind, far, back, climb, drop, blow, skin) -> new CicadaMoult(window, growth, behind, far, back, new Stride(climb, drop), blow, skin)));

    /** Someone who waits for a blow. */
    private static final class Run implements Ward {
        private final CicadaMoult moult;
        private final int rank;
        private final int lasts;
        private final Runnable served;

        private Run(CicadaMoult moult, int rank, Runnable served) {
            this.moult = moult;
            this.rank = rank;
            lasts = moult.lasts(rank);
            this.served = served;
        }

        @Override
        public boolean avoids(ServerPlayer body, DamageSource source) {
            if (!isBlow(source)) {
                return false;
            }
            forget(body, this);
            moult.shed(body, source, rank);
            served.run();
            SkillCaster.of(body).finish();
            return true;
        }
    }

    @Override
    public MapCodec<CicadaMoult> codec() {
        return CODEC;
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        List<Fact> facts = new ArrayList<>(List.of(
                Fact.of("cicada_moult", "window", Math.round(lasts(rank) * 1000 / TICKS)),
                Fact.of("cicada_moult", "skin", skin.life / TICKS)));
        blow.ifPresent(given -> facts.add(Fact.of("cicada_moult", "blow", given.damage(rank) / HEART, given.force().posture())));
        return facts;
    }

    private int lasts(int rank) {
        return window + growth * (rank - 1);
    }

    // ------------------------------------------------------------------ the wait

    /** Nobody but the caster is told that they wait. */
    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        Run run = new Run(this, rank, SkillCaster.of(caster).served());
        RUNS.put(caster, run);
        Wards.raise(caster, run);
        if (caster.connection != null && caster.connection.hasChannel(MoultFilmPayload.TYPE)) {
            PacketDistributor.sendToPlayer(caster, new MoultFilmPayload(run.lasts));
        }
        return false;
    }

    @Override
    public void follow(ServerPlayer caster, int rank, int since) {
        Run run = RUNS.get(caster);
        if (run != null && since >= run.lasts) {
            forget(caster, run);
            tell(caster, MoultPayload.missed(caster.getId()));
        }
    }

    @Override
    public void end(ServerPlayer caster) {
        Run run = RUNS.get(caster);
        if (run != null) {
            forget(caster, run);
        }
    }

    private static void forget(ServerPlayer caster, Run run) {
        RUNS.remove(caster, run);
        Wards.drop(caster, run);
    }

    private static void tell(ServerPlayer caster, MoultPayload payload) {
        CTDNetworking.sendNear(caster.serverLevel(), caster.position(), SEEN, payload);
    }

    /** One that a hand, a weapon or something that flies gives to them alone. */
    private static boolean isBlow(DamageSource source) {
        Entity direct = source.getDirectEntity();
        return direct != null && (direct instanceof Projectile || source.is(DamageTypeTags.IS_PROJECTILE) || direct instanceof LivingEntity && direct == source.getEntity())
                && !source.is(PASSES) && !source.is(DamageTypeTags.IS_EXPLOSION) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    // ------------------------------------------------------------------ the blow

    private void shed(ServerPlayer caster, DamageSource source, int rank) {
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living && living != caster && living.level() == caster.level() ? living : null;
        Vec3 from = caster.position();
        EmptySkin left = EmptySkin.leave(caster, skin.life);
        boolean near = attacker != null && attacker.distanceTo(caster) <= far;
        Optional<Vec3> place = near ? around(caster, attacker) : away(caster, attacker == null ? source.getSourcePosition() : attacker.position());
        // first: what they looked like stays
        boolean strikes = near && blow.isPresent();
        tell(caster, MoultPayload.shed(caster.getId(), left.getId(), from, place.orElse(from), strikes));
        place.ifPresent(to -> go(caster, to, near ? attacker : null));
        Decoy.fool(caster, List.of(left), skin.fools);
        if (strikes) {
            MoultBlows.ready(caster, attacker, blow.orElseThrow(), rank);
        }
    }

    /** Behind them, or else beside. */
    private Optional<Vec3> around(ServerPlayer caster, LivingEntity attacker) {
        double away = behind + Math.max(0, attacker.getBbWidth() / 2 - HALF);
        return Stream.of(180, 90, -90).map(turn -> attacker.position().add(Vec3.directionFromRotation(0, attacker.getYRot() + turn).scale(away)))
                .flatMap(aim -> Stream.of(stride.walk(caster, attacker.position(), aim, false)).filter(to -> to.subtract(aim).horizontalDistance() < THERE))
                .filter(to -> isFree(caster, to)).findFirst();
    }

    private Optional<Vec3> away(ServerPlayer caster, @Nullable Vec3 from) {
        Vec3 way = from == null ? Vec3.ZERO : caster.position().subtract(from).multiply(1, 0, 1).normalize();
        Vec3 aim = caster.position().add((way == Vec3.ZERO ? Vec3.directionFromRotation(0, caster.getYRot() + 180) : way).scale(back));
        return Optional.of(stride.walk(caster, caster.position(), aim, ArtifactFlight.isRiding(caster))).filter(to -> isFree(caster, to));
    }

    private static boolean isFree(ServerPlayer caster, Vec3 to) {
        return Relocation.isAllowed(caster, to) && !caster.level().getFluidState(net.minecraft.core.BlockPos.containing(to)).is(FluidTags.LAVA);
    }

    /** @param faced who they then look at, or nothing to keep their eyes where they are */
    private static void go(ServerPlayer caster, Vec3 to, @Nullable LivingEntity faced) {
        caster.setDeltaMovement(Vec3.ZERO);
        caster.resetFallDistance();
        float yaw = caster.getYRot();
        float pitch = caster.getXRot();
        if (faced != null) {
            Vec3 look = faced.getBoundingBox().getCenter().add(0, faced.getBbHeight() * 0.25, 0).subtract(to.add(0, caster.getEyeHeight(), 0));
            yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90;
            pitch = (float) -(Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG);
        }
        caster.connection.teleport(to.x, to.y, to.z, yaw, pitch);
        ArtifactFlight.carry(caster);
        caster.setYHeadRot(yaw);
    }
}
