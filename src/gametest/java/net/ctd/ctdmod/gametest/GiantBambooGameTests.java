package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDLands;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Giant bamboo side by side makes one stalk. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class GiantBambooGameTests {
    @GameTest(template = "empty")
    public static void bambooJoinsItsNeighbours(GameTestHelper h) {
        BlockPos west = new BlockPos(0, 2, 0);
        BlockState bamboo = CTDLands.GIANT_BAMBOO.block().defaultBlockState();
        h.setBlock(west, bamboo);
        h.setBlock(west.east(), bamboo);
        boolean joined = h.getBlockState(west).getValue(BlockStateProperties.EAST) && !h.getBlockState(west).getValue(BlockStateProperties.WEST);
        h.setBlock(west.east(), Blocks.AIR);
        boolean apart = !h.getBlockState(west).getValue(BlockStateProperties.EAST);
        h.setBlock(west, Blocks.AIR);
        if (!joined || !apart) {
            h.fail("joined " + joined + ", apart again " + apart);
        }
        h.succeed();
    }
}
