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

/**
 * A player as an alchemist: their level and the recipes they know. Immutable; {@link Alchemists} changes and syncs it.
 *
 * @param level   1 to {@link #MAX_LEVEL}
 * @param recipes ids of the known alchemy recipes
 */
public record Alchemist(int level, Set<ResourceLocation> recipes) {
    public static final int MAX_LEVEL = 20;
    /** Levels from which one more pill can be drawn at the Opening. */
    private static final int[] PILL_LEVELS = {8, 15};

    public static final Alchemist BEGINNER = new Alchemist(1, Set.of());

    public static final Codec<Alchemist> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, MAX_LEVEL).optionalFieldOf("level", 1).forGetter(Alchemist::level),
            ResourceLocation.CODEC.listOf().optionalFieldOf("recipes", List.of())
                    .forGetter(alchemist -> List.copyOf(alchemist.recipes()))
    ).apply(instance, (level, recipes) -> new Alchemist(level, Set.copyOf(recipes))));

    public static final StreamCodec<ByteBuf, Alchemist> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Alchemist::level,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.collection(HashSet::new)),
            alchemist -> new HashSet<>(alchemist.recipes()),
            Alchemist::new);

    public Alchemist {
        level = Math.clamp(level, 1, MAX_LEVEL);
        recipes = Set.copyOf(recipes);
    }

    public boolean knows(ResourceLocation recipe) {
        return recipes.contains(recipe);
    }

    /** The most pills they can draw at the Opening. */
    public int maxPills() {
        int pills = 1;
        for (int needed : PILL_LEVELS) {
            pills += level >= needed ? 1 : 0;
        }
        return pills;
    }

    public Alchemist withLevel(int newLevel) {
        return new Alchemist(newLevel, recipes);
    }

    public Alchemist with(ResourceLocation recipe) {
        Set<ResourceLocation> known = new HashSet<>(recipes);
        known.add(recipe);
        return new Alchemist(level, known);
    }

    public Alchemist without(ResourceLocation recipe) {
        Set<ResourceLocation> known = new HashSet<>(recipes);
        known.remove(recipe);
        return new Alchemist(level, known);
    }
}
