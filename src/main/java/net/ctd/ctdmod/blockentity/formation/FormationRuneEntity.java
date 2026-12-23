package net.ctd.ctdmod.blockentity.formation;

import net.ctd.ctdmod.block.formation.FormationRuneBlock;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Lets a corner rune be animated. Holds no game data. */
public class FormationRuneEntity extends BlockEntity implements AnimatedRune {
    private static final int DRAWING_TICKS = 10;

    private final RuneAnimation animation = new RuneAnimation(DRAWING_TICKS);

    public FormationRuneEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.FORMATION_RUNE.get(), pos, state);
    }

    @Override
    public RuneAnimation animation() {
        return animation;
    }

    @Override
    public void clientTick() {
        animation.tick(getBlockState().getValue(FormationRuneBlock.LIT));
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id == EVENT_DRAWN) {
            animation.startDrawing();
            return true;
        }
        return super.triggerEvent(id, value);
    }
}
