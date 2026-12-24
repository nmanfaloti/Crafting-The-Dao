package net.ctd.ctdmod.block.formation;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Rune added to a formation, in the middle of one of its sides. Its block entity knows which one it is. */
public class ElementalRuneBlock extends FormationRuneBlock {
    public ElementalRuneBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CTDBlockEntities.ELEMENTAL_RUNE.get().create(pos, state);
    }
}
