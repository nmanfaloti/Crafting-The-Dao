package net.ctd.ctdmod.village.murim.folk;

import java.util.Set;

import javax.annotation.Nullable;

import net.ctd.ctdmod.village.murim.furniture.FurnitureBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.pathfinder.Path;

/**
 * How those of a village find their way. The game looks no further than 48 blocks, which is less than from the street to a room upstairs, and looks again at once when there is no way:
 * here it is looked for further, and what was not found is not looked for again so soon.
 */
public final class ResidentNavigation extends GroundPathNavigation {
    private static final float SIGHT = 96;
    /** How many more places than usual are looked at, on the way to one place and to any of several. */
    private static final float FARTHER = 4;
    private static final float LOOKS = 2;
    /** Beds and seats are not walked on: one goes beside them. */
    private static final int BESIDE = 1;
    private static final int AROUND = 8;
    private static final int AGAIN = 100;
    private static final int LATER = 200;
    private static final int SAME = 2;

    /** A way that does not go all the way, and from where. */
    private record Vain(BlockPos from, Set<BlockPos> to, Path path, long at) {
    }

    @Nullable
    private Vain vain;
    private long looksAgain;

    private ResidentNavigation(Villager one, Level level) {
        super(one, level);
        setCanOpenDoors(true);
        setCanFloat(true);
        setMaxVisitedNodesMultiplier(FARTHER);
    }

    /** From now on this one finds their way as those of a village do. */
    public static void give(Villager one) {
        if (!(one.navigation instanceof ResidentNavigation)) {
            one.navigation = new ResidentNavigation(one, one.level());
        }
    }

    /** The game would rather stand on what is solid: one goes beside a bed or an armchair, not over it. */
    @Nullable
    @Override
    public Path createPath(BlockPos to, int reach) {
        Block there = level.getBlockState(to).getBlock();
        return there instanceof BedBlock || there instanceof FurnitureBlock ? createPath(Set.of(to), AROUND, false, reach) : super.createPath(to, reach);
    }

    /** Those of whom any would do, such as the free beds around: there is no hurry to find one. */
    @Nullable
    @Override
    public Path createPath(Set<BlockPos> any, int reach) {
        long now = level.getGameTime();
        if (now < looksAgain) {
            return null;
        }
        setMaxVisitedNodesMultiplier(LOOKS);
        Path path = super.createPath(any, reach);
        setMaxVisitedNodesMultiplier(FARTHER);
        looksAgain = path == null ? 0 : now + LATER;
        return path;
    }

    @Nullable
    @Override
    protected Path createPath(Set<BlockPos> to, int around, boolean isAbove, int reach, float range) {
        long now = level.getGameTime();
        if (vain != null && now - vain.at() < AGAIN && vain.from().closerThan(mob.blockPosition(), SAME) && vain.to().equals(to)) {
            return vain.path();
        }
        Path path = super.createPath(to, around, isAbove, Math.max(reach, BESIDE), Math.max(range, SIGHT));
        vain = path == null || path.canReach() ? null : new Vain(mob.blockPosition(), Set.copyOf(to), path, now);
        return path;
    }

    /** A door changes nothing for those who open it. */
    @Override
    public boolean shouldRecomputePath(BlockPos at) {
        return !(level.getBlockState(at).getBlock() instanceof DoorBlock) && super.shouldRecomputePath(at);
    }
}
