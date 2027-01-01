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
     */
    public record Placed(ResourceLocation id, VillageBuilding building, BlockPos corner, Direction front, BoundingBox box, int ground, BlockPos door, boolean isHome, Footing footing) {
        public boolean isWild() {
            return footing == Footing.WILD;
        }
    }

    /** Between two posts under a floor. */
    public static final int BAY = 4;
    /** Of water in a canal. */
    public static final int DEPTH = 3;

    /** How something stands on the ground. */
    public enum Footing {
        /** On ground made flat for it. */
        FLAT,
        /** On the ground as it is, whatever its height. */
        WILD,
        /** Over a street, whose ground is left alone. */
        OVER,
        /** On a terrace: the land does not come up to it. */
        RAISED,
        /** On ground made flat for it, and the street goes through. */
        THROUGH,
        /** On ground made flat for it, away from the streets. */
        LONE,
        /** On the wall of the town. */
        TOWER,
        /** Over the land or the water, which are left as they are. */
        STILTS,
        /** Over the sea, on its own posts: they go down to the bottom. */
        PIER,
        /** On the sea. */
        AFLOAT,
        /** On the wall of the town, where a canal goes through. */
        ASTRIDE
    }

    /** @param y of the ground */
    public record Way(int y, Surface surface) {
    }

    public enum Surface {
        PAVED, PATH, VERGE,
        /** Of the same stone as the foundations. */
        STAIRS, TERRACE,
        /** The walk on the wall of the town, and all that is under it. */
        WALL,
        /** Under a stake of the palisade. */
        STAKE,
        /** On both sides of the stairs between two tiers: a low wall, down to the ground. */
        RAIL,
        /** Of planks, with nothing under them. */
        DECK,
        /** The same, on a post that goes down to the ground. */
        PILE,
        /** The stone between the houses and the sea. */
        QUAY,
        /** Dug: its water is just under the ground. */
        CANAL,
        /** The street at the edge of it, over a wall as deep as the water. */
        BANK
    }

    public enum Fitting {
        LAMP, POST, LINE_X, LINE_Z, PARAPET, MERLON, CAP,
        /** What holds the cloths over a street. */
        PILLAR, BEAM_X, BEAM_Z, HANGING,
        /** Its variant is the number of its colour. */
        CLOTH,
        /** A whole stake: its variant is its height. */
        STAKE,
        /** Down to the ground: its variant is the way it looks. */
        LADDER,
        /** Into the water, or out of it: its variant is the way up. */
        STEP,
        PLANT,
        /** Its variant is the way it looks. */
        SEAT;

        public boolean isLight() {
            return this == LAMP || this == LINE_X || this == LINE_Z || this == HANGING;
        }
    }

    public record Fixture(BlockPos pos, Fitting fitting, int variant) {
        Fixture(BlockPos pos, Fitting fitting) {
            this(pos, fitting, 0);
        }
    }

    static long column(int x, int z) {
        return BlockPos.asLong(x, 0, z);
    }
}
