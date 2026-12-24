package net.ctd.ctdmod.blockentity.formation;

import net.ctd.ctdmod.block.formation.FormationRuneBlock;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Lets a rune on the edge of a formation be animated. Holds no game data. */
public class FormationRuneEntity extends BlockEntity implements AnimatedRune {
    private static final int DRAWING_TICKS = 10;
    /** Covers the time until the next call, whichever entity ticks first. */
    private static final int HOLD_TICKS = 2;

    private final RuneAnimation animation = new RuneAnimation(DRAWING_TICKS);
    private int heldTicks;

    public FormationRuneEntity(BlockPos pos, BlockState state) {
        this(CTDBlockEntities.FORMATION_RUNE.get(), pos, state);
    }

    protected FormationRuneEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public RuneAnimation animation() {
        return animation;
    }

    @Override
    public void clientTick() {
        animation.tick(getBlockState().getValue(FormationRuneBlock.LIT) || heldTicks > 0);
        heldTicks = Math.max(0, heldTicks - 1);
    }

    /** Keeps the rune glowing a little longer. Called each tick while the great circle still shows. */
    void holdGlow() {
        heldTicks = HOLD_TICKS;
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
