package net.ctd.ctdmod.skill.effect;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.alchemy.flame.FlameTargets;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.network.SkillLightPayload;
import net.ctd.ctdmod.skill.SkillEffect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Seals the feet of the enemy one looks at: they can still strike, not walk nor jump. A dodge or a deflection saves them.
 *
 * @param reach   in blocks
 * @param ticks   how long it holds
 * @param longer  ticks more for each rank
 * @param players share of that time for a player
 * @param rest    ticks after it during which the same body cannot be sealed again
 */
public record StillnessSeal(float reach, int ticks, int longer, float players, int rest) implements SkillEffect {
    private static final float SECOND = 20;
    private static final String SEAL = "stillness_seal";

    public static final MapCodec<StillnessSeal> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(StillnessSeal::reach),
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(StillnessSeal::ticks),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("longer").forGetter(StillnessSeal::longer),
            Codec.floatRange(0, 1).fieldOf("against_players").forGetter(StillnessSeal::players),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("rest").forGetter(StillnessSeal::rest)
    ).apply(in, StillnessSeal::new));

    @Override
    public MapCodec<StillnessSeal> codec() {
        return CODEC;
    }

    private int lasts(int rank) {
        return ticks + longer * (rank - 1);
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(
                Fact.of("stillness_seal", "lasts", lasts(rank) / SECOND),
                Fact.of("stillness_seal", "players", lasts(rank) * players / SECOND),
                Fact.of("stillness_seal", "reach", reach));
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        LivingEntity target = Aim.at(caster, reach, body -> FlameTargets.isFoe(caster, body) && !LightningStep.isLeaping(body)).orElse(null);
        if (target == null || escapes(caster, target)) {
            return false;
        }
        int held = Math.max(1, Math.round(lasts(rank) * (target instanceof Player ? players : 1)));
        // nobody must be held without end
        if (!Cooldowns.start(target, SEAL, held + rest)
                || !target.addEffect(new MobEffectInstance(CTDMobEffects.ROOTED, held, 0, true, false, true), caster)) {
            return false;
        }
        caster.setLastHurtMob(target);
        SkillLightPayload.show(SkillLightPayload.Kind.SEAL, target, held);
        return true;
    }

    private static boolean escapes(ServerPlayer caster, LivingEntity target) {
        Fighter fighter = Fighter.of(target);
        if (fighter == null) {
            return false;
        }
        Defence.Outcome outcome = Defence.receive(fighter, new Incoming(caster, caster.position(), Signal.NONE, 0, true, false));
        return outcome == Defence.Outcome.DODGED || outcome == Defence.Outcome.DEFLECTED;
    }
}
