package net.ctd.ctdmod.village.murim.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A red lantern. It swings when it hangs. */
public class PaperLanternBlock extends LanternBlock implements Swaying {
    private static final VoxelShape STANDING = box(3, 0, 3, 13, 12, 13);
    private static final VoxelShape HUNG = box(3, 1, 3, 13, 16, 13);

    public PaperLanternBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? HUNG : STANDING;
    }

    @Override
    public String swinging(BlockState state) {
        return state.getValue(HANGING) ? "red_paper_lantern_hanging" : null;
    }

    @Override
    public double pivot() {
        return 1;
    }
}
