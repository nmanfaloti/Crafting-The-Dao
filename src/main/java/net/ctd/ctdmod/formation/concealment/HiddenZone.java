package net.ctd.ctdmod.formation.concealment;

import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.Zone;
import net.ctd.ctdmod.formation.ZoneForm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a concealment hides: the zone of its formation, down to the bottom of the world.
 *
 * @param bottom the lowest hidden blocks
 * @param top    the highest hidden blocks
 */
record HiddenZone(BlockPos core, int radius, int margin, ZoneForm form, int bottom, int top) implements Zone {
    static HiddenZone of(FormationShape shape, int height, LevelHeightAccessor level) {
        return new HiddenZone(shape.core(), shape.radius(), shape.margin(), shape.form(),
                level.getMinBuildHeight(), Math.min(shape.core().getY() + height, level.getMaxBuildHeight() - 1));
    }

    int minX() {
        return core.getX() - blockReach();
    }

    int minZ() {
        return core.getZ() - blockReach();
    }

    int maxX() {
        return core.getX() + blockReach();
    }

    int maxZ() {
        return core.getZ() + blockReach();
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

    /** By whole blocks: who stands on a hidden block is hidden. */
    @Override
    public boolean contains(Vec3 position) {
        return contains(BlockPos.containing(position));
    }

    /** How many blocks a column is out of the zone, 0 inside. */
    int distanceTo(int x, int z) {
        return Math.max(0, Mth.ceil(distanceFromCore(x + 0.5, z + 0.5) - reach()));
    }

    /** How many blocks a column of the zone is from its closest edge. */
    int depthOf(int x, int z) {
        return Mth.floor(reach() - distanceFromCore(x + 0.5, z + 0.5));
    }

    @Override
    public AABB bounds() {
        return new AABB(minX(), bottom, minZ(), maxX() + 1, top + 1, maxZ() + 1);
    }

    /** Whether a chunk has some columns less than this far from the zone. */
    boolean reaches(int chunkX, int chunkZ, int distance) {
        int closestX = Mth.clamp(core.getX(), SectionPos.sectionToBlockCoord(chunkX),
                SectionPos.sectionToBlockCoord(chunkX, SectionPos.SECTION_MAX_INDEX));
        int closestZ = Mth.clamp(core.getZ(), SectionPos.sectionToBlockCoord(chunkZ),
                SectionPos.sectionToBlockCoord(chunkZ, SectionPos.SECTION_MAX_INDEX));
        return distanceTo(closestX, closestZ) <= distance;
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
