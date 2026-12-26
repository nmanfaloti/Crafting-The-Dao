package net.ctd.ctdmod.formation.fusion.room;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Builds the floor of a secret room and the invisible walls around it. When it grows, only these walls change: what the
 * players built stays.
 */
final class RoomBuilder {
    private static final BlockState FLOOR = Blocks.STONE.defaultBlockState();
    private static final BlockState WALL = Blocks.BARRIER.defaultBlockState();
    private static final BlockState EMPTY = Blocks.AIR.defaultBlockState();
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private RoomBuilder() {
    }

    /** Whether the walls are where they must be. They may be missing if the game stopped before it saved them. */
    static boolean isBuilt(ServerLevel level, SecretRoom room) {
        BoundingBox shell = shellOf(room, room.size());
        for (int x : new int[] {shell.minX(), shell.maxX()}) {
            for (int z : new int[] {shell.minZ(), shell.maxZ()}) {
                if (!level.getBlockState(new BlockPos(x, shell.minY(), z)).is(WALL.getBlock())) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The room with its floor and its walls. */
    private static BoundingBox shellOf(SecretRoom room, RoomSize size) {
        BoundingBox inside = room.inside(size);
        return new BoundingBox(inside.minX() - 1, inside.minY() - 2, inside.minZ() - 1, inside.maxX() + 1,
                inside.maxY() + 1, inside.maxZ() + 1);
    }

    /**
     * All its chunks must be loaded.
     *
     * @param room as it is
     * @param size what it becomes, at least as large
     */
    static void build(ServerLevel level, SecretRoom room, RoomSize size) {
        BoundingBox shell = shellOf(room, size);
        BoundingBox within = shell.inflatedBy(-1);
        BoundingBox old = room.size().equals(RoomSize.NONE) ? null : shellOf(room, room.size()).inflatedBy(-1);
        for (BlockPos pos : BlockPos.betweenClosed(shell.minX(), shell.minY(), shell.minZ(), shell.maxX(),
                shell.maxY(), shell.maxZ())) {
            BlockState state = level.getBlockState(pos);
            if (old != null && old.isInside(pos) || !state.isAir() && !state.is(WALL.getBlock())) {
                continue;
            }
            BlockState wanted = !within.isInside(pos) ? WALL : pos.getY() == within.minY() ? FLOOR : EMPTY;
            if (state != wanted) {
                level.setBlock(pos, wanted, FLAGS);
            }
        }
    }
}
