package net.ctd.ctdmod.core.definition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.village.murim.block.AwningBlock;
import net.ctd.ctdmod.village.murim.block.BracketBlock;
import net.ctd.ctdmod.village.murim.block.CanvasBlock;
import net.ctd.ctdmod.village.murim.block.EaveBlock;
import net.ctd.ctdmod.village.murim.block.FramedPlasterBlock;
import net.ctd.ctdmod.village.murim.block.LanternStringBlock;
import net.ctd.ctdmod.village.murim.block.LatticeBlock;
import net.ctd.ctdmod.village.murim.block.PaperLanternBlock;
import net.ctd.ctdmod.village.murim.block.PillarBlock;
import net.ctd.ctdmod.village.murim.block.RakedBlock;
import net.ctd.ctdmod.village.murim.block.RidgeBlock;
import net.ctd.ctdmod.village.murim.block.RidgeEndBlock;
import net.ctd.ctdmod.village.murim.block.RoofSlabBlock;
import net.ctd.ctdmod.village.murim.block.RoofSlopeBlock;
import net.ctd.ctdmod.village.murim.block.RoofTilesBlock;
import net.ctd.ctdmod.village.murim.block.SectBannerBlock;
import net.ctd.ctdmod.village.murim.block.SignboardBlock;
import net.ctd.ctdmod.village.murim.block.SlidingDoorBlock;
import net.ctd.ctdmod.village.murim.block.StoneLanternBlock;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** What the villages of the murim are built with. Models, states, loot and recipes come from tools/village/murim/blocks.py. */
public final class CTDMurim {
    private static final int LANTERN_LIGHT = 15;
    private static final int STRING_LIGHT = 12;
    private static final int STONE_LANTERN_LIGHT = 14;

    /** In the order of the creative tab. */
    private static final List<BlockDefinition<?>> ALL = new ArrayList<>();

    public static final Roof GRAY_ROOF = new Roof("Gray", "gray", MapColor.COLOR_GRAY);
    public static final Roof BROWN_ROOF = new Roof("Brown", "brown", MapColor.COLOR_BROWN);
    public static final Roof SNOWY_ROOF = new Roof("Snowy", "snowy", MapColor.SNOW);
    public static final Roof BLACK_ROOF = new Roof("Black", "black", MapColor.COLOR_BLACK);
    public static final Wood MURIM_WOOD = new Wood("Murim", "murim", MapColor.PODZOL);
    public static final Wood RED_LACQUER = new Wood("Red Lacquer", "red_lacquer", MapColor.COLOR_RED);
    public static final BlockDefinition<RotatedPillarBlock> PAINTED_BEAM = add("Painted Beam", "painted_beam", p -> new RotatedPillarBlock(wood(p, MapColor.COLOR_CYAN)));

    public static final BlockDefinition<Block> WHITE_PLASTER = add("White Plaster", "white_plaster", p -> new Block(plaster(p, MapColor.TERRACOTTA_WHITE)));
    public static final BlockDefinition<Block> OCHRE_PLASTER = add("Ochre Plaster", "ochre_plaster", p -> new Block(plaster(p, MapColor.SAND)));
    public static final BlockDefinition<FramedPlasterBlock> FRAMED_WHITE_PLASTER = add("Timbered White Plaster", "framed_white_plaster", p -> new FramedPlasterBlock(plaster(p, MapColor.TERRACOTTA_WHITE)));
    public static final BlockDefinition<FramedPlasterBlock> FRAMED_OCHRE_PLASTER = add("Timbered Ochre Plaster", "framed_ochre_plaster", p -> new FramedPlasterBlock(plaster(p, MapColor.SAND)));
    public static final BlockDefinition<Block> RAMMED_EARTH = add("Rammed Earth", "rammed_earth", p -> new Block(p.mapColor(MapColor.DIRT).strength(1.2f, 3).sound(SoundType.PACKED_MUD)));

    public static final BlockDefinition<LatticeBlock> SQUARE_LATTICE = lattice("Square Lattice", "square_lattice");
    public static final BlockDefinition<LatticeBlock> DIAMOND_LATTICE = lattice("Diamond Lattice", "diamond_lattice");
    public static final BlockDefinition<LatticeBlock> COURT_LATTICE = lattice("Court Lattice", "court_lattice");
    public static final BlockDefinition<SlidingDoorBlock> LATTICE_DOOR = add("Lattice Door", "lattice_door",
            p -> new SlidingDoorBlock(BlockSetType.BAMBOO, wood(p, MapColor.WOOD).noOcclusion().pushReaction(PushReaction.DESTROY)));

    public static final BlockDefinition<Block> PAVING = add("Murim Paving", "murim_paving",
            p -> new Block(p.mapColor(MapColor.STONE).strength(1.5f, 6).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final BlockDefinition<RakedBlock> ZEN_SAND = add("Zen Sand", "zen_sand", p -> new RakedBlock(p.mapColor(MapColor.SAND).strength(0.6f).sound(SoundType.SAND)));
    public static final BlockDefinition<RakedBlock> ZEN_GRAVEL = add("Zen Gravel", "zen_gravel", p -> new RakedBlock(p.mapColor(MapColor.STONE).strength(0.6f).sound(SoundType.GRAVEL)));
    public static final BlockDefinition<StoneLanternBlock> STONE_LANTERN = add("Stone Lantern", "stone_lantern",
            p -> new StoneLanternBlock(p.mapColor(MapColor.STONE).strength(1.5f, 6).requiresCorrectToolForDrops().sound(SoundType.STONE).noOcclusion()
                    .lightLevel(state -> state.getValue(StoneLanternBlock.LIT) ? STONE_LANTERN_LIGHT : 0)));
    public static final List<BlockDefinition<AwningBlock>> AWNINGS = cloths("Awning", "awning", AwningBlock::new);
    public static final List<BlockDefinition<CanvasBlock>> CANVASES = cloths("Canvas", "canvas", CanvasBlock::new);
    public static final BlockDefinition<PaperLanternBlock> RED_PAPER_LANTERN = add("Red Paper Lantern", "red_paper_lantern",
            p -> new PaperLanternBlock(p.mapColor(MapColor.COLOR_RED).strength(0.3f).sound(SoundType.BAMBOO_WOOD).noOcclusion().lightLevel(state -> LANTERN_LIGHT)
                    .pushReaction(PushReaction.DESTROY)));
    public static final BlockDefinition<LanternStringBlock> LANTERN_STRING = add("Lantern String", "lantern_string",
            p -> new LanternStringBlock(p.mapColor(MapColor.COLOR_RED).strength(0.2f).sound(SoundType.WOOL).noOcclusion().noCollission()
                    .lightLevel(state -> state.getValue(LanternStringBlock.LANTERN) ? STRING_LIGHT : 0).pushReaction(PushReaction.DESTROY)));

    public static final List<BlockDefinition<SignboardBlock>> SIGNS = Stream.of("Inn", "Tea", "Apothecary", "Forge", "Escort", "Treasure", "Dojo").map(shop -> {
        String name = shop.toLowerCase(java.util.Locale.ROOT) + "_sign";
        return add(shop + " Sign", name, p -> new SignboardBlock(name, wood(p, MapColor.WOOD).strength(1).noOcclusion().noCollission().pushReaction(PushReaction.DESTROY)));
    }).toList();
    /** One for each sect that holds villages: all but the Heavenly Demon. */
    public static final List<BlockDefinition<SectBannerBlock>> BANNERS = Stream.of("mont_hua", "wudang", "shaolin", "peng", "yang", "tang", "taoistes", "namgung", "dongying")
            .map(sect -> add("Banner of " + sect, sect + "_banner",
                    p -> new SectBannerBlock(sect, p.mapColor(MapColor.WOOL).strength(1).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.DESTROY))))
            .toList();

    private CTDMurim() {
    }

    /** The tiles of one colour. */
    public static final class Roof {
        public final BlockDefinition<RoofTilesBlock> tiles;
        public final BlockDefinition<StairBlock> stairs;
        public final BlockDefinition<RoofSlabBlock> slab;
        public final BlockDefinition<RoofSlopeBlock> slope;
        public final BlockDefinition<RoofSlopeBlock> gentleSlope;
        public final BlockDefinition<EaveBlock> eave;
        /** Its corners end in a great horn: for the dojo. */
        public final BlockDefinition<EaveBlock> greatEave;
        public final BlockDefinition<RidgeBlock> ridge;
        public final BlockDefinition<RidgeEndBlock> ridgeEnd;

        private Roof(String name, String id, MapColor color) {
            tiles = add(name + " Roof Tiles", id + "_roof_tiles", p -> new RoofTilesBlock(tiles(p, color)));
            stairs = add(name + " Roof Stairs", id + "_roof_stairs", p -> new StairBlock(tiles.block().defaultBlockState(), tiles(p, color)));
            slab = add(name + " Roof Slab", id + "_roof_slab", p -> new RoofSlabBlock(tiles(p, color)));
            slope = add(name + " Roof Slope", id + "_roof_slope", p -> new RoofSlopeBlock(false, tiles.block().defaultBlockState(), tiles(p, color)));
            gentleSlope = add(name + " Gentle Roof Slope", id + "_gentle_roof_slope", p -> new RoofSlopeBlock(true, tiles.block().defaultBlockState(), tiles(p, color)));
            eave = add(name + " Roof Eave", id + "_roof_eave", p -> new EaveBlock(tiles.block().defaultBlockState(), tiles(p, color)));
            greatEave = add(name + " Great Roof Eave", id + "_great_roof_eave", p -> new EaveBlock(tiles.block().defaultBlockState(), tiles(p, color)));
            ridge = add(name + " Roof Ridge", id + "_roof_ridge", p -> new RidgeBlock(tiles(p, color).noOcclusion()));
            ridgeEnd = add(name + " Roof Ridge End", id + "_roof_ridge_end", p -> new RidgeEndBlock(tiles(p, color).noOcclusion()));
        }
    }

    /** The timber of one kind. */
    public static final class Wood {
        public final BlockDefinition<Block> planks;
        public final BlockDefinition<StairBlock> stairs;
        public final BlockDefinition<PillarBlock> pillar;
        public final BlockDefinition<RotatedPillarBlock> beam;
        public final BlockDefinition<BracketBlock> bracket;
        public final BlockDefinition<FenceBlock> balustrade;
        public final BlockDefinition<FenceBlock> fence;
        public final BlockDefinition<FenceGateBlock> gate;

        private Wood(String name, String id, MapColor color) {
            planks = add(name + " Planks", id + "_planks", p -> new Block(wood(p, color)));
            stairs = add(name + " Stairs", id + "_stairs", p -> new StairBlock(planks.block().defaultBlockState(), wood(p, color).noOcclusion()));
            pillar = add(name + " Pillar", id + "_pillar", p -> new PillarBlock(wood(p, color).noOcclusion()));
            beam = add(name + " Beam", id + "_beam", p -> new RotatedPillarBlock(wood(p, color)));
            bracket = add(name + " Bracket", id + "_bracket", p -> new BracketBlock(wood(p, color).noOcclusion()));
            balustrade = add(name + " Balustrade", id + "_balustrade", p -> new FenceBlock(wood(p, color).noOcclusion()));
            fence = add(name + " Fence", id + "_fence", p -> new FenceBlock(wood(p, color).noOcclusion()));
            gate = add(name + " Fence Gate", id + "_fence_gate", p -> new FenceGateBlock(WoodType.CHERRY, wood(p, color).noOcclusion()));
        }
    }

    private static Properties tiles(Properties properties, MapColor color) {
        return properties.mapColor(color).strength(1.8f, 6).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE_TILES);
    }

    private static Properties wood(Properties properties, MapColor color) {
        return properties.mapColor(color).strength(2, 3).sound(SoundType.CHERRY_WOOD).ignitedByLava();
    }

    private static Properties plaster(Properties properties, MapColor color) {
        return properties.mapColor(color).strength(1.2f, 4).sound(SoundType.CALCITE);
    }

    private static BlockDefinition<LatticeBlock> lattice(String name, String id) {
        return add(name, id, p -> new LatticeBlock(p.mapColor(MapColor.WOOD).strength(0.6f).sound(SoundType.BAMBOO_WOOD).noOcclusion().ignitedByLava()));
    }

    private static <T extends Block> List<BlockDefinition<T>> cloths(String name, String id, Function<Properties, T> block) {
        return Stream.of(new Cloth("Red", "red", DyeColor.RED), new Cloth("Blue", "blue", DyeColor.BLUE), new Cloth("Green", "green", DyeColor.GREEN), new Cloth("Ochre", "ochre", DyeColor.ORANGE))
                .map(cloth -> add(cloth.name + " " + name, cloth.id + "_" + id,
                        p -> block.apply(p.mapColor(cloth.color).strength(0.4f).sound(SoundType.WOOL).noOcclusion().ignitedByLava())))
                .toList();
    }

    private record Cloth(String name, String id, DyeColor color) {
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

    /** Those that swing in the wind, see {@link net.ctd.ctdmod.village.murim.block.Swaying}. */
    static BlockDefinition<?>[] swaying() {
        return Stream.concat(Stream.of(RED_PAPER_LANTERN, LANTERN_STRING), SIGNS.stream()).toArray(BlockDefinition[]::new);
    }

    /** To call before the blocks and the items are registered: loads the class. */
    public static void register() {
        // its fields are what is registered
    }
}
