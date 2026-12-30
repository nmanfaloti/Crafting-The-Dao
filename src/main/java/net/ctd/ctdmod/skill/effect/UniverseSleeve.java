package net.ctd.ctdmod.skill.effect;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.TrainingDummy;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.FormationServant;
import net.ctd.ctdmod.network.SleevePayload;
import net.ctd.ctdmod.skill.Resistance;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.SkillGesture;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * A sleeve that holds a sky swallows a weakened enemy, and gives them back when its owner wants.
 *
 * @param reach    in blocks
 * @param arc      how wide it takes ahead, in degrees
 * @param weakness what share of their life they may still have, unless their posture is broken
 * @param growth   what each rank adds to it
 * @param tallest  the height of the greatest creature it takes, in blocks
 * @param best     the best of the wandering cultivators it takes
 * @param keeps    ticks a creature stays in it at most
 * @param out      how a creature comes out
 * @param players  what is not the same for them
 */
public record UniverseSleeve(float reach, float arc, float weakness, float growth, float tallest, DuelSkill best, int keeps, Out out, Guests players) implements SkillEffect {
    private static final float SECOND = 20;
    private static final float MINUTE = 60 * SECOND;

    /** @param distance how far ahead at most, in blocks @param stun in ticks */
    public record Out(float distance, int stun) {
        static final Codec<Out> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.floatRange(1, 16).fieldOf("distance").forGetter(Out::distance),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("stun").forGetter(Out::stun)
        ).apply(in, Out::new));
    }

    /** @param stay ticks they are in it @param resist ticks they then resist all that holds or moves */
    public record Guests(int stay, int resist) {
        static final Codec<Guests> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("stay").forGetter(Guests::stay),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("resist").forGetter(Guests::resist)
        ).apply(in, Guests::new));
    }

    public static final MapCodec<UniverseSleeve> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(UniverseSleeve::reach),
            Codec.floatRange(0, 360).fieldOf("arc").forGetter(UniverseSleeve::arc),
            Codec.floatRange(0, 1).fieldOf("weakness").forGetter(UniverseSleeve::weakness),
            Codec.floatRange(0, 1).fieldOf("growth").forGetter(UniverseSleeve::growth),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("tallest").forGetter(UniverseSleeve::tallest),
            DuelSkill.CODEC.fieldOf("best_cultivator").forGetter(UniverseSleeve::best),
            ExtraCodecs.POSITIVE_INT.fieldOf("keeps").forGetter(UniverseSleeve::keeps),
            Out.CODEC.fieldOf("out").forGetter(UniverseSleeve::out),
            Guests.CODEC.fieldOf("players").forGetter(UniverseSleeve::players)
    ).apply(in, UniverseSleeve::new));

    @Override
    public MapCodec<UniverseSleeve> codec() {
        return CODEC;
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(
                Fact.of("universe_sleeve", "reach", reach),
                Fact.of("universe_sleeve", "weakness", weakness(rank) * 100),
                Fact.of("universe_sleeve", "keeps", keeps / MINUTE, players.stay() / SECOND),
                Fact.of("universe_sleeve", "stun", out.stun() / SECOND));
    }

    private float weakness(int rank) {
        return weakness + growth * (rank - 1);
    }

    // ------------------------------------------------------------------ what it takes

    @Override
    public void begin(ServerPlayer caster, SkillGesture gesture, int rank) {
        SleevePayload.send(caster, SleevePayload.Moment.OPENS, caster);
    }

    @Override
    public void beginBack(ServerPlayer caster) {
        SleevePayload.send(caster, SleevePayload.Moment.OPENS_AGAIN, caster);
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        LivingEntity target = target(caster).orElse(null);
        if (target == null) {
            sound(caster, SoundEvents.ENDER_EYE_DEATH, 0.5f, 0.8f);
            return false;
        }
        caster.setLastHurtMob(target);
        // the clients still have it when they are told
        if (!isTaken(caster, target, rank) || !SleeveHolds.canTake(caster, target, this)) {
            SleevePayload.send(caster, SleevePayload.Moment.RESISTED, target);
            sound(caster, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, 0.7f);
            return false;
        }
        SleevePayload.send(caster, SleevePayload.Moment.SWALLOWED, target);
        SleeveHolds.take(caster, target, this);
        sound(caster, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.8f, 0.6f);
        return true;
    }

    /** The nearest enemy ahead that no wall hides. */
    private Optional<LivingEntity> target(ServerPlayer caster) {
        return Blows.enemies(Fighter.of(caster), reach).stream().filter(other -> isAhead(caster, other) && !isOutOfReach(other)).findFirst();
    }

    private boolean isAhead(ServerPlayer caster, LivingEntity other) {
        Vec3 way = other.position().subtract(caster.position());
        float bearing = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90 - caster.getYRot();
        return Math.abs(Mth.wrapDegrees(bearing)) <= arc / 2 || way.horizontalDistance() < other.getBbWidth() / 2;
    }

    private static boolean isOutOfReach(LivingEntity other) {
        Fighter fighter = Fighter.of(other);
        return LightningStep.isLeaping(other) || SleeveHolds.isIn(other) || fighter != null && fighter.isUntouched();
    }

    private boolean isTaken(ServerPlayer caster, LivingEntity target, int rank) {
        Fighter fighter = Fighter.of(target);
        boolean weak = target.getHealth() < target.getMaxHealth() * weakness(rank) || fighter != null && fighter.isBroken();
        return weak && !isRefused(target) && !Resistance.resists(target) && !Relocation.isBarred(target, caster.position());
    }

    /** Those it never takes. */
    private boolean isRefused(LivingEntity target) {
        return target.getType().is(Tags.EntityTypes.BOSSES) || target.isPassenger() || target.isVehicle() || target.getBbHeight() > tallest
                || target instanceof FormationServant || target instanceof TrainingDummy
                || target instanceof WanderingCultivator cultivator && cultivator.skill().compareTo(best) > 0
                || !(target instanceof Player || target instanceof Mob);
    }

    // ------------------------------------------------------------------ what is in it

    @Override
    public boolean isUnderWay(Player caster) {
        return caster.hasData(CTDAttachments.SLEEVE_FULL);
    }

    @Override
    public void callBack(ServerPlayer caster) {
        SleeveHolds.release(caster, this);
    }

    static void sound(ServerPlayer caster, SoundEvent sound, float volume, float pitch) {
        caster.level().playSound(null, caster.getX(), caster.getY() + 1, caster.getZ(), sound, caster.getSoundSource(), volume, pitch);
    }
}
