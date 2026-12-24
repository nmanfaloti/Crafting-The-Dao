package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/**
 * The lightning jumps from the enemy it hits to another one.
 *
 * @param share  of the damage the second enemy takes
 * @param blocks how far it can jump
 */
public record JumpEffect(float share, float blocks) implements RuneEffect {
    public static final MapCodec<JumpEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("share").forGetter(JumpEffect::share),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks").forGetter(JumpEffect::blocks)
    ).apply(instance, JumpEffect::new));

    @Override
    public MapCodec<JumpEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("jump", RuneEffect.number(blocks), RuneEffect.number(share * strength * 100));
    }
}
