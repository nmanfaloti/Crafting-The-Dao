package net.ctd.ctdmod.village.murim;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.core.definition.CTDVillages;
import net.ctd.ctdmod.village.murim.block.LanternStringBlock;
import net.ctd.ctdmod.village.murim.plan.VillagePlan;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Fitting;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Fixture;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Surface;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Way;
import net.ctd.ctdmod.village.murim.plan.VillageStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;

/** A square of ground where the streets pass, with its lights. */
public class StreetPiece extends StructurePiece implements PieceBeardifierModifier {
    /** Its side is of 1 << 3 blocks: the land follows the street that closely. */
    private static final int SIDE = 3;
    private static final int HEADROOM = 7;
    private static final String STYLE = "Style";
    private static final String CELLS = "Cells";
    private static final String FIXTURES = "Fixtures";
    private static final int NO_STEP = -1;
    /** The longest one. */
    private static final int LADDER = 24;
    /** The land would hide the walls, and must not come up to a deck. */
    private static final Set<Surface> BARE = EnumSet.of(Surface.TERRACE, Surface.WALL, Surface.RAIL, Surface.DECK, Surface.PILE, Surface.QUAY, Surface.CANAL, Surface.BANK);

    /** @param step the way up, none if it is flat */
    private record Cell(BlockPos ground, Surface surface, int step) {
    }

    private final ResourceLocation styleId;
    private final VillageStyle style;
    private final List<Cell> cells;
    private final List<Fixture> fixtures;

    private StreetPiece(ResourceLocation styleId, VillageStyle style, List<Cell> cells, List<Fixture> fixtures) {
        super(CTDVillages.STREET.get(), 0, BoundingBox.encapsulatingPositions(cells.stream().map(Cell::ground).toList()).orElseThrow());
        this.styleId = styleId;
        this.style = style;
        this.cells = cells;
        this.fixtures = fixtures;
    }

    public StreetPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(CTDVillages.STREET.get(), tag);
        styleId = ResourceLocation.parse(tag.getString(STYLE));
        style = context.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).getOptional(styleId).orElseThrow();
        cells = new ArrayList<>();
        int[] kept = tag.getIntArray(CELLS);
        for (int i = 0; i < kept.length; i += 5) {
            cells.add(new Cell(new BlockPos(kept[i], kept[i + 1], kept[i + 2]), Surface.values()[kept[i + 3]], kept[i + 4]));
        }
        fixtures = new ArrayList<>();
        kept = tag.getIntArray(FIXTURES);
        for (int i = 0; i < kept.length; i += 5) {
            fixtures.add(new Fixture(new BlockPos(kept[i], kept[i + 1], kept[i + 2]), Fitting.values()[kept[i + 3]], kept[i + 4]));
        }
    }

    /** All the streets of a village. */
    static List<StreetPiece> of(ResourceLocation styleId, VillageStyle style, VillagePlan plan) {
        Map<Long, List<Cell>> squares = new LinkedHashMap<>();
        Map<Long, List<Fixture>> lights = new LinkedHashMap<>();
        plan.ways().forEach((column, way) -> {
            BlockPos ground = BlockPos.of(column).atY(way.y());
            squares.computeIfAbsent(square(ground), key -> new ArrayList<>()).add(new Cell(ground, way.surface(), step(plan, ground, way)));
        });
        plan.fixtures().forEach(fixture -> lights.computeIfAbsent(square(fixture.pos()), key -> new ArrayList<>()).add(fixture));
        return squares.entrySet().stream().map(square -> new StreetPiece(styleId, style, square.getValue(), lights.getOrDefault(square.getKey(), List.of()))).toList();
    }

    private static long square(BlockPos at) {
        return ChunkPos.asLong(at.getX() >> SIDE, at.getZ() >> SIDE);
    }

    private static int step(VillagePlan plan, BlockPos ground, Way way) {
        if (!isWalked(way.surface())) {
            return NO_STEP;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Way next = plan.ways().get(BlockPos.asLong(ground.getX() + side.getStepX(), 0, ground.getZ() + side.getStepZ()));
            if (next != null && isWalked(next.surface()) && (next.surface() == Surface.WALL) == (way.surface() == Surface.WALL) && next.y() == way.y() + 1) {
                return side.get2DDataValue();
            }
        }
        return NO_STEP;
    }

    private static boolean isWalked(Surface surface) {
        return surface != Surface.VERGE && surface != Surface.STAKE && surface != Surface.RAIL && surface != Surface.CANAL;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString(STYLE, styleId.toString());
        tag.putIntArray(CELLS, cells.stream().flatMapToInt(cell -> IntStream.of(cell.ground.getX(), cell.ground.getY(), cell.ground.getZ(), cell.surface.ordinal(), cell.step)).toArray());
        tag.putIntArray(FIXTURES, fixtures.stream().flatMapToInt(fixture -> IntStream.of(fixture.pos().getX(), fixture.pos().getY(), fixture.pos().getZ(), fixture.fitting().ordinal(), fixture.variant())).toArray());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        VillageStyle.Materials materials = style.materials();
        for (Cell cell : cells) {
            if (!box.isInside(cell.ground)) {
                continue;
            }
            Groundwork.clear(level, cell.ground, HEADROOM);
            boolean isStep = cell.step != NO_STEP;
            if (cell.surface == Surface.DECK) {
                level.setBlock(cell.ground, materials.paving().getState(random, cell.ground), Block.UPDATE_CLIENTS);
            } else if (cell.surface == Surface.CANAL) {
                dig(level, cell.ground);
            } else {
                lay(level, random, cell);
            }
            if (isStep) {
                level.setBlock(cell.ground.above(), materials.step().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue(cell.step)), Block.UPDATE_CLIENTS);
            }
        }
        for (Fixture fixture : fixtures) {
            if (box.isInside(fixture.pos())) {
                if (fixture.fitting() == Fitting.STAKE) {
                    drive(level, fixture);
                } else if (fixture.fitting() == Fitting.LADDER) {
                    hang(level, fixture);
                } else if (fixture.fitting() == Fitting.STEP) {
                    level.setBlock(fixture.pos(), wet(level, fixture.pos(), materials.step().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue(fixture.variant()))), Block.UPDATE_CLIENTS);
                } else {
                    level.setBlock(fixture.pos(), state(fixture), Block.UPDATE_CLIENTS);
                    Groundwork.settle(level, fixture.pos());
                }
            }
        }
    }

    /** Full of water, over a bottom of stone if there is none. */
    private void dig(WorldGenLevel level, BlockPos ground) {
        level.setBlock(ground, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int i = 1; i <= VillagePlan.DEPTH; i++) {
            level.setBlock(ground.below(i), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockPos bottom = ground.below(VillagePlan.DEPTH + 1);
        if (!level.getBlockState(bottom).isSolid() && !level.getFluidState(bottom).is(FluidTags.WATER)) {
            level.setBlock(bottom, style.materials().foundation(), Block.UPDATE_CLIENTS);
        }
    }

    private static BlockState wet(WorldGenLevel level, BlockPos at, BlockState state) {
        return state.setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(at).is(FluidTags.WATER));
    }

    private void lay(WorldGenLevel level, RandomSource random, Cell cell) {
        VillageStyle.Materials materials = style.materials();
        if (cell.surface == Surface.BANK) {
            for (int i = 1; i <= VillagePlan.DEPTH + 1; i++) {
                level.setBlock(cell.ground.below(i), materials.wall().getState(random, cell.ground.below(i)), Block.UPDATE_CLIENTS);
            }
        }
        Groundwork.lay(level, cell.ground, switch (cell.surface) {
            case PAVED, PILE, BANK -> materials.paving().getState(random, cell.ground);
            // A path would turn to dirt under a step
            case PATH -> (cell.step != NO_STEP ? materials.paving() : materials.path()).getState(random, cell.ground);
            case VERGE, STAKE -> materials.verge();
            case STAIRS, TERRACE -> materials.foundation();
            case WALL, RAIL, QUAY -> materials.wall().getState(random, cell.ground);
            case DECK, CANAL -> throw new IllegalStateException("There is no ground");
        }, below -> switch (cell.surface) {
            case PAVED, PATH, VERGE, STAKE, PILE -> materials.soil();
            case STAIRS, TERRACE, QUAY, BANK -> materials.foundation();
            case WALL, RAIL -> materials.wall().getState(random, below);
            case DECK, CANAL -> throw new IllegalStateException("There is no ground");
        });
    }

    private void drive(WorldGenLevel level, Fixture stake) {
        VillageStyle.Palisade palisade = style.palisade().orElseThrow();
        for (int i = 0; i < stake.variant(); i++) {
            level.setBlock(stake.pos().above(i), palisade.stake(), Block.UPDATE_CLIENTS);
        }
        BlockPos tip = stake.pos().above(stake.variant());
        level.setBlock(tip, palisade.tip(), Block.UPDATE_CLIENTS);
        Groundwork.settle(level, tip);
    }

    /** From the edge of a deck to the ground, through the water. */
    private static void hang(WorldGenLevel level, Fixture ladder) {
        BlockState rungs = Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue(ladder.variant()));
        BlockPos.MutableBlockPos at = ladder.pos().mutable();
        for (int i = 0; i < LADDER && !level.getBlockState(at).isSolid(); i++) {
            level.setBlock(at, wet(level, at, rungs), Block.UPDATE_CLIENTS);
            at.move(Direction.DOWN);
        }
    }

    private BlockState state(Fixture fixture) {
        VillageStyle.Materials materials = style.materials();
        return switch (fixture.fitting()) {
            case LAMP -> materials.lamp();
            case POST -> materials.post();
            case PARAPET -> materials.parapet();
            case MERLON -> materials.merlon();
            case CAP -> materials.cap();
            case PILLAR -> shade().post();
            case BEAM_X -> shade().beam().trySetValue(BlockStateProperties.AXIS, Direction.Axis.X);
            case BEAM_Z -> shade().beam().trySetValue(BlockStateProperties.AXIS, Direction.Axis.Z);
            case HANGING -> shade().light();
            case CLOTH -> shade().cloths().get(fixture.variant() % shade().cloths().size());
            case STAKE -> style.palisade().orElseThrow().stake();
            case LADDER -> Blocks.LADDER.defaultBlockState();
            case STEP -> materials.step();
            case PLANT -> style.waterside().orElseThrow().plant();
            case SEAT -> style.waterside().orElseThrow().seat().trySetValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue(fixture.variant()));
            case LINE_X -> line(materials, Direction.Axis.X, fixture.pos());
            case LINE_Z -> line(materials, Direction.Axis.Z, fixture.pos());
        };
    }

    private VillageStyle.Shade shade() {
        return style.shade().orElseThrow();
    }

    private static BlockState line(VillageStyle.Materials materials, Direction.Axis axis, BlockPos at) {
        BlockState line = materials.line().setValue(BlockStateProperties.HORIZONTAL_AXIS, axis);
        // A light on every other one
        return line.trySetValue(LanternStringBlock.LANTERN, (at.getX() + at.getZ()) % 2 == 0);
    }

    @Override
    public BoundingBox getBeardifierBox() {
        return boundingBox;
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return cells.stream().anyMatch(cell -> BARE.contains(cell.surface)) ? TerrainAdjustment.NONE : TerrainAdjustment.BEARD_THIN;
    }

    @Override
    public int getGroundLevelDelta() {
        return boundingBox.getYSpan() / 2 + 1;
    }
}
