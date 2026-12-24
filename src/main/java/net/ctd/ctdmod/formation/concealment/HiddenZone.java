package net.ctd.ctdmod.formation.concealment;

import net.ctd.ctdmod.formation.FormationShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a concealment hides: the square of its formation, down to the bottom of the world.
 *
 * @param bottom the lowest hidden blocks
 * @param top    the highest hidden blocks
 */
record HiddenZone(BlockPos core, int radius, int bottom, int top) {
    static HiddenZone of(FormationShape shape, int height, LevelHeightAccessor level) {
        return new HiddenZone(shape.core(), shape.radius(), level.getMinBuildHeight(),
                Math.min(shape.core().getY() + height, level.getMaxBuildHeight() - 1));
    }

    int minX() {
        return core.getX() - radius;
    }

    int minZ() {
        return core.getZ() - radius;
    }

    int maxX() {
        return core.getX() + radius;
    }

    int maxZ() {
        return core.getZ() + radius;
    }

    int side() {
        return radius * 2 + 1;
    }

    int height() {
        return top - bottom + 1;
    }

    boolean contains(int x, int y, int z) {
        return y >= bottom && y <= top && containsColumn(x, z);
    }

    boolean containsColumn(int x, int z) {
        return distanceTo(x, z) == 0;
    }

    boolean contains(BlockPos pos) {
        return contains(pos.getX(), pos.getY(), pos.getZ());
    }

    boolean contains(Vec3 position) {
        return contains(BlockPos.containing(position));
    }

    /** How many blocks a column is out of the zone, 0 inside. */
    int distanceTo(int x, int z) {
        return Math.max(0, Math.max(Math.abs(x - core.getX()), Math.abs(z - core.getZ())) - radius);
    }

    /** How many blocks a column of the zone is from its closest edge. */
    int depthOf(int x, int z) {
        return radius - Math.max(Math.abs(x - core.getX()), Math.abs(z - core.getZ()));
    }

    AABB box() {
        return new AABB(minX(), bottom, minZ(), maxX() + 1, top + 1, maxZ() + 1);
    }

    /** Whether a chunk has some columns less than this far from the zone. */
    boolean reaches(int chunkX, int chunkZ, int distance) {
        return SectionPos.sectionToBlockCoord(chunkX) <= maxX() + distance
                && SectionPos.sectionToBlockCoord(chunkX, 15) >= minX() - distance
                && SectionPos.sectionToBlockCoord(chunkZ) <= maxZ() + distance
                && SectionPos.sectionToBlockCoord(chunkZ, 15) >= minZ() - distance;
    }

    /** The first and the last chunks that have some columns less than this far from the zone. */
    ChunkPos firstChunk(int distance) {
        return new ChunkPos(SectionPos.blockToSectionCoord(minX() - distance),
                SectionPos.blockToSectionCoord(minZ() - distance));
    }

    ChunkPos lastChunk(int distance) {
        return new ChunkPos(SectionPos.blockToSectionCoord(maxX() + distance),
                SectionPos.blockToSectionCoord(maxZ() + distance));
    }
}
