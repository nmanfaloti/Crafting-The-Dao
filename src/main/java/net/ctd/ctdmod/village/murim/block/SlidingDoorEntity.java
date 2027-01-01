package net.ctd.ctdmod.village.murim.block;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Saves nothing: remembers when the door began to move, to draw it on its way. */
public class SlidingDoorEntity extends BlockEntity {
    /** Ticks it is still drawn at its end, until the world around it is drawn again. */
    private static final int REST = 4;

    private long start;

    public SlidingDoorEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.SLIDING_DOOR.get(), pos, state);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        start = level.getGameTime();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void setBlockState(BlockState state) {
        boolean turned = state.getValue(SlidingDoorBlock.OPEN) != getBlockState().getValue(SlidingDoorBlock.OPEN);
        super.setBlockState(state);
        if (turned && level != null) {
            start = level.getGameTime();
        }
    }

    /** If it is on its way, or has just arrived. */
    public boolean moving() {
        return level.getGameTime() - start < SlidingDoorBlock.SLIDE + REST;
    }

    /** From 0, closed, to 1, open. */
    public float opening(float partialTick) {
        float way = Mth.clamp((level.getGameTime() - start + partialTick) / SlidingDoorBlock.SLIDE, 0, 1);
        float eased = way * way * (3 - 2 * way);
        return getBlockState().getValue(SlidingDoorBlock.OPEN) ? eased : 1 - eased;
    }
}
