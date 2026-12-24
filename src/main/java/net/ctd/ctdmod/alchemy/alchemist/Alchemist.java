package net.ctd.ctdmod.alchemy.alchemist;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * A player as an alchemist: their level, their experience and the recipes they know. Immutable; {@link Alchemists} changes and syncs it.
 *
 * @param level   1 to {@link #MAX_LEVEL}
 * @param xp      experience gained since that level
 * @param recipes ids of the known alchemy recipes
 */
public record Alchemist(int level, int xp, Set<ResourceLocation> recipes) {
    public static final int MAX_LEVEL = AlchemistSettings.MAX_LEVEL;

    public static final Alchemist BEGINNER = new Alchemist(1, 0, Set.of());

    public static final Codec<Alchemist> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, MAX_LEVEL).optionalFieldOf("level", 1).forGetter(Alchemist::level),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("xp", 0).forGetter(Alchemist::xp),
            ResourceLocation.CODEC.listOf().optionalFieldOf("recipes", List.of())
                    .forGetter(alchemist -> List.copyOf(alchemist.recipes()))
    ).apply(instance, (level, xp, recipes) -> new Alchemist(level, xp, Set.copyOf(recipes))));

    public static final StreamCodec<ByteBuf, Alchemist> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Alchemist::level,
            ByteBufCodecs.VAR_INT, Alchemist::xp,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.collection(HashSet::new)),
            alchemist -> new HashSet<>(alchemist.recipes()),
            Alchemist::new);

    public Alchemist {
        level = Math.clamp(level, 1, MAX_LEVEL);
        xp = level == MAX_LEVEL ? 0 : Math.max(0, xp);
        recipes = Set.copyOf(recipes);
    }

    public boolean knows(ResourceLocation recipe) {
        return recipes.contains(recipe);
    }

    /** The most pills they can draw at the Opening. */
    public int maxPills() {
        return 1 + reached(AlchemistSettings.PILL_LEVELS);
    }

    /** The highest rank of recipes they can refine. */
    public int maxRank() {
        return reached(AlchemistSettings.RANK_LEVELS);
    }

    /** Level needed to refine recipes of this rank. */
    public static int levelForRank(int rank) {
        return AlchemistSettings.RANK_LEVELS[Math.clamp(rank, 1, AlchemistSettings.RANK_LEVELS.length) - 1];
    }

    private int reached(int[] levels) {
        int count = 0;
        for (int needed : levels) {
            count += level >= needed ? 1 : 0;
        }
        return count;
    }

    /** How much wider they make the green zone (0.1 = +10 %). */
    public float greenZoneBonus() {
        return (level - 1) * AlchemistSettings.GREEN_ZONE_PER_LEVEL;
    }

    /** By how many percent the pills they make are less toxic. */
    public int purity() {
        return (level - 1) * AlchemistSettings.PURITY_PER_LEVEL;
    }

    // EXPERIENCE

    /** Experience from this level to the next one, 0 at the last. */
    public int xpToNext() {
        return level >= MAX_LEVEL ? 0
                : (int) Math.round(AlchemistSettings.LEVEL_BASE * Math.pow(level, AlchemistSettings.LEVEL_CURVE));
    }

    /** With more experience, and the levels it makes them reach. */
    public Alchemist gain(int amount) {
        Alchemist now = new Alchemist(level, xp + amount, recipes);
        while (now.level < MAX_LEVEL && now.xp >= now.xpToNext()) {
            now = new Alchemist(now.level + 1, now.xp - now.xpToNext(), recipes);
        }
        return now;
    }

    /** At the start of this level. */
    public Alchemist withLevel(int newLevel) {
        return new Alchemist(newLevel, 0, recipes);
    }

    public Alchemist with(ResourceLocation recipe) {
        Set<ResourceLocation> known = new HashSet<>(recipes);
        known.add(recipe);
        return new Alchemist(level, xp, known);
    }

    public Alchemist without(ResourceLocation recipe) {
        Set<ResourceLocation> known = new HashSet<>(recipes);
        known.remove(recipe);
        return new Alchemist(level, xp, known);
    }
}
