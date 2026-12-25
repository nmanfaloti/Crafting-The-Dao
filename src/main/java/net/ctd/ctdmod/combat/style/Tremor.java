package net.ctd.ctdmod.combat.style;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * Ground that breaks and hurts whoever stands on it. The movement shows it: see the shocks of its animation.
 *
 * @param at      ticks after the start of the technique
 * @param ahead   how far before the feet, in blocks
 * @param size    how far around it breaks, in blocks
 * @param posture what it takes from a posture
 * @param force   how many times the damage of the weapon it does
 */
public record Tremor(int at, float ahead, float size, float posture, float force) {
    public static final Codec<Tremor> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(Tremor::at),
            Codec.FLOAT.fieldOf("ahead").forGetter(Tremor::ahead),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("size").forGetter(Tremor::size),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("posture").forGetter(Tremor::posture),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("force", 1f).forGetter(Tremor::force)).apply(in, Tremor::new));
}
