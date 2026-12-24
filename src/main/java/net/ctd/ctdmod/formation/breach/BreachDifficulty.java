package net.ctd.ctdmod.formation.breach;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * How hard it is to breach a formation, see {@link BreachGame}.
 *
 * @param rings       rings to cross
 * @param opening     width of an opening, as a share of the circle
 * @param decoys      false openings of each ring
 * @param turnSeconds a ring turns the same way at least this long
 * @param elements    how many elements to remember
 * @param seconds     time to do it all
 * @param damage      what a failure does
 */
public record BreachDifficulty(int rings, float opening, int decoys, float turnSeconds, int elements, int seconds,
        float damage) {
    /** The openings of a ring never take more than this share of it. */
    private static final float MOST_OPEN = 0.7f;

    public static final Codec<BreachDifficulty> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("rings").forGetter(BreachDifficulty::rings),
            Codec.floatRange(0.01f, 1).fieldOf("opening").forGetter(BreachDifficulty::opening),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("decoys").forGetter(BreachDifficulty::decoys),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("turn_seconds").forGetter(BreachDifficulty::turnSeconds),
            ExtraCodecs.POSITIVE_INT.fieldOf("elements").forGetter(BreachDifficulty::elements),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(BreachDifficulty::seconds),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("damage").forGetter(BreachDifficulty::damage)
    ).apply(instance, BreachDifficulty::new));

    /** The same with wider or narrower openings. */
    BreachDifficulty widened(float factor) {
        return new BreachDifficulty(rings, Math.min(opening * factor, MOST_OPEN / (decoys + 1)), decoys, turnSeconds,
                elements, seconds, damage);
    }

    /** The same with more rings, and more time for them. */
    BreachDifficulty reinforced(int moreRings, int moreSeconds) {
        return new BreachDifficulty(rings + moreRings, opening, decoys, turnSeconds, elements, seconds + moreSeconds,
                damage);
    }
}
