package net.ctd.ctdmod.formation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.phys.AABB;

/** Where a formation can put someone: never in a block, in lava or over a hole. */
public final class SafePlace {
    /** The floor may be this much lower than the feet. */
    private static final double MAX_DROP = 3;

    private SafePlace() {
    }

    /** @param box of who would stand there */
    public static boolean isFree(ServerLevel level, AABB box) {
        AABB withFloor = box.expandTowards(0, -MAX_DROP, 0);
        return level.noCollision(box) && !level.noBlockCollision(null, withFloor)
                && level.getBlockStatesIfLoaded(withFloor).noneMatch(state -> state.getFluidState().is(FluidTags.LAVA));
    }
}
