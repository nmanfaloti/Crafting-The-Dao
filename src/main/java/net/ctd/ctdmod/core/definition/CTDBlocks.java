package net.ctd.ctdmod.core.definition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import org.slf4j.Logger;

import javax.annotation.Nullable;

import com.google.common.base.Preconditions;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.FlameHearthBlock;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.block.CTDBaseBlock;
import net.ctd.ctdmod.block.CTDBaseBlockItem;
import net.ctd.ctdmod.block.decor.Ambiences;
import net.ctd.ctdmod.block.decor.ChainAnchorBlock;
import net.ctd.ctdmod.block.living.LivingBuildBlock;
import net.ctd.ctdmod.block.decor.CultBannerBlock;
import net.ctd.ctdmod.block.decor.CushionBlock;
import net.ctd.ctdmod.block.decor.DecorBlock;
import net.ctd.ctdmod.block.decor.GuqinBlock;
import net.ctd.ctdmod.block.decor.GiantChainBlock;
import net.ctd.ctdmod.block.decor.LitDecorBlock;
import net.ctd.ctdmod.block.decor.StackedDecorBlock;
import net.ctd.ctdmod.block.decor.SwordRackBlock;
import net.ctd.ctdmod.block.decor.WarDrumBlock;
import net.ctd.ctdmod.block.misc.SpiritStones;
import net.ctd.ctdmod.block.misc.SpiritVein;
import net.ctd.ctdmod.block.alchemy.AlchemyCauldron;
import net.ctd.ctdmod.block.formation.ElementalRuneBlock;
import net.ctd.ctdmod.block.formation.FormationCenterRuneBlock;
import net.ctd.ctdmod.block.formation.FormationCoreBlock;
import net.ctd.ctdmod.block.formation.FormationFlagBlock;
import net.ctd.ctdmod.block.formation.FormationRuneBlock;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.combat.foe.TrainingDummyBlock;
import net.ctd.ctdmod.core.MainCreativeTab;
import net.ctd.ctdmod.multiblock.MultiblockFillerBlock;
import net.ctd.ctdmod.multiblock.MultiblockPartBlock;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Central registry for all custom blocks in the mod.
 * <p>
 * Blocks are registered via {@link #DR}; each block gets a corresponding {@link BlockItem} unless
 * a custom item factory is provided. Use the private {@code block(...)} methods to register new blocks.
 */
public class CTDBlocks {
    public static final DeferredRegister.Blocks DR = DeferredRegister.createBlocks(CTDMod.MODID);

    public static final List<BlockDefinition<?>> BLOCKS = new ArrayList<>();
    /** Pieces of multiblock structures; they share {@link CTDBlockEntities#MULTIBLOCK_PART}. */
    public static final List<BlockDefinition<MultiblockPartBlock>> MULTIBLOCK_PARTS = new ArrayList<>();

    /** Light of the runes of a running formation. */
    private static final int RUNE_LIGHT = 10;

    // -------------------------------------------------------------------------
    // BLOCKS
    // -------------------------------------------------------------------------

    /** The clay cauldron (rank 1). Keeps its first id so existing worlds still have it. */
    public static final BlockDefinition<AlchemyCauldron> ALCHEMY_CAULDRON = block(
            "Clay Cauldron",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "alchemy_cauldron"),
            // Same hardness as the vanilla cauldron; needs a stone pickaxe or better to drop
            // (see the mineable/pickaxe and needs_stone_tool tags and the loot table)
            props -> new AlchemyCauldron(props.noOcclusion().mapColor(MapColor.STONE)
                    .strength(2.0f).requiresCorrectToolForDrops().sound(SoundType.STONE)),
            CTDCreativeTabIds.ALCHEMY
    );

    // Cauldron cores of the multiblock tiers (see data/ctdmod/ctdmod/cauldron_tier/)
    public static final BlockDefinition<AlchemyCauldron> BRONZE_CAULDRON = cauldron("Bronze Cauldron", "bronze_cauldron", MapColor.COLOR_ORANGE, 3.0f, SoundType.COPPER);
    public static final BlockDefinition<AlchemyCauldron> JADE_CAULDRON = cauldron("Jade Cauldron", "jade_cauldron", MapColor.EMERALD, 4.0f, SoundType.STONE);
    public static final BlockDefinition<AlchemyCauldron> DRAGON_CAULDRON = cauldron("Dragon Cauldron", "dragon_cauldron", MapColor.GOLD, 5.0f, SoundType.METAL);

    // Pieces of the cauldron structures (see data/ctdmod/ctdmod/multiblock/)
    public static final BlockDefinition<MultiblockPartBlock> BRONZE_CAULDRON_LEG = part("Bronze Cauldron Leg", "bronze_cauldron_leg", MapColor.COLOR_ORANGE, 3.0f, SoundType.COPPER);
    public static final BlockDefinition<MultiblockPartBlock> BRONZE_CAULDRON_LID = part("Bronze Cauldron Lid", "bronze_cauldron_lid", MapColor.COLOR_ORANGE, 3.0f, SoundType.COPPER);
    public static final BlockDefinition<MultiblockPartBlock> JADE_CAULDRON_LEG = part("Jade Cauldron Leg", "jade_cauldron_leg", MapColor.EMERALD, 4.0f, SoundType.STONE);
    public static final BlockDefinition<MultiblockPartBlock> JADE_CAULDRON_WALL = part("Jade Cauldron Wall", "jade_cauldron_wall", MapColor.EMERALD, 4.0f, SoundType.STONE);
    public static final BlockDefinition<MultiblockPartBlock> JADE_CAULDRON_LID = part("Jade Cauldron Lid", "jade_cauldron_lid", MapColor.EMERALD, 4.0f, SoundType.STONE);
    public static final BlockDefinition<MultiblockPartBlock> DRAGON_CAULDRON_BASE = part("Dragon Cauldron Base", "dragon_cauldron_base", MapColor.GOLD, 5.0f, SoundType.METAL);
    public static final BlockDefinition<MultiblockPartBlock> DRAGON_CAULDRON_WALL = part("Dragon Cauldron Wall", "dragon_cauldron_wall", MapColor.GOLD, 5.0f, SoundType.METAL);
    public static final BlockDefinition<MultiblockPartBlock> DRAGON_CAULDRON_LID = part("Dragon Cauldron Lid", "dragon_cauldron_lid", MapColor.GOLD, 5.0f, SoundType.METAL);

    /** Holds the flame of a player under a cauldron. */
    public static final BlockDefinition<FlameHearthBlock> FLAME_HEARTH = block(
            "Flame Brazier",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flame_hearth"),
            props -> new FlameHearthBlock(props.noOcclusion().mapColor(MapColor.STONE)
                    .strength(3.0f).requiresCorrectToolForDrops().sound(SoundType.COPPER)),
            CTDCreativeTabIds.ALCHEMY
    );

    /** Where a venomous insect is raised. */
    public static final BlockDefinition<net.ctd.ctdmod.insect.InsectJarBlock> INSECT_JAR = block(
            "Insect Jar",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "insect_jar"),
            props -> new net.ctd.ctdmod.insect.InsectJarBlock(props.noOcclusion().mapColor(MapColor.WOOD).strength(0.8f).sound(SoundType.GLASS)),
            net.ctd.ctdmod.insect.InsectJarItem::new,
            CTDCreativeTabIds.ALCHEMY
    );

    /** Holds Qi for the herbs. */
    public static final BlockDefinition<net.ctd.ctdmod.garden.SpiritSoilBlock> SPIRIT_SOIL = block(
            "Spirit Soil",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spirit_soil"),
            props -> new net.ctd.ctdmod.garden.SpiritSoilBlock(props.mapColor(MapColor.DIRT).strength(0.6f).sound(SoundType.ROOTED_DIRT).lightLevel(net.ctd.ctdmod.garden.SpiritSoilBlock::light)),
            CTDCreativeTabIds.ALCHEMY
    );

    /** Where bees awaken. */
    public static final BlockDefinition<net.ctd.ctdmod.garden.SpiritHiveBlock> SPIRIT_HIVE = block(
            "Spirit Hive",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spirit_hive"),
            props -> new net.ctd.ctdmod.garden.SpiritHiveBlock(props.noOcclusion().mapColor(MapColor.WOOD).strength(0.8f).sound(SoundType.WOOD)),
            CTDCreativeTabIds.ALCHEMY
    );

    /** Herbs hang there to dry. */
    public static final BlockDefinition<net.ctd.ctdmod.remedy.DryingRackBlock> DRYING_RACK = block(
            "Drying Rack",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "drying_rack"),
            props -> new net.ctd.ctdmod.remedy.DryingRackBlock(props.noOcclusion().mapColor(MapColor.WOOD).strength(1).sound(SoundType.WOOD)),
            CTDCreativeTabIds.ALCHEMY
    );

    /** Cooks spirit dishes over a fire. */
    public static final BlockDefinition<net.ctd.ctdmod.cuisine.CookingPotBlock> COOKING_POT = block(
            "Spirit Cooking Pot",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "cooking_pot"),
            props -> new net.ctd.ctdmod.cuisine.CookingPotBlock(props.noOcclusion().mapColor(MapColor.METAL).strength(2).sound(SoundType.LANTERN)),
            CTDCreativeTabIds.ALCHEMY
    );

    /** A table for a whole pot, shared by a sect. */
    public static final BlockDefinition<net.ctd.ctdmod.cuisine.FeastBlock> FEAST = block(
            "Feast Table",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "feast"),
            props -> new net.ctd.ctdmod.cuisine.FeastBlock(props.noOcclusion().mapColor(MapColor.WOOD).strength(1).sound(SoundType.WOOD)),
            net.ctd.ctdmod.cuisine.FeastItem::new,
            CTDCreativeTabIds.ALCHEMY
    );

    /** Where the herbalist of a village works. */
    public static final BlockDefinition<net.ctd.ctdmod.village.HerbStallBlock> HERB_STALL = block(
            "Herb Stall",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "herb_stall"),
            props -> new net.ctd.ctdmod.village.HerbStallBlock(props.noOcclusion().mapColor(MapColor.WOOD).strength(1.5f).sound(SoundType.WOOD)),
            CTDCreativeTabIds.ALCHEMY
    );

    /** Turns dried herbs to powder. */
    public static final BlockDefinition<net.ctd.ctdmod.remedy.MortarBlock> MORTAR = block(
            "Mortar",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "mortar"),
            props -> new net.ctd.ctdmod.remedy.MortarBlock(props.noOcclusion().mapColor(MapColor.STONE).strength(1.5f).sound(SoundType.STONE)),
            CTDCreativeTabIds.ALCHEMY
    );

    /** A body of straw to learn to fight. */
    public static final BlockDefinition<TrainingDummyBlock> TRAINING_DUMMY = block(
            "Training Dummy",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "training_dummy"),
            props -> new TrainingDummyBlock(props.noOcclusion().mapColor(MapColor.WOOD).strength(1.5f).sound(SoundType.WOOD)
                    .pushReaction(PushReaction.BLOCK))
    );

    /** Fills the empty places of formed structures; placed by the structures only, so it has no item. */
    public static final DeferredBlock<MultiblockFillerBlock> MULTIBLOCK_FILLER = DR.registerBlock("multiblock_filler",
            props -> new MultiblockFillerBlock(props.noOcclusion().noLootTable().strength(3f, 1200f).randomTicks()
                    .pushReaction(PushReaction.BLOCK).isValidSpawn((state, level, pos, type) -> false)));

    public static final BlockDefinition<SpiritStones> SPIRIT_STONES = block(
            "Spirit Stones",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spirit_stones"),
            // Même dureté que les minerais ; il faut une pioche en fer (tags mineable/pickaxe et needs_iron_tool)
            props -> new SpiritStones(props.noOcclusion().mapColor(MapColor.STONE)
                    .strength(3.0f).requiresCorrectToolForDrops().sound(SoundType.AMETHYST)
                    .lightLevel(state -> SpiritStones.LUMIERE)),
            CTDCreativeTabIds.ALCHEMY
    );

    public static final BlockDefinition<SpiritVein> SPIRIT_VEIN = block(
            "spirit_vein",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spirit_vein"),
            // Même dureté que les minerais des abîmes ; un piston ne peut pas la rapporter à la maison
            props -> new SpiritVein(props.mapColor(MapColor.DEEPSLATE).pushReaction(PushReaction.BLOCK)
                    .strength(4.5f, 3.0f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)
                    .lightLevel(state -> SpiritVein.LUMIERE)),
            CTDCreativeTabIds.ALCHEMY
    );

    public static final BlockDefinition<FormationCoreBlock> FORMATION_CORE = block(
            "formation_core",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_core"),
            props -> new FormationCoreBlock(props.noOcclusion().mapColor(MapColor.STONE).strength(2.0f)
                    .sound(SoundType.STONE))
    );

    public static final BlockDefinition<FormationFlagBlock> FORMATION_FLAG = block(
            "formation_flag",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_flag"),
            props -> new FormationFlagBlock(props.noOcclusion().mapColor(MapColor.WOOD).strength(0.5f)
                    .sound(SoundType.WOOD))
    );

    /** Moves the parts of a build; placed by the structures only, so it has no item. */
    public static final DeferredBlock<LivingBuildBlock> LIVING_BUILD = DR.registerBlock("living_build", LivingBuildBlock::new,
            Properties.of().noCollission().noOcclusion().noLootTable().strength(-1, 3600000));

    /** The runes have no item: they can only be drawn, see {@code RuneDrawing}. */
    public static final DeferredBlock<FormationRuneBlock> FORMATION_RUNE =
            DR.registerBlock("formation_rune", FormationRuneBlock::new, runeProperties());

    public static final DeferredBlock<FormationCenterRuneBlock> FORMATION_CENTER_RUNE =
            DR.registerBlock("formation_center_rune", FormationCenterRuneBlock::new, runeProperties());

    public static final DeferredBlock<ElementalRuneBlock> ELEMENTAL_RUNE =
            DR.registerBlock("elemental_rune", ElementalRuneBlock::new, runeProperties());

    // Furniture of the sects; models and textures are drawn by tools/decor/alchemy_room_blocks.py
    public static final BlockDefinition<DecorBlock> PILL_SHELF = decor("Pill Shelf", "pill_shelf", wood(3),
            DecorBlock.Ambience.NONE, new double[] {0, 0, 0, 16, 16, 7});
    public static final BlockDefinition<StackedDecorBlock> APOTHECARY_CABINET = cabinet("Apothecary Cabinet", "apothecary_cabinet", 14);
    public static final BlockDefinition<StackedDecorBlock> SCROLL_RACK = cabinet("Scroll Rack", "scroll_rack", 10);
    public static final BlockDefinition<CushionBlock> MEDITATION_CUSHION = cushion("Meditation Cushion", "meditation_cushion", 5, Ambiences.MEDITATION);
    public static final BlockDefinition<DecorBlock> CRYSTAL_LAMP_QI = lamp("Qi Crystal Lamp", "crystal_lamp_qi", 0x7ff5e4);
    public static final BlockDefinition<DecorBlock> CRYSTAL_LAMP_FIRE = lamp("Fire Crystal Lamp", "crystal_lamp_fire", 0xffa84f);
    public static final BlockDefinition<DecorBlock> CRYSTAL_LAMP_WOOD = lamp("Wood Crystal Lamp", "crystal_lamp_wood", 0xa2ee78);
    public static final BlockDefinition<DecorBlock> FORMATION_TABLE = decor("Formation Table", "formation_table", wood(7),
            Ambiences.FORMATION, new double[] {0, 8, 0, 16, 10, 16}, new double[] {1, 0, 1, 15, 8, 15});
    public static final BlockDefinition<DecorBlock> INCENSE_BURNER = decor("Qi Incense Burner", "incense_burner", bronze(9),
            Ambiences.INCENSE, new double[] {1, 0, 2, 15, 12, 14});
    public static final BlockDefinition<DecorBlock> HERB_RACK = decor("Herb Drying Rack", "herb_rack", wood(0),
            DecorBlock.Ambience.NONE, new double[] {0, 0, 3, 16, 24, 5}, new double[] {2, 0, 8, 14, 1, 15});
    public static final BlockDefinition<DecorBlock> ARHAT_STATUE = decor("Gilded Arhat", "arhat_statue", bronze(4),
            Ambiences.GILDED, new double[] {1, 0, 1, 15, 6, 15}, new double[] {3, 6, 4, 13, 20, 12});
    public static final BlockDefinition<DecorBlock> TEMPLE_BANNER = decor("Temple Banner", "temple_banner",
            Properties.of().mapColor(MapColor.COLOR_RED).strength(0.5f).sound(SoundType.WOOL).ignitedByLava().noCollission(),
            DecorBlock.Ambience.NONE, new double[] {0, 0, 0, 16, 16, 2});
    public static final BlockDefinition<DecorBlock> PALACE_LANTERN = decor("Palace Lantern", "palace_lantern", wood(15),
            Ambiences.LANTERN, new double[] {2, 1, 2, 14, 16, 14});
    public static final BlockDefinition<DecorBlock> LOTUS_VASE = decor("Lotus Vase", "lotus_vase", bronze(0),
            DecorBlock.Ambience.NONE, new double[] {4, 0, 4, 12, 10, 12});
    public static final BlockDefinition<DecorBlock> FRUIT_OFFERING = decor("Fruit Offering", "fruit_offering", bronze(0),
            DecorBlock.Ambience.NONE, new double[] {2, 0, 2, 14, 7, 14});
    public static final BlockDefinition<DecorBlock> QI_GEODE = decor("Qi Geode", "qi_geode",
            Properties.of().mapColor(MapColor.COLOR_CYAN).strength(1.5f).sound(SoundType.AMETHYST_CLUSTER).lightLevel(state -> 9),
            Ambiences.QI_GEODE, new double[] {2, 0, 2, 14, 14, 14});
    public static final BlockDefinition<CushionBlock> PRAYER_CUSHION = cushion("Prayer Cushion", "prayer_cushion", 0, DecorBlock.Ambience.NONE);
    public static final BlockDefinition<SwordRackBlock> SWORD_RACK = block("Sword Rack",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sword_rack"), ignored -> new SwordRackBlock(wood(0).noOcclusion()));
    public static final BlockDefinition<DecorBlock> FOLDING_SCREEN = decor("Folding Screen", "folding_screen", wood(0),
            DecorBlock.Ambience.NONE, new double[] {0, 0, 6, 16, 24, 10});
    public static final BlockDefinition<DecorBlock> INK_SCROLL = decor("Ink Landscape Scroll", "ink_scroll",
            Properties.of().mapColor(MapColor.SAND).strength(0.5f).sound(SoundType.WOOL).ignitedByLava().noCollission(),
            DecorBlock.Ambience.NONE, new double[] {1, 0, 0, 15, 16, 2});
    public static final BlockDefinition<DecorBlock> TEA_TABLE = decor("Tea Table", "tea_table", wood(0),
            Ambiences.STEAM, new double[] {0, 0, 1, 16, 7, 15});
    public static final BlockDefinition<GuqinBlock> GUQIN_TABLE = block("Guqin Table", ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "guqin_table"),
            ignored -> new GuqinBlock(wood(0).noOcclusion(), DecorBlock.Ambience.NONE, new double[] {0, 0, 4, 16, 11, 12}));
    public static final BlockDefinition<DecorBlock> PENJING = decor("Penjing Pine", "penjing", bronze(0),
            DecorBlock.Ambience.NONE, new double[] {2, 0, 4, 14, 14, 12});
    public static final BlockDefinition<DecorBlock> FLOOR_LAMP = decor("Paper Floor Lamp", "floor_lamp", wood(15),
            DecorBlock.Ambience.NONE, new double[] {4, 0, 4, 12, 24, 12});

    // Flowers of the sects; drawn by tools/decor/sect_flowers.py
    public static final BlockDefinition<DecorBlock> SCARLET_PEONY = flower("Scarlet Peony", "scarlet_peony", MapColor.COLOR_RED, 0, 14);
    public static final BlockDefinition<DecorBlock> AZURE_ORCHID = flower("Azure Orchid", "azure_orchid", MapColor.COLOR_LIGHT_BLUE, 0, 16);
    public static final BlockDefinition<DecorBlock> GOLDEN_CHRYSANTHEMUM = flower("Golden Chrysanthemum", "golden_chrysanthemum", MapColor.COLOR_YELLOW, 0, 13);
    public static final BlockDefinition<DecorBlock> INK_LOTUS = flower("Ink Lotus", "ink_lotus", MapColor.COLOR_BLACK, 6, 9);
    public static final BlockDefinition<DecorBlock> VIPER_LILY = flower("Viper Lily", "viper_lily", MapColor.COLOR_LIGHT_GREEN, 5, 14);
    public static final BlockDefinition<DecorBlock> WIDOW_BELL = flower("Widow Bell", "widow_bell", MapColor.COLOR_PURPLE, 4, 14);
    public static final BlockDefinition<DecorBlock> GHOST_POPPY = flower("Ghost Poppy", "ghost_poppy", MapColor.SNOW, 4, 14);

    // Furniture of the demonic cult; drawn by tools/decor/demonic_cult_blocks.py
    public static final BlockDefinition<LitDecorBlock> BLOOD_BRAZIER = lit("Blood Brazier", "blood_brazier", iron(0), Ambiences.BLOOD_BRAZIER,
            new double[] {2, 0, 2, 14, 9, 14}, new double[] {1, 9, 1, 15, 16, 15});
    public static final BlockDefinition<LitDecorBlock> SOUL_BRAZIER = lit("Soul Brazier", "soul_brazier", iron(0), Ambiences.SOUL_BRAZIER,
            new double[] {2, 0, 2, 14, 9, 14}, new double[] {1, 9, 1, 15, 16, 15});
    public static final BlockDefinition<LitDecorBlock> SKULL_LANTERN = lit("Skull Lantern", "skull_lantern", bone(0), Ambiences.SKULL_LANTERN,
            new double[] {3, 1, 3, 13, 16, 13});
    public static final BlockDefinition<LitDecorBlock> BLOOD_CANDLES = lit("Blood Candles", "blood_candles", bone(0), Ambiences.CANDLES,
            new double[] {1, 0, 2, 15, 10, 14});
    public static final BlockDefinition<DecorBlock> DEMON_BANNER = decor("Demon Banner", "demon_banner", Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.5f).sound(SoundType.WOOL).ignitedByLava().noCollission(), DecorBlock.Ambience.NONE,
            new double[] {0, 0, 0, 16, 16, 2});
    public static final BlockDefinition<CushionBlock> DEMON_PELT = cushion("Demon Pelt", "demon_pelt", 0, DecorBlock.Ambience.NONE);
    public static final BlockDefinition<CushionBlock> BLOOD_CUSHION = cushion("Blood Cushion", "blood_cushion", 5, Ambiences.BLOOD);
    public static final BlockDefinition<SwordRackBlock> BONE_WEAPON_RACK = block("Bone Weapon Rack",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "bone_weapon_rack"), ignored -> new SwordRackBlock(bone(3).noOcclusion()));
    public static final BlockDefinition<WarDrumBlock> WAR_DRUM = block("War Drum",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "war_drum"), ignored -> new WarDrumBlock(wood(0).noOcclusion()));
    public static final BlockDefinition<DecorBlock> BLOOD_ALTAR = decor("Blood Altar", "blood_altar", iron(10), Ambiences.BLOOD,
            new double[] {1, 0, 1, 15, 9, 15}, new double[] {0, 9, 0, 16, 12, 16});
    public static final BlockDefinition<DecorBlock> DEMON_MASK = decor("Demon Mask", "demon_mask", bone(4), DecorBlock.Ambience.NONE,
            new double[] {3, 0, 0, 13, 15, 5});
    public static final BlockDefinition<DecorBlock> ANCESTOR_TABLET = decor("Ancestor Tablet", "ancestor_tablet", iron(6), Ambiences.SOULS,
            new double[] {3, 0, 4, 13, 14, 12});
    public static final BlockDefinition<DecorBlock> FORBIDDEN_TOME = decor("Forbidden Tome", "forbidden_tome", bone(6), Ambiences.WHISPERS,
            new double[] {4, 0, 4, 12, 10, 12}, new double[] {1, 10, 3, 15, 14, 13});
    public static final BlockDefinition<DecorBlock> POISON_CAULDRON = decor("Poison Cauldron", "poison_cauldron", iron(9), Ambiences.VENOM,
            new double[] {1, 0, 1, 15, 13, 15});
    public static final BlockDefinition<DecorBlock> POISON_SHELF = decor("Poison Shelf", "poison_shelf", wood(6), DecorBlock.Ambience.NONE,
            new double[] {0, 0, 0, 16, 16, 7});
    public static final BlockDefinition<DecorBlock> WAR_TABLE = decor("War Table", "war_table", wood(0), DecorBlock.Ambience.NONE,
            new double[] {0, 0, 0, 16, 11, 16});
    public static final BlockDefinition<DecorBlock> HANGING_CAGE = decor("Hanging Cage", "hanging_cage", iron(0), DecorBlock.Ambience.NONE,
            new double[] {2, 0, 2, 14, 16, 14});
    public static final BlockDefinition<DecorBlock> SMITH_RACK = decor("Smith Tool Rack", "smith_rack", wood(0), DecorBlock.Ambience.NONE,
            new double[] {0, 1, 0, 16, 15, 3});
    public static final BlockDefinition<DecorBlock> DEMON_STATUE = decor("Demon Guardian", "demon_statue", iron(4), DecorBlock.Ambience.NONE,
            new double[] {1, 0, 1, 15, 3, 15}, new double[] {3, 3, 3, 13, 24, 13});
    public static final BlockDefinition<DecorBlock> SOUL_JAR = decor("Soul Jar", "soul_jar", iron(7), Ambiences.SOULS,
            new double[] {2, 0, 2, 14, 15, 14});
    public static final BlockDefinition<CushionBlock> DEMON_THRONE = block("Demon Throne",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "demon_throne"), ignored -> new CushionBlock(iron(10).noOcclusion(), Ambiences.BLOOD, 14 / 16.));
    public static final BlockDefinition<DecorBlock> GREAT_BELLOWS = decor("Great Bellows", "great_bellows", wood(0), DecorBlock.Ambience.NONE,
            new double[] {0, 0, 0, 16, 14, 16});
    public static final BlockDefinition<DecorBlock> CHAINED_SKELETON = decor("Chained Skeleton", "chained_skeleton", bone(0).noCollission(), DecorBlock.Ambience.NONE,
            new double[] {3, 0, 0, 13, 16, 8});
    public static final BlockDefinition<CultBannerBlock> CULT_BANNER = block("Cult Banner",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "cult_banner"), ignored -> new CultBannerBlock(bone(0).noOcclusion().noCollission()));
    public static final BlockDefinition<GiantChainBlock> GIANT_CHAIN = block("Giant Chain",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "giant_chain"), ignored -> new GiantChainBlock(iron(0).noOcclusion(), 1));
    public static final BlockDefinition<GiantChainBlock> COLOSSAL_CHAIN = block("Colossal Chain",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "colossal_chain"), ignored -> new GiantChainBlock(iron(0).noOcclusion(), 2));
    public static final BlockDefinition<ChainAnchorBlock> CHAIN_ANCHOR = block("Chain Anchor",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "chain_anchor"), ignored -> new ChainAnchorBlock(iron(0).noOcclusion()));

    // -------------------------------------------------------------------------
    // BLOCKS ENTITY TEST
    // -------------------------------------------------------------------------

    // -------------------------------------------------------------------------
    // Registration API
    // -------------------------------------------------------------------------

    private static Properties wood(int light) {
        return Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.WOOD).ignitedByLava().lightLevel(state -> light);
    }

    private static Properties bronze(int light) {
        return Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.0f).sound(SoundType.COPPER).lightLevel(state -> light);
    }

    private static Properties iron(int light) {
        return Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0f).sound(SoundType.NETHERITE_BLOCK).lightLevel(state -> light);
    }

    private static Properties bone(int light) {
        return Properties.of().mapColor(MapColor.SAND).strength(1.5f).sound(SoundType.BONE_BLOCK).lightLevel(state -> light);
    }

    private static BlockDefinition<LitDecorBlock> lit(String englishName, String path, Properties properties,
            DecorBlock.Ambience ambience, double[]... boxes) {
        return block(englishName, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path),
                ignored -> new LitDecorBlock(properties.noOcclusion(), ambience, boxes));
    }

    private static BlockDefinition<DecorBlock> decor(String englishName, String path, Properties properties,
            DecorBlock.Ambience ambience, double[]... boxes) {
        return block(englishName, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path),
                ignored -> new DecorBlock(properties.noOcclusion(), ambience, boxes));
    }

    private static BlockDefinition<DecorBlock> flower(String englishName, String path, MapColor colour, int light, double height) {
        return decor(englishName, path, Properties.of().mapColor(colour).instabreak().sound(SoundType.GRASS).noCollission().lightLevel(state -> light),
                DecorBlock.Ambience.NONE, new double[] {2, 0, 2, 14, height, 14});
    }

    private static BlockDefinition<CushionBlock> cushion(String englishName, String path, int light, DecorBlock.Ambience ambience) {
        return block(englishName, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path), ignored -> new CushionBlock(
                Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.5f).sound(SoundType.WOOL).lightLevel(state -> light).noOcclusion(), ambience));
    }

    private static BlockDefinition<DecorBlock> lamp(String englishName, String path, int colour) {
        return decor(englishName, path, bronze(15), Ambiences.sparks(colour), new double[] {4, 0, 4, 12, 14, 12});
    }

    private static BlockDefinition<StackedDecorBlock> cabinet(String englishName, String path, int depth) {
        return block(englishName, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path),
                ignored -> new StackedDecorBlock(wood(0).noOcclusion(), new double[] {0, 0, 0, 16, 16, depth}));
    }

    private static Properties runeProperties() {
        return Properties.of().mapColor(MapColor.NONE).noCollission().noOcclusion().instabreak().noLootTable()
                .sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY)
                .lightLevel(state -> state.getValue(FormationRuneBlock.LIT) && !state.getValue(FormationRuneBlock.DIM)
                        ? RUNE_LIGHT : 0);
    }

    /** An alchemy cauldron core: needs a pickaxe of stone or better to drop, like the clay one. */
    private static BlockDefinition<AlchemyCauldron> cauldron(String englishName, String path, MapColor color,
            float strength, SoundType sound) {
        return block(englishName, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path),
                props -> new AlchemyCauldron(props.noOcclusion().mapColor(color)
                        .strength(strength).requiresCorrectToolForDrops().sound(sound)),
                CTDCreativeTabIds.ALCHEMY);
    }

    /** A multiblock piece; see-through so that a formed (invisible) piece hides nothing behind it. */
    private static BlockDefinition<MultiblockPartBlock> part(String englishName, String path, MapColor color,
            float strength, SoundType sound) {
        BlockDefinition<MultiblockPartBlock> definition = block(englishName,
                ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path),
                props -> new MultiblockPartBlock(props.noOcclusion().mapColor(color)
                        .strength(strength).requiresCorrectToolForDrops().sound(sound)),
                CTDCreativeTabIds.ALCHEMY);
        MULTIBLOCK_PARTS.add(definition);
        return definition;
    }

    /**
     * Returns an unmodifiable list of all registered block definitions.
     *
     * @return the list of {@link BlockDefinition}s
     */
    public static List<BlockDefinition<?>> getBlocks(){
        return Collections.unmodifiableList(BLOCKS);
    }

    /**
     * Registers a block and its item with default item factory, no creative tab.
     *
     * @param englishName   The readable English name of the block.
     * @param id            The {@link ResourceLocation} for the block (this mod's namespace).
     * @param blockSupplier Factory for the block from {@link Properties}.
     * @return A {@link BlockDefinition} for the block and its item.
     */
    private static <T extends Block> BlockDefinition<T> block(final String englishName, final ResourceLocation id,  final Function<Properties, T> blockSupplier){
        return block(englishName, id, blockSupplier, null, null);
    }

    /**
     * Registers a block and its item with default item factory and optional creative tab.
     *
     * @param englishName   The readable English name of the block.
     * @param id            The {@link ResourceLocation} for the block (this mod's namespace).
     * @param blockSupplier Factory for the block from {@link Properties}.
     * @param group         The creative tab for the block's item, or {@code null}.
     * @return A {@link BlockDefinition} for the block and its item.
     */
    static <T extends Block> BlockDefinition<T> block(final String englishName, final ResourceLocation id,  final Function<Properties, T> blockSupplier, final ResourceKey<CreativeModeTab> group){
        return block(englishName, id, blockSupplier, null, group);
    }

    /**
    * Registers a new block and its corresponding item.
    *
    * <p>This method creates and registers a block through {@link net.neoforged.neoforge.registries.DeferredRegister},
    * and automatically creates a matching {@link BlockItem}, unless a custom item factory is provided.</p>
    *
    * @param englishName   The readable English name of the block (for internal and localization use).
    * @param id            The {@link ResourceLocation} identifying the block (must belong to this mod's namespace).
    * @param blockSupplier A factory function that takes {@link Properties} and returns the block instance.
    * @param itemFactory   (Optional) A factory to create a custom {@link BlockItem}. If {@code null}, a default item is used.
    * @param group         (Optional) The creative mode tab where the block’s item will appear. If {@code null}, it is added to the main CTD tab.
    * 
    * @return A {@link BlockDefinition} object containing both the block and its registered item.
    * 
    * @throws IllegalArgumentException If the given {@code id} does not belong to this mod’s namespace.
    * @throws IllegalStateException    If a non-null {@code itemFactory} returns a null item.
    */
    private static <T extends Block> BlockDefinition<T> block(
            final String englishName,
            final ResourceLocation id,
            final Function<Properties, T> blockSupplier,
            @Nullable final BiFunction<Block, Item.Properties, BlockItem> itemFactory,
            @Nullable final ResourceKey<CreativeModeTab> group) {
        Preconditions.checkArgument(id.getNamespace().equals(CTDMod.MODID), "Can only register for CTDMod");

        // Enregistrement du bloc via NeoForge DeferredRegister
        CTDMod.LOGGER.info("Registering block " + id + "path : " + id.getPath());
        final var deferredBlock = DR.registerBlock(id.getPath(), blockSupplier);
        final var deferredItem = CTDItems.DR.registerItem(id.getPath(), (properties) -> {
            final var block = deferredBlock.get();
            if (itemFactory != null) {
                final var item = itemFactory.apply(block, properties);
                if (item == null) {
                    throw new IllegalStateException("The item factory returned null for block " + id);
                }
                return item;
            } else if (block instanceof CTDBaseBlock) {
                return new CTDBaseBlockItem(block, properties);
            } else {
                return new BlockItem(block, properties);
            }
        });

        final var itemDef = new ItemDefinition<>(englishName, deferredItem);

        if (group != null) {
            MainCreativeTab.addExternal(group, itemDef);
        } else {
            MainCreativeTab.add(itemDef);
        }
        final BlockDefinition<T> definition = new BlockDefinition<>(englishName, deferredBlock, itemDef);

        BLOCKS.add(definition);

        return definition;
    }

}
