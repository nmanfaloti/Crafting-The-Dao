package net.ctd.ctdmod.skill.effect;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.StarSwapPayload;
import net.ctd.ctdmod.skill.Resistance;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.SkillGesture;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * The caster and whom they look at change places, at once.
 *
 * @param range  in blocks
 * @param growth what each rank adds to it
 * @param stands whether an armor stand will do
 * @param soft   ticks during which a player falls slowly afterwards
 * @param after  ticks an enemy player resists the next one
 */
public record StarSwap(float range, float growth, boolean stands, int soft, int after) implements SkillEffect {
    /** How far the stars are seen from, in blocks. */
    private static final double SEEN = 64;
    /** Someone may get a little farther during the gesture, in blocks. */
    private static final double SLACK = 3;

    private static final Map<ServerPlayer, LivingEntity> AIMED = new WeakHashMap<>();

    public static final MapCodec<StarSwap> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(StarSwap::range),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("growth").forGetter(StarSwap::growth),
            Codec.BOOL.fieldOf("armor_stands").forGetter(StarSwap::stands),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("soft_fall").forGetter(StarSwap::soft),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("resisted_after").forGetter(StarSwap::after)
    ).apply(in, StarSwap::new));

    @Override
    public MapCodec<StarSwap> codec() {
        return CODEC;
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(Fact.of("star_swap", "range", reach(rank)), Fact.of("star_swap", "soft", soft / 20f));
    }

    private float reach(int rank) {
        return range + growth * (rank - 1);
    }

    // ------------------------------------------------------------------ with whom

    private Optional<LivingEntity> target(Player caster, int rank) {
        return Sight.aimed(caster, reach(rank), other -> isWanted(caster, other));
    }

    private boolean isWanted(Player caster, LivingEntity other) {
        return other instanceof ArmorStand ? stands : isFriend(caster, other) || Blows.mayHit(caster, other);
    }

    private static boolean isFriend(Player caster, LivingEntity other) {
        return other instanceof Player && other.isAlliedTo(caster);
    }

    /** A client only knows whom they look at. */
    @Override
    public Optional<Component> obstacle(Player caster, int rank) {
        Optional<LivingEntity> target = target(caster, rank);
        return target.isEmpty() ? Optional.of(told("target"))
                : target.get().getType().is(Tags.EntityTypes.BOSSES) ? Optional.of(told("boss"))
                : caster instanceof ServerPlayer player ? refusal(player, target.get()) : Optional.empty();
    }

    private static Optional<Component> refusal(ServerPlayer caster, LivingEntity target) {
        if (!isFriend(caster, target) && Resistance.resists(target)) {
            return Optional.of(told("resists"));
        }
        // each one leaves the place that the other takes: only blocks are in the way
        boolean free = !target.isPassenger() && !target.isVehicle() && !LightningStep.isLeaping(target)
                && Relocation.isAllowed(caster, target.position()) && Relocation.isAllowed(target, caster.position());
        return free ? Optional.empty() : Optional.of(told("room"));
    }

    private static Component told(String name) {
        return Component.translatable("message.ctdmod.star_swap." + name);
    }

    // ------------------------------------------------------------------ the stars

    @Override
    public void begin(ServerPlayer caster, SkillGesture gesture, int rank) {
        target(caster, rank).ifPresent(target -> {
            AIMED.put(caster, target);
            tell(caster, target, StarSwapPayload.State.BEGUN);
        });
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        LivingEntity target = AIMED.get(caster);
        if (target == null || !target.isAlive() || target.level() != caster.level() || !target.closerThan(caster, reach(rank) + SLACK) || refusal(caster, target).isPresent()
                || !isFriend(caster, target) && !Resistance.overcome(target, 0, after)) {
            SkillCaster.of(caster).refund();
            return false;
        }
        AIMED.remove(caster);
        Vec3 mine = caster.position();
        Vec3 theirs = target.position();
        tell(caster, target, StarSwapPayload.State.SWAPPED);
        Relocation.put(caster, theirs);
        Relocation.put(target, mine);
        if (target instanceof Mob creature) {
            creature.getNavigation().stop();
        }
        soften(caster);
        soften(target);
        return true;
    }

    /** They have time to find their feet. */
    private void soften(LivingEntity body) {
        if (soft > 0 && body instanceof Player) {
            body.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, soft, 0, false, false, false));
        }
    }

    @Override
    public void end(ServerPlayer caster) {
        LivingEntity target = AIMED.remove(caster);
        if (target != null) {
            tell(caster, target, StarSwapPayload.State.GONE);
        }
    }

    private static void tell(ServerPlayer caster, LivingEntity target, StarSwapPayload.State state) {
        CTDNetworking.sendNear(caster.serverLevel(), caster.position(), SEEN, new StarSwapPayload(caster.getId(), target.getId(), state, caster.position(), target.position()));
    }
}
