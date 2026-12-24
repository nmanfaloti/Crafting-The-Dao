package net.ctd.ctdmod.blockentity.formation;

import net.ctd.ctdmod.block.formation.FormationFlagBlock;
import net.ctd.ctdmod.blockentity.component.Transition;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Lets the pennant of a flag be animated. Holds no game data. */
public class FormationFlagEntity extends BlockEntity {
    private static final int TRANSITION_TICKS = 20;

    private final Transition activation = new Transition(TRANSITION_TICKS);

    public FormationFlagEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.FORMATION_FLAG.get(), pos, state);
    }

    public void clientTick() {
        activation.tick(getBlockState().getValue(FormationFlagBlock.LIT));
    }

    /** How much the flag shows a running formation, from 0 to 1. */
    public float activation(float partialTick) {
        return activation.get(partialTick);
    }
}
