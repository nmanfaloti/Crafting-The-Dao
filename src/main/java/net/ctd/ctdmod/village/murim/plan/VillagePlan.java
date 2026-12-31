package net.ctd.ctdmod.village.murim.plan;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Where all goes.
 *
 * @param ways     where one walks, by column: see {@link net.minecraft.core.BlockPos#asLong(int, int, int)} at y = 0
 * @param entrance the end of the main street, away from the dojo
 */
public record VillagePlan(List<Placed> buildings, Map<Long, Way> ways, List<Fixture> fixtures, BlockPos entrance, BlockPos square) {
    /**
     * @param corner  where the first block of its template goes
     * @param front   where its door looks
     * @param ground  height of the ground it stands on
     * @param door    the ground before it
     * @param isWild  on the ground as it is, whatever its height
     */
    public record Placed(ResourceLocation id, VillageBuilding building, BlockPos corner, Direction front, BoundingBox box, int ground, BlockPos door, boolean isHome, boolean isWild) {
    }

    /** @param y of the ground */
    public record Way(int y, Surface surface) {
    }

    public enum Surface {
        PAVED, PATH, VERGE
    }

    public enum Fitting {
        LAMP, POST, LINE_X, LINE_Z
    }

    public record Fixture(BlockPos pos, Fitting fitting) {
    }

    static long column(int x, int z) {
        return BlockPos.asLong(x, 0, z);
    }
}
