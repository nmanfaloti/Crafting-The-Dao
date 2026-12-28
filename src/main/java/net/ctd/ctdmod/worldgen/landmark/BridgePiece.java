package net.ctd.ctdmod.worldgen.landmark;

import net.ctd.ctdmod.core.definition.CTDLandmarks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A bridge that hangs between two gates and sags in the middle, half a block at a time. On chains it is old: planks are missing. */
public class BridgePiece extends StructurePiece {
    private static final int GATE = 6;
    /** How far a gate stands back from the void. */
    private static final int LANDING = 3;
    private static final int SAG_OF = 11;
    private static final int HANGER = 4;

    private final BlockPos from;
    private final BlockPos to;
    private final boolean chains;

    BridgePiece(BlockPos from, BlockPos to, boolean chains) {
        super(CTDLandmarks.BRIDGE.get(), 0, box(from, to));
        this.from = from;
        this.to = to;
        this.chains = chains;
    }

    public BridgePiece(CompoundTag tag) {
        super(CTDLandmarks.BRIDGE.get(), tag);
        from = NbtUtils.readBlockPos(tag, "From").orElse(BlockPos.ZERO);
        to = NbtUtils.readBlockPos(tag, "To").orElse(BlockPos.ZERO);
        chains = tag.getBoolean("Chains");
    }

    private static BoundingBox box(BlockPos from, BlockPos to) {
        BoundingBox box = BoundingBox.fromCorners(from, to);
        return new BoundingBox(box.minX() - LANDING - 1, box.minY() - 8, box.minZ() - LANDING - 1, box.maxX() + LANDING + 1, box.maxY() + GATE + 3, box.maxZ() + LANDING + 1);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.put("From", NbtUtils.writeBlockPos(from));
        tag.put("To", NbtUtils.writeBlockPos(to));
        tag.putBoolean("Chains", chains);
    }

    private Direction way() {
        return to.getX() > from.getX() ? Direction.EAST : Direction.SOUTH;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        Direction way = way();
        Direction side = way.getClockWise();
        int length = from.distManhattan(to.atY(from.getY()));
        for (int step = 1; step < length; step++) {
            BlockPos at = from.relative(way, step);
            int half = half(step, length);
            int before = half(step - 1, length);
            int after = half(step + 1, length);
            BlockPos deck = at.atY(Math.floorDiv(half, 2));
            boolean upper = Math.floorMod(half, 2) == 1;
            for (int across = -1; across <= 1; across++) {
                // Fallen, but never two in a row
                if (!chains || across != 0 && step % 2 == 0 || hash(at, across) % 7 != 0) {
                    put(level, box, deck.relative(side, across), (chains ? Blocks.SPRUCE_SLAB : Blocks.BAMBOO_MOSAIC_SLAB).defaultBlockState().setValue(SlabBlock.TYPE, upper ? SlabType.TOP : SlabType.BOTTOM));
                }
            }
            for (int across = -2; across <= 2; across += 4) {
                BlockPos rail = deck.relative(side, across);
                if (chains) {
                    // The rope steps with the deck: upright where it goes up
                    BlockState rope = Blocks.CHAIN.defaultBlockState();
                    boolean steps = Math.floorDiv(before, 2) < deck.getY() || Math.floorDiv(after, 2) < deck.getY();
                    put(level, box, rail.above(), rope.setValue(ChainBlock.AXIS, way.getAxis()));
                    put(level, box, rail, step % HANGER == 0 ? fence(Blocks.SPRUCE_FENCE, side) : rope.setValue(ChainBlock.AXIS, steps ? Direction.Axis.Y : way.getAxis()));
                } else {
                    put(level, box, rail, Blocks.STRIPPED_BAMBOO_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, way.getAxis()));
                    put(level, box, rail.above(), fence(Blocks.BAMBOO_FENCE, way));
                    if (step % (3 * HANGER) == 0) {
                        put(level, box, rail.above(2), Blocks.LANTERN.defaultBlockState());
                    }
                }
            }
        }
        gate(level, box, from, way.getOpposite(), side);
        gate(level, box, to, way, side);
    }

    /** How high one walks, in halves of a block. */
    private int half(int step, int length) {
        double along = (double) step / length;
        double sag = (double) length / SAG_OF * 4 * along * (1 - along);
        return Mth.floor(2 * (Mth.lerp(along, from.getY(), to.getY()) - sag) + 0.5);
    }

    private void gate(WorldGenLevel level, BoundingBox box, BlockPos foot, Direction back, Direction side) {
        BlockState post = (chains ? Blocks.STONE_BRICKS : Blocks.BAMBOO_BLOCK).defaultBlockState();
        BlockState beam = (chains ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.STRIPPED_BAMBOO_BLOCK).defaultBlockState().setValue(RotatedPillarBlock.AXIS, side.getAxis());
        BlockState roof = (chains ? Blocks.DEEPSLATE_TILE_SLAB : Blocks.BAMBOO_SLAB).defaultBlockState();
        BlockState floor = (chains ? Blocks.STONE_BRICKS : Blocks.BAMBOO_MOSAIC).defaultBlockState();
        for (int in = 0; in <= LANDING; in++) {
            for (int across = -2; across <= 2; across++) {
                BlockPos at = foot.relative(back, in).relative(side, across);
                put(level, box, at, floor);
                if (box.isInside(at)) {
                    LandmarkPiece.root(level, at, (chains ? Blocks.COBBLESTONE : Blocks.BAMBOO_BLOCK).defaultBlockState());
                }
                for (int up = 1; up <= GATE; up++) {
                    put(level, box, at.above(up), Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (int across = -2; across <= 2; across += 4) {
            BlockPos at = foot.relative(side, across);
            for (int up = 1; up < GATE - 1; up++) {
                put(level, box, at.above(up), chains && up > 2 ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState() : post);
            }
            put(level, box, at.above(GATE - 2).relative(side, -across / 2), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        for (int across = -3; across <= 3; across++) {
            BlockPos at = foot.above(GATE - 1).relative(side, across);
            put(level, box, at, beam);
            // Tips turned up
            put(level, box, at.above(), Math.abs(across) == 3 ? roof.setValue(SlabBlock.TYPE, SlabType.TOP) : roof);
            put(level, box, at.above().relative(back), roof);
            put(level, box, at.above().relative(back, -1), roof);
        }
    }

    private static int hash(BlockPos at, int across) {
        return (int) Math.floorMod(Mth.getSeed(at.getX() + across * 31, 7, at.getZ() - across * 17) >> 16, 1000L);
    }

    private static BlockState fence(Block fence, Direction along) {
        return fence.defaultBlockState().setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(along), true).setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(along.getOpposite()), true)
                .setValue(CrossCollisionBlock.WATERLOGGED, false);
    }

    private static void put(WorldGenLevel level, BoundingBox box, BlockPos at, BlockState state) {
        if (box.isInside(at)) {
            level.setBlock(at, state, Block.UPDATE_CLIENTS);
        }
    }
}
