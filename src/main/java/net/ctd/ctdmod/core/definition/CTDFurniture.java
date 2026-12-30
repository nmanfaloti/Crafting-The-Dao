package net.ctd.ctdmod.core.definition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.village.murim.furniture.BrickStoveBlock;
import net.ctd.ctdmod.village.murim.furniture.FurnitureBlock;
import net.ctd.ctdmod.village.murim.furniture.MurimBedBlock;
import net.ctd.ctdmod.village.murim.furniture.Outline;
import net.ctd.ctdmod.village.murim.furniture.Playing;
import net.ctd.ctdmod.village.murim.furniture.Role;
import net.ctd.ctdmod.village.murim.furniture.Sitting;
import net.ctd.ctdmod.village.murim.furniture.Storing;
import net.ctd.ctdmod.village.murim.furniture.Struck;
import net.ctd.ctdmod.village.murim.furniture.Support;
import net.ctd.ctdmod.village.murim.furniture.TabletopBlock;
import net.ctd.ctdmod.village.murim.furniture.TallFurnitureBlock;
import net.ctd.ctdmod.village.murim.furniture.Weaving;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.world.poi.ExtendPoiTypesEvent;

/** The furniture of the villages of the murim. Models, states, loot and recipes come from tools/village/murim/furniture.py. */
public final class CTDFurniture {
    private static final int STOVE_LIGHT = 13;
    /** Of the pipa: the five notes of its scale, over an octave. Of the drum: its skin and its rim. */
    private static final List<Integer> PIPA_NOTES = List.of(6, 8, 10, 13, 15, 18);
    private static final List<Integer> DRUM_NOTES = List.of(4, 9);

    /** In the order of the creative tab. */
    private static final List<BlockDefinition<?>> ALL = new ArrayList<>();

    public static final Style MURIM = new Style("Murim", "murim", MapColor.PODZOL, DyeColor.BLUE);
    public static final Style RED_LACQUER = new Style("Red Lacquer", "red_lacquer", MapColor.COLOR_RED, DyeColor.RED);

    // THE HOUSE
    public static final BlockDefinition<MurimBedBlock> FLOOR_MATTRESS = add("Floor Mattress", "floor_mattress", p -> new MurimBedBlock(3, false, DyeColor.BLUE, cloth(p, MapColor.COLOR_BLUE)));
    public static final BlockDefinition<FurnitureBlock> LOOM = add("Murim Loom", "loom",
            p -> new FurnitureBlock(Outline.box(0, 0, 0, 16, 13, 15).and(0, 13, 0, 16, 23, 8), new Weaving(), wood(p, MapColor.PODZOL)));

    // THE KITCHEN AND THE INN
    public static final BlockDefinition<BrickStoveBlock> BRICK_STOVE = add("Brick Stove", "brick_stove",
            p -> new BrickStoveBlock(p.mapColor(MapColor.TERRACOTTA_RED).strength(3.5f).requiresCorrectToolForDrops().sound(SoundType.STONE).noOcclusion()
                    .lightLevel(state -> state.getValue(BrickStoveBlock.LIT) ? STOVE_LIGHT : 0)));
    public static final BlockDefinition<TabletopBlock> BOWLS = add("Bowls", "bowls", p -> new TabletopBlock(Outline.box(1, 0, 0.5, 15, 3, 14), china(p, MapColor.SNOW)));
    public static final BlockDefinition<TabletopBlock> STEAMER_BASKETS = add("Steamer Baskets", "steamer_baskets",
            p -> new TabletopBlock(Outline.box(1, 0, 1, 10, 11, 10).and(8, 0, 8, 16, 4, 16), wood(p, MapColor.SAND).strength(0.5f)));
    public static final BlockDefinition<TabletopBlock> TEAPOT = add("Teapot", "teapot", p -> new TabletopBlock(Outline.box(1, 0, 2, 15, 1, 13).and(2, 1, 4, 11, 6.5, 10), china(p, MapColor.EMERALD)));
    public static final BlockDefinition<TabletopBlock> WINE_CUPS = add("Wine Cups", "wine_cups", p -> new TabletopBlock(Outline.box(3, 0, 4, 8, 8, 9).and(6, 0, 3, 13, 1.5, 13), china(p, MapColor.SNOW)));
    public static final BlockDefinition<FurnitureBlock> HANGING_FOOD = add("Hanging Food", "hanging_food",
            p -> new FurnitureBlock(Outline.box(0, 2, 6, 16, 16, 10), Support.CEILING, Role.DECOR, cloth(p, MapColor.COLOR_ORANGE).noCollission()));
    public static final BlockDefinition<FurnitureBlock> RICE_SACKS = add("Rice Sacks", "rice_sacks",
            p -> new FurnitureBlock(Outline.box(0, 0, 1, 9, 7, 8).and(7.5, 0, 6.5, 15.5, 8.5, 14.5), Role.DECOR, cloth(p, MapColor.SAND)));
    public static final BlockDefinition<TabletopBlock> ABACUS = add("Abacus", "abacus", p -> new TabletopBlock(Outline.box(1, 0, 1, 15, 1.5, 13), small(p, MapColor.PODZOL)));
    public static final BlockDefinition<FurnitureBlock> WINE_JAR = add("Wine Jar", "wine_jar",
            p -> new FurnitureBlock(Outline.box(1, 0, 1, 15, 13, 15).and(4, 13, 4, 12, 16, 12), new Storing(SoundEvents.DECORATED_POT_INSERT, SoundEvents.DECORATED_POT_PLACE),
                    p.mapColor(MapColor.TERRACOTTA_BROWN).strength(1.5f).sound(SoundType.DECORATED_POT).noOcclusion()));

    // TRADES AND LEISURE
    public static final BlockDefinition<TabletopBlock> BOOKS = add("Stack of Books", "books", p -> new TabletopBlock(Outline.box(1.5, 0, 2.5, 10.5, 7, 13.5).and(10.5, 0, 3, 15.5, 2, 12), small(p, MapColor.COLOR_BLUE)));
    public static final BlockDefinition<FurnitureBlock> GO_BOARD = add("Go Board", "go_board",
            p -> new FurnitureBlock(Outline.box(2, 0, 2, 14, 6, 14), Role.DECOR, small(p, MapColor.WOOD)));
    public static final BlockDefinition<TallFurnitureBlock> PIPA = add("Pipa", "pipa",
            p -> new TallFurnitureBlock(Outline.box(3, 0, 4, 13, 15, 12).and(5, 15, 2, 11, 26, 7), new Playing(SoundEvents.NOTE_BLOCK_BANJO.value(), PIPA_NOTES), small(p, MapColor.WOOD)));
    public static final BlockDefinition<FurnitureBlock> DANCE_DRUM = add("Dance Drum", "dance_drum",
            p -> new FurnitureBlock(Outline.box(1, 0, 1, 15, 11, 15), new Playing(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), DRUM_NOTES), wood(p, MapColor.COLOR_RED)));
    public static final BlockDefinition<TallFurnitureBlock> PAPER_PARASOL = parasol("Paper Parasol", "paper_parasol", MapColor.SAND);
    public static final BlockDefinition<TallFurnitureBlock> RED_PARASOL = parasol("Red Parasol", "red_parasol", MapColor.COLOR_RED);
    public static final BlockDefinition<TabletopBlock> JEWEL_STAND = add("Jewel Stand", "jewel_stand", p -> new TabletopBlock(Outline.box(1, 0, 3, 15, 2, 14).and(3, 2, 5, 7, 11, 8), small(p, MapColor.COLOR_PURPLE)));
    public static final BlockDefinition<FurnitureBlock> FABRIC_ROLLS = add("Fabric Rolls", "fabric_rolls",
            p -> new FurnitureBlock(Outline.box(0, 0, 1.5, 16, 16, 14.5), Role.DECOR, wood(p, MapColor.COLOR_PINK)));
    public static final BlockDefinition<TabletopBlock> MERCHANT_SCALE = add("Merchant's Scale", "merchant_scale",
            p -> new TabletopBlock(Outline.box(4, 0, 5, 12, 1.5, 11).and(0, 4, 5.5, 16, 15.5, 10.5), small(p, MapColor.PODZOL)));

    // THE DOJO
    public static final BlockDefinition<TallFurnitureBlock> WOODEN_DUMMY = add("Wooden Dummy", "wooden_dummy",
            p -> new TallFurnitureBlock(Outline.box(1, 0, 1, 15, 2, 15).and(5, 2, 5, 11, 28.5, 11), new Struck(SoundEvents.WOOD_HIT, 1.5f, 0.8f, 0, 4, false), wood(p, MapColor.PODZOL)));
    public static final BlockDefinition<FurnitureBlock> BALANCE_POST = add("Balance Post", "balance_post",
            p -> new FurnitureBlock(Outline.box(3.5, 0, 3.5, 12.5, 16, 12.5), Role.DECOR, wood(p, MapColor.PODZOL)));
    public static final BlockDefinition<FurnitureBlock> PUNCHING_BAG = add("Punching Bag", "punching_bag",
            p -> new FurnitureBlock(Outline.box(3.5, -8, 3.5, 12.5, 11, 12.5).and(7, 11, 7, 9, 16, 9), Support.CEILING, new Struck(SoundEvents.PLAYER_ATTACK_STRONG, 1, 0.7f, 1, 18, false),
                    cloth(p, MapColor.COLOR_BROWN)));
    public static final BlockDefinition<FurnitureBlock> TATAMI = add("Tatami", "tatami", p -> new FurnitureBlock(Outline.box(0, 0, 0, 16, 1, 16), Role.DECOR, cloth(p, MapColor.SAND)));
    public static final BlockDefinition<FurnitureBlock> RED_CUSHION = cushion("Red Cushion", "red_cushion", MapColor.COLOR_RED);
    public static final BlockDefinition<FurnitureBlock> BLUE_CUSHION = cushion("Blue Cushion", "blue_cushion", MapColor.COLOR_BLUE);

    private CTDFurniture() {
    }

    /** What goes by two: in plain wood, and in lacquer and gold. */
    public static final class Style {
        public final BlockDefinition<MurimBedBlock> canopyBed;
        public final BlockDefinition<FurnitureBlock> lowTable;
        public final BlockDefinition<FurnitureBlock> stool;
        public final BlockDefinition<FurnitureBlock> bench;
        public final BlockDefinition<TallFurnitureBlock> armchair;
        public final BlockDefinition<TallFurnitureBlock> wardrobe;
        public final BlockDefinition<FurnitureBlock> trunk;
        public final BlockDefinition<FurnitureBlock> dresser;
        public final BlockDefinition<TabletopBlock> mirror;
        public final BlockDefinition<FurnitureBlock> washStand;
        public final BlockDefinition<TallFurnitureBlock> clothesRack;
        public final BlockDefinition<FurnitureBlock> counter;
        public final BlockDefinition<FurnitureBlock> keyRack;
        public final BlockDefinition<FurnitureBlock> scholarDesk;
        public final BlockDefinition<TallFurnitureBlock> displayCase;
        public final BlockDefinition<TallFurnitureBlock> gong;

        private Style(String name, String id, MapColor color, DyeColor sheet) {
            canopyBed = add(name + " Canopy Bed", id + "_canopy_bed", p -> new MurimBedBlock(9, true, sheet, wood(p, color)));
            lowTable = add(name + " Low Table", id + "_low_table", p -> new FurnitureBlock(Outline.box(0, 0, 0, 16, 8, 16), Role.DECOR, wood(p, color)));
            stool = add(name + " Stool", id + "_stool", p -> new FurnitureBlock(Outline.box(3, 0, 3, 13, 10, 13), new Sitting(10), wood(p, color)));
            bench = add(name + " Bench", id + "_bench", p -> new FurnitureBlock(Outline.box(0, 0, 4, 16, 10, 12), new Sitting(10), wood(p, color)));
            armchair = add(name + " Armchair", id + "_armchair",
                    p -> new TallFurnitureBlock(Outline.box(1, 0, 2, 15, 11, 15).and(1, 11, 3, 3.5, 16, 15).and(12.5, 11, 3, 15, 16, 15).and(1, 11, 2, 15, 26, 5), new Sitting(11), wood(p, color)));
            wardrobe = add(name + " Wardrobe", id + "_wardrobe",
                    p -> new TallFurnitureBlock(Outline.box(0, 0, 1.5, 16, 31.5, 15.5), new Storing(SoundEvents.CHEST_OPEN, SoundEvents.CHEST_CLOSE), wood(p, color)));
            trunk = add(name + " Trunk", id + "_trunk",
                    p -> new FurnitureBlock(Outline.box(0, 0, 1.5, 16, 13, 15), new Storing(SoundEvents.CHEST_OPEN, SoundEvents.CHEST_CLOSE), wood(p, color)));
            dresser = add(name + " Dresser", id + "_dresser",
                    p -> new FurnitureBlock(Outline.box(0, 0, 1.5, 16, 16, 15.5), new Storing(SoundEvents.BARREL_OPEN, SoundEvents.BARREL_CLOSE), wood(p, color)));
            mirror = add(name + " Mirror", id + "_mirror", p -> new TabletopBlock(Outline.box(2.5, 0, 4.5, 13.5, 15, 12.5), small(p, color)));
            washStand = add(name + " Wash Stand", id + "_wash_stand", p -> new FurnitureBlock(Outline.box(1.5, 0, 2.5, 14.5, 13, 15.5).and(0.5, 13, 2.75, 15.5, 23.5, 4.75), Role.DECOR, wood(p, color)));
            clothesRack = add(name + " Clothes Rack", id + "_clothes_rack", p -> new TallFurnitureBlock(Outline.box(0, 0, 6, 16, 25.5, 10), Role.DECOR, wood(p, color)));
            counter = add(name + " Counter", id + "_counter",
                    p -> new FurnitureBlock(Outline.box(0, 0, 2, 16, 13, 14).and(0, 13, 1, 16, 16, 15), new Storing(SoundEvents.BARREL_OPEN, SoundEvents.BARREL_CLOSE), wood(p, color)));
            keyRack = add(name + " Key Rack", id + "_key_rack", p -> new FurnitureBlock(Outline.box(0, 0, 0, 16, 16, 2.5), Support.WALL, Role.DECOR, small(p, color)));
            scholarDesk = add(name + " Scholar's Desk", id + "_scholar_desk", p -> new FurnitureBlock(Outline.box(0, 0, 1, 16, 14, 15), Role.DECOR, wood(p, color)));
            displayCase = add(name + " Display Case", id + "_display_case", p -> new TallFurnitureBlock(Outline.box(0, 0, 2.5, 16, 25.5, 12.5), Role.DECOR, wood(p, color)));
            gong = add(name + " Gong", id + "_gong", p -> new TallFurnitureBlock(Outline.box(-1.5, 0, 3, 1.5, 2, 13).and(14.5, 0, 3, 17.5, 2, 13).and(-1, 2, 7, 17, 26, 9),
                    new Struck(SoundEvents.BELL_BLOCK, 3, 0.5f, 1.5, 9, true), wood(p, color)));
        }
    }

    private static BlockDefinition<TallFurnitureBlock> parasol(String name, String id, MapColor color) {
        return add(name, id, p -> new TallFurnitureBlock(Outline.box(5, 0, 5, 11, 1.5, 11).and(7, 1.5, 7, 9, 21, 9).and(0, 21, 0, 16, 28, 16), Role.DECOR, small(p, color)));
    }

    private static BlockDefinition<FurnitureBlock> cushion(String name, String id, MapColor color) {
        return add(name, id, p -> new FurnitureBlock(Outline.box(2, 0, 2, 14, 3, 14), new Sitting(3), cloth(p, color)));
    }

    private static Properties wood(Properties properties, MapColor color) {
        return properties.mapColor(color).strength(2, 3).sound(SoundType.CHERRY_WOOD).noOcclusion().ignitedByLava();
    }

    private static Properties small(Properties properties, MapColor color) {
        return wood(properties, color).strength(0.5f);
    }

    private static Properties cloth(Properties properties, MapColor color) {
        return properties.mapColor(color).strength(0.4f).sound(SoundType.WOOL).noOcclusion().ignitedByLava();
    }

    private static Properties china(Properties properties, MapColor color) {
        return properties.mapColor(color).strength(0.3f).sound(SoundType.DECORATED_POT).noOcclusion();
    }

    private static <T extends Block> BlockDefinition<T> add(String name, String id, Function<Properties, T> block) {
        BlockDefinition<T> definition = CTDBlocks.block(name, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, id), block, CTDCreativeTabIds.MURIM);
        ALL.add(definition);
        return definition;
    }

    /** In the order of the creative tab. */
    public static List<BlockDefinition<?>> all() {
        return Collections.unmodifiableList(ALL);
    }

    /** Those of this role. To call once the blocks are registered. */
    static Block[] of(Class<? extends Role> role) {
        return ALL.stream().map(BlockDefinition::block).filter(block -> block instanceof FurnitureBlock furniture && role.isInstance(furniture.role())).toArray(Block[]::new);
    }

    /** To call before the blocks and the items are registered: loads the class. */
    public static void register(IEventBus eventBus) {
        eventBus.addListener(CTDFurniture::openBedsToVillagers);
    }

    /** As for the beds of the game, it is the head that they look for. */
    private static void openBedsToVillagers(ExtendPoiTypesEvent event) {
        ALL.stream().map(BlockDefinition::block).filter(MurimBedBlock.class::isInstance).forEach(bed -> event.addStatesToPoi(PoiTypes.HOME,
                bed.getStateDefinition().getPossibleStates().stream().filter(state -> state.getValue(BedBlock.PART) == BedPart.HEAD).collect(Collectors.toSet())));
    }
}
