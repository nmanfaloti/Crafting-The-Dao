package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.orchard.JadeBambooBlock;
import net.ctd.ctdmod.orchard.PeachFruitBlock;
import net.ctd.ctdmod.orchard.PeachItem;
import net.ctd.ctdmod.orchard.PeachLeavesBlock;
import net.ctd.ctdmod.orchard.PeachSaplingBlock;
import net.ctd.ctdmod.orchard.TeaBushBlock;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Spirit trees, on those of the game: a peach tree on its cherry tree, a tea bush, a bamboo of jade. */
public final class CTDOrchard {
    public static final DeferredBlock<PeachSaplingBlock> PEACH_SAPLING = CTDBlocks.DR.registerBlock("immortal_peach_sapling", PeachSaplingBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_SAPLING));
    public static final BlockDefinition<PeachLeavesBlock> PEACH_LEAVES = CTDBlocks.block("Immortal Peach Leaves", id("immortal_peach_leaves"),
            properties -> new PeachLeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_LEAVES)), CTDCreativeTabIds.ALCHEMY);
    // What it drops depends on its age: see PeachFruitBlock
    public static final DeferredBlock<PeachFruitBlock> PEACH_FRUIT = CTDBlocks.DR.registerBlock("immortal_peach_fruit", PeachFruitBlock::new,
            plant(SoundType.CHERRY_LEAVES).mapColor(MapColor.COLOR_PINK).noLootTable().lightLevel(PeachFruitBlock::light));
    public static final DeferredBlock<TeaBushBlock> TEA_BUSH = CTDBlocks.DR.registerBlock("spirit_tea_bush", TeaBushBlock::new,
            plant(SoundType.AZALEA).mapColor(MapColor.PLANT));
    public static final BlockDefinition<JadeBambooBlock> JADE_BAMBOO = CTDBlocks.block("Jade Bamboo", id("jade_bamboo"),
            properties -> new JadeBambooBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO).mapColor(MapColor.EMERALD).lightLevel(JadeBambooBlock::light)),
            CTDCreativeTabIds.ALCHEMY);

    public static final ItemDefinition<ItemNameBlockItem> PEACH_PIT = CTDItems.item("Peach Pit", id("peach_pit"),
            properties -> new ItemNameBlockItem(PEACH_SAPLING.get(), properties), CTDCreativeTabIds.ALCHEMY);
    public static final ItemDefinition<PeachItem> SPIRIT_PEACH = CTDItems.item("Spirit Peach", id("spirit_peach"),
            properties -> new PeachItem(properties, false), CTDCreativeTabIds.ALCHEMY);
    public static final ItemDefinition<PeachItem> IMMORTAL_PEACH = CTDItems.item("Peach of Immortality", id("immortal_peach"),
            properties -> new PeachItem(properties, true), CTDCreativeTabIds.ALCHEMY);
    public static final ItemDefinition<ItemNameBlockItem> TEA_SEEDS = CTDItems.item("Spirit Tea Seeds", id("spirit_tea_seeds"),
            properties -> new ItemNameBlockItem(TEA_BUSH.get(), properties), CTDCreativeTabIds.ALCHEMY);
    public static final ItemDefinition<CTDBaseItem> TEA_LEAVES = CTDItems.item("Spirit Tea Leaves", id("spirit_tea_leaves"), CTDBaseItem::new, CTDCreativeTabIds.ALCHEMY);

    private CTDOrchard() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path);
    }

    private static BlockBehaviour.Properties plant(SoundType sound) {
        return BlockBehaviour.Properties.of().noCollission().noOcclusion().instabreak().randomTicks().sound(sound).pushReaction(PushReaction.DESTROY);
    }

    /** To call before the blocks and items are registered: loads the class. */
    public static void register() {
        // its fields are what is registered
    }
}
