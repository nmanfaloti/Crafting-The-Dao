package net.ctd.ctdmod.skill.effect;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.alchemy.flame.FlameTargets;
import net.ctd.ctdmod.network.SkillLightPayload;
import net.ctd.ctdmod.skill.SkillEffect;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Gives one's Qi to whoever one looks at, or keeps it when there is nobody.
 *
 * @param reach  in blocks
 * @param heal   in half hearts
 * @param growth what each rank adds to it, as a share of it
 * @param self   share of it that one gives oneself
 */
public record HealingPalm(float reach, float heal, float growth, float self) implements SkillEffect {
    private static final float HEART = 2;
    /** Ticks the light stays. */
    private static final int LIGHT = 30;
    private static final List<Holder<MobEffect>> POISONS = List.of(MobEffects.POISON, MobEffects.WITHER);

    public static final MapCodec<HealingPalm> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(HealingPalm::reach),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("heal").forGetter(HealingPalm::heal),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("growth").forGetter(HealingPalm::growth),
            Codec.floatRange(0, 1).fieldOf("self").forGetter(HealingPalm::self)
    ).apply(in, HealingPalm::new));

    @Override
    public MapCodec<HealingPalm> codec() {
        return CODEC;
    }

    private float amount(int rank) {
        return heal * (1 + growth * (rank - 1));
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(
                Fact.of("healing_palm", "heal", amount(rank) / HEART),
                Fact.of("healing_palm", "self", amount(rank) * self / HEART),
                Fact.of("healing_palm", "reach", reach));
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        // between players the game sees only rivals: whoever is looked at is the one who is meant
        LivingEntity other = Aim.at(caster, reach, body -> body instanceof Player || !FlameTargets.isFoe(caster, body)).orElse(null);
        LivingEntity body = other == null ? caster : other;
        float before = body.getHealth();
        body.heal(amount(rank) * (other == null ? self : 1));
        boolean cured = false;
        for (Holder<MobEffect> poison : POISONS) {
            cured |= body.removeEffect(poison);
        }
        SkillLightPayload.show(SkillLightPayload.Kind.HEAL, body, caster.position(), LIGHT);
        return cured || body.getHealth() > before;
    }
}
