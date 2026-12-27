package net.ctd.ctdmod.combat.foe.boss.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

/**
 * The world the head of a sect takes those who fight them to.
 *
 * @param dimension one of its own, with nothing in it: its places are built when they are needed
 * @param place     what is built there, see {@link Places}
 * @param phase     the one that takes place there, and all those after it: 1 for the second one
 * @param passes    ticks before they leave, while petals cover everything
 */
public record BossWorld(ResourceKey<Level> dimension, String place, int phase, int passes) {
    /** The worlds nobody changes anything in, and that nobody stays in. */
    private static final TagKey<DimensionType> OURS = TagKey.create(Registries.DIMENSION_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "boss_worlds"));

    public static final Codec<BossWorld> CODEC = RecordCodecBuilder.create(in -> in.group(
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(BossWorld::dimension),
            Codec.STRING.validate(Places::check).fieldOf("place").forGetter(BossWorld::place),
            ExtraCodecs.POSITIVE_INT.fieldOf("phase").forGetter(BossWorld::phase),
            ExtraCodecs.POSITIVE_INT.fieldOf("passes").forGetter(BossWorld::passes)).apply(in, BossWorld::new));

    public static boolean is(Level level) {
        return level.dimensionTypeRegistration().is(OURS);
    }
}
