package net.ctd.ctdmod.toxicity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Pill toxicity of a player (0-100), and whether their Qi has deviated (reached 100; lasts until
 * the toxicity falls back under {@link ToxicitySettings#DEVIATION_END}).
 */
public record Toxicity(float value, boolean deviated) {
    public static final Toxicity NONE = new Toxicity(0f, false);

    public static final Codec<Toxicity> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("value").forGetter(Toxicity::value),
            Codec.BOOL.optionalFieldOf("deviated", false).forGetter(Toxicity::deviated)
    ).apply(instance, Toxicity::new));

    /** Pills are only half as strong. */
    public boolean weakensPills() {
        return value >= ToxicitySettings.WEAKER_PILLS;
    }

    /** Meditation gives half the Qi. */
    public boolean slowsMeditation() {
        return value >= ToxicitySettings.SLOWER_MEDITATION;
    }
}
