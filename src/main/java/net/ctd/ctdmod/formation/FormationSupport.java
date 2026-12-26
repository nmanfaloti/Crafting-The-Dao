package net.ctd.ctdmod.formation;

import java.util.function.Supplier;

import net.ctd.ctdmod.block.formation.FormationRuneBlock;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** What a formation is built with: the blocks of its corners, and the levels it is made for. */
public enum FormationSupport {
    /** Drawn on the ground: for beginners, and never stronger than intermediate. */
    RUNES("runes", CTDBlocks.FORMATION_RUNE, FormationLevel.NOVICE, FormationLevel.INTERMEDIATE),
    /** Flags around a core. */
    FLAGS("flags", () -> CTDBlocks.FORMATION_FLAG.block(), FormationLevel.ADVANCED, FormationLevel.GRANDMASTER);

    private final String name;
    private final Supplier<? extends Block> corner;
    private final FormationLevel minLevel;
    private final FormationLevel maxLevel;

    FormationSupport(String name, Supplier<? extends Block> corner, FormationLevel minLevel,
            FormationLevel maxLevel) {
        this.name = name;
        this.corner = corner;
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
    }

    /** The lowest level that can use it. */
    public FormationLevel minLevel() {
        return minLevel;
    }

    public boolean allows(FormationLevel level) {
        return level.compareTo(minLevel) >= 0;
    }

    /** The level that sets the power of a formation: an owner of a higher level gets no more from it. */
    public FormationLevel cap(FormationLevel level) {
        return level.compareTo(maxLevel) > 0 ? maxLevel : level;
    }

    /** Translation key of the message asking for the corners; its argument is the largest radius. */
    public String missingCornersKey() {
        return "message.ctdmod.formation.no_" + name;
    }

    /** A corner as it is when it was just placed. */
    public BlockState cornerState() {
        return corner.get().defaultBlockState();
    }

    public boolean isCorner(BlockState state) {
        return state.is(corner.get());
    }

    /** A corner that no running formation uses. */
    public boolean isUnusedCorner(BlockState state) {
        return isCorner(state) && !state.getValue(BlockStateProperties.LIT);
    }

    /** A block of a formation, lit or not. It gives no light if strangers must not see it. */
    public static BlockState lit(BlockState part, boolean lit, FormationLook look) {
        return part.setValue(BlockStateProperties.LIT, lit)
                .trySetValue(FormationRuneBlock.DIM, lit && look.hidesParts());
    }

    /** Lights or puts out the corner at a position. Does nothing if there is none. */
    public void setLit(Level level, BlockPos pos, boolean lit, FormationLook look) {
        BlockState state = level.getBlockState(pos);
        if (isCorner(state) && state.getValue(BlockStateProperties.LIT) != lit) {
            level.setBlock(pos, lit(state, lit, look), Block.UPDATE_CLIENTS);
        }
    }
}
