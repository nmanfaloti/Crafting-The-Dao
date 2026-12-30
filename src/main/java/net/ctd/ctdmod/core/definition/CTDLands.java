package net.ctd.ctdmod.core.definition;

import java.util.Optional;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.worldgen.land.CliffFeature;
import net.ctd.ctdmod.worldgen.land.CrookedTreeFeature;
import net.ctd.ctdmod.worldgen.land.FloatingRockFeature;
import net.ctd.ctdmod.worldgen.land.GroundFeature;
import net.ctd.ctdmod.worldgen.land.GiantTreeFeature;
import net.ctd.ctdmod.worldgen.land.GiantBambooBlock;
import net.ctd.ctdmod.worldgen.land.GiantBambooFeature;
import net.ctd.ctdmod.worldgen.land.SpringTerracesFeature;
import net.ctd.ctdmod.worldgen.land.FangsFeature;
import net.ctd.ctdmod.worldgen.land.SkeletonFeature;
import net.ctd.ctdmod.worldgen.land.HotSpringFeature;
import net.ctd.ctdmod.worldgen.land.HotSpringStone;
import net.ctd.ctdmod.worldgen.land.MapleLeavesBlock;
import net.ctd.ctdmod.worldgen.land.StonePillarsFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CherryLeavesBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/** What the lands of cultivation are made of, see {@link net.ctd.ctdmod.worldgen.land.Lands}. */
public final class CTDLands {
    private static final TreeGrower MAPLE = new TreeGrower(CTDMod.MODID + ":maple", 0.4f, Optional.empty(), Optional.empty(),
            Optional.of(tree("maple_red")), Optional.of(tree("maple_golden")), Optional.empty(), Optional.empty());

    public static final BlockDefinition<MapleLeavesBlock> RED_MAPLE_LEAVES = leaves("Red Maple Leaves", "red_maple_leaves", MapColor.COLOR_RED);
    public static final BlockDefinition<MapleLeavesBlock> GOLDEN_MAPLE_LEAVES = leaves("Golden Maple Leaves", "golden_maple_leaves", MapColor.COLOR_ORANGE);
    public static final BlockDefinition<LeavesBlock> CLOUD_PINE_NEEDLES = CTDBlocks.block("Cloud Pine Needles", id("cloud_pine_needles"),
            properties -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LEAVES).mapColor(MapColor.EMERALD)), CTDCreativeTabIds.ALCHEMY);
    public static final BlockDefinition<CherryLeavesBlock> PLUM_BLOSSOMS = CTDBlocks.block("Plum Blossoms", id("plum_blossoms"),
            properties -> new CherryLeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_LEAVES).mapColor(MapColor.CRIMSON_STEM)), CTDCreativeTabIds.ALCHEMY);
    public static final BlockDefinition<LeavesBlock> BAMBOO_CANOPY = CTDBlocks.block("Bamboo Canopy", id("bamboo_canopy"),
            properties -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.EMERALD)), CTDCreativeTabIds.ALCHEMY);
    public static final BlockDefinition<GiantBambooBlock> GIANT_BAMBOO = CTDBlocks.block("Giant Bamboo", id("giant_bamboo"),
            properties -> new GiantBambooBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_BLOCK).mapColor(MapColor.EMERALD)), CTDCreativeTabIds.ALCHEMY);
    public static final BlockDefinition<SaplingBlock> MAPLE_SAPLING = CTDBlocks.block("Maple Sapling", id("maple_sapling"),
            properties -> new SaplingBlock(MAPLE, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_RED)), CTDCreativeTabIds.ALCHEMY);
    public static final BlockDefinition<HotSpringStone> HOT_SPRING_STONE = CTDBlocks.block("Hot Spring Stone", id("hot_spring_stone"),
            properties -> new HotSpringStone(BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.TERRACOTTA_WHITE)), CTDCreativeTabIds.ALCHEMY);

    public static final DeferredHolder<Feature<?>, GroundFeature> GROUND = CTDFeatures.DR.register("ground", GroundFeature::new);
    public static final DeferredHolder<Feature<?>, CrookedTreeFeature> CROOKED_TREE = CTDFeatures.DR.register("crooked_tree", CrookedTreeFeature::new);
    public static final DeferredHolder<Feature<?>, FloatingRockFeature> FLOATING_ROCK = CTDFeatures.DR.register("floating_rock", FloatingRockFeature::new);
    public static final DeferredHolder<Feature<?>, StonePillarsFeature> STONE_PILLARS = CTDFeatures.DR.register("stone_pillars", StonePillarsFeature::new);
    public static final DeferredHolder<Feature<?>, GiantTreeFeature> GIANT_TREE = CTDFeatures.DR.register("giant_tree", GiantTreeFeature::new);
    public static final DeferredHolder<Feature<?>, GiantBambooFeature> GIANT_BAMBOO_GROWTH = CTDFeatures.DR.register("giant_bamboo", GiantBambooFeature::new);
    public static final DeferredHolder<Feature<?>, SpringTerracesFeature> SPRING_TERRACES = CTDFeatures.DR.register("spring_terraces", SpringTerracesFeature::new);
    public static final DeferredHolder<Feature<?>, FangsFeature> FANGS = CTDFeatures.DR.register("fangs", FangsFeature::new);
    public static final DeferredHolder<Feature<?>, SkeletonFeature> SKELETON = CTDFeatures.DR.register("skeleton", SkeletonFeature::new);
    public static final DeferredHolder<Feature<?>, CliffFeature> CLIFF = CTDFeatures.DR.register("cliff", CliffFeature::new);
    public static final DeferredHolder<Feature<?>, HotSpringFeature> HOT_SPRING = CTDFeatures.DR.register("hot_spring", HotSpringFeature::new);

    private CTDLands() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path);
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> tree(String path) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, id("land/" + path));
    }

    private static BlockDefinition<MapleLeavesBlock> leaves(String name, String path, MapColor color) {
        return CTDBlocks.block(name, id(path), properties -> new MapleLeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(color)), CTDCreativeTabIds.ALCHEMY);
    }

    /** To call before the blocks, the items and the features are registered: loads the class. */
    public static void register() {
        // its fields are what is registered
    }
}
