package net.ctd.ctdmod.combat.style;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * How a style ends someone who is broken: a scene that both play.
 *
 * @param movement of who executes
 * @param victim   movement of who is executed
 * @param strike   when the weapon goes through, in ticks
 * @param length   how long both are held by the scene, in ticks
 * @param reach    how near one has to be, in blocks
 * @param distance how far from each other they play it, in blocks
 * @param damage   how many blows of the weapon it is worth
 */
public record ExecutionProfile(String movement, String victim, int strike, int length, float reach, float distance, float damage) {
    public static final Codec<ExecutionProfile> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.STRING.fieldOf("movement").forGetter(ExecutionProfile::movement),
            Codec.STRING.fieldOf("victim").forGetter(ExecutionProfile::victim),
            ExtraCodecs.POSITIVE_INT.fieldOf("strike").forGetter(ExecutionProfile::strike),
            ExtraCodecs.POSITIVE_INT.fieldOf("length").forGetter(ExecutionProfile::length),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(ExecutionProfile::reach),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("distance").forGetter(ExecutionProfile::distance),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(ExecutionProfile::damage)).apply(in, ExecutionProfile::new));
}
