package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * A giant sword of lightning falls on the enemy with the most health, then stays planted for a while and strikes those
 * around it. Times are in seconds, distances in blocks.
 *
 * @param every   between two swords
 * @param warning from the circle on the ground to the fall
 * @param stay    how long it stays planted
 * @param damage  of the fall under the sword
 * @param splash  damage of the fall further away
 * @param touch   damage each second to those near the planted sword
 * @param blade   how far from it one is under the sword
 * @param reach   how far it hurts
 */
public record JudgementSwordPower(int every, int warning, int stay, float damage, float splash, float touch,
        float blade, float reach) implements FusionPower {
    public static final MapCodec<JudgementSwordPower> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(JudgementSwordPower::every),
            ExtraCodecs.POSITIVE_INT.fieldOf("warning").forGetter(JudgementSwordPower::warning),
            ExtraCodecs.POSITIVE_INT.fieldOf("stay").forGetter(JudgementSwordPower::stay),
            Codec.FLOAT.fieldOf("damage").forGetter(JudgementSwordPower::damage),
            Codec.FLOAT.fieldOf("splash").forGetter(JudgementSwordPower::splash),
            Codec.FLOAT.fieldOf("touch").forGetter(JudgementSwordPower::touch),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blade").forGetter(JudgementSwordPower::blade),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(JudgementSwordPower::reach)
    ).apply(instance, JudgementSwordPower::new));

    @Override
    public MapCodec<JudgementSwordPower> codec() {
        return CODEC;
    }

    @Override
    public FusionTicker start(Fusion fusion) {
        return new JudgementSword(fusion, this);
    }

    @Override
    public List<Component> describe() {
        return List.of(FusionPower.line("judgement_sword", every, RuneEffect.number(damage)),
                FusionPower.line("judgement_sword.splash", RuneEffect.number(splash), RuneEffect.number(reach)),
                FusionPower.line("judgement_sword.stay", stay, RuneEffect.number(touch)),
                FusionPower.line("judgement_sword.warning", warning));
    }
}
