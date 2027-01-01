package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.combat.feat.Loose;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Something of an art that one climbs on, one step after the other, for as long as it is there: what is seen of it is drawn, this only carries. It goes on by itself, so it is always taken away. */
public final class Perch implements Loose.Thing {
    /** Of the top over the ground, in blocks: there is a step for each. */
    public static final int HIGH = 3;
    /** Half of the top, and how much wider each step under it is, in blocks. */
    private static final double TOP = 1.5;
    private static final double STAIR = 1;

    private final ServerLevel level;
    /** Not there yet: nobody is walled in. */
    private final List<BlockPos> missing = new ArrayList<>();
    private final List<BlockPos> placed = new ArrayList<>();
    private int left;

    /** @param foot its middle, on the ground */
    Perch(ServerLevel level, Vec3 foot, int lasts) {
        this.level = level;
        left = lasts;
        BlockPos middle = BlockPos.containing(foot.x, foot.y + 0.1, foot.z);
        int reach = (int) Math.ceil(half(0));
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, 0, -reach), middle.offset(reach, HIGH - 1, reach))) {
            if (Math.hypot(pos.getX() - middle.getX(), pos.getZ() - middle.getZ()) <= half(pos.getY() - middle.getY())) {
                missing.add(pos.immutable());
            }
        }
    }

    /** How wide a step is, from its middle. @param step 0 for the lowest */
    public static double half(int step) {
        return TOP + STAIR * (HIGH - 1 - step);
    }

    /** The middle of the block that a place is in: a perch is always there. */
    static Vec3 middle(Vec3 at) {
        return new Vec3(Math.floor(at.x) + 0.5, at.y, Math.floor(at.z) + 0.5);
    }

    @Override
    public ServerLevel level() {
        return level;
    }

    @Override
    public boolean tick() {
        if (left-- <= 0) {
            placed.stream().filter(pos -> level.getBlockState(pos).is(Blocks.BARRIER)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
            return false;
        }
        missing.removeIf(pos -> {
            if (!level.getBlockState(pos).isAir() || level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) {
                if (level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, Blocks.BARRIER.defaultBlockState(), Block.UPDATE_ALL);
                    placed.add(pos);
                }
                return true;
            }
            return false;
        });
        return true;
    }
}
