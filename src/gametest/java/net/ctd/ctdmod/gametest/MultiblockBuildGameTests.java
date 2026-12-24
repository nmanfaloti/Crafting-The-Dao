package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.multiblock.MultiblockBuilds;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class MultiblockBuildGameTests {
    private static final BlockPos CORE = new BlockPos(4, 2, 4);

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, GameType mode) {
        ServerPlayer p;
        try {
            p = h.makeMockServerPlayerInLevel();
        } catch (UnsupportedOperationException e) {
            var list = h.getLevel().getServer().getPlayerList().getPlayers();
            p = list.get(list.size() - 1);
        }
        p.setGameMode(mode);
        p.getInventory().clearContent();
        BlockPos abs = h.absolutePos(CORE.offset(2, 0, 0));
        p.teleportTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5);
        return p;
    }

    private static AlchemyCauldronEntity bronze(GameTestHelper h) {
        h.setBlock(CORE, CTDBlocks.BRONZE_CAULDRON.block());
        return h.getBlockEntity(CORE);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void buildsWithFullInventory(GameTestHelper h) {
        AlchemyCauldronEntity be = bronze(h);
        ServerPlayer p = player(h, GameType.SURVIVAL);
        p.getInventory().add(new ItemStack(CTDBlocks.BRONZE_CAULDRON_LEG.block(), 4));
        p.getInventory().add(new ItemStack(CTDBlocks.BRONZE_CAULDRON_LID.block(), 1));
        MultiblockBuilds.toggle(p, h.absolutePos(CORE));
        h.runAfterDelay(2, () -> h.assertTrue(!be.isAssembled(), "not instant"));
        h.succeedWhen(() -> {
            h.assertTrue(be.isAssembled(), "formed after building");
            h.assertTrue(p.getInventory().countItem(CTDBlocks.BRONZE_CAULDRON_LEG.asItem()) == 0, "legs used");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void buildsWhatItCanAndSkipsOccupied(GameTestHelper h) {
        AlchemyCauldronEntity be = bronze(h);
        h.setBlock(CORE.offset(-1, -1, -1), Blocks.STONE);
        ServerPlayer p = player(h, GameType.SURVIVAL);
        p.getInventory().add(new ItemStack(CTDBlocks.BRONZE_CAULDRON_LEG.block(), 2));
        MultiblockBuilds.toggle(p, h.absolutePos(CORE));
        h.runAfterDelay(60, () -> {
            h.assertBlockPresent(Blocks.STONE, CORE.offset(-1, -1, -1));
            h.assertTrue(be.structure().missing(h.getLevel(), h.absolutePos(CORE)).size() == 3, "3 left (1 occupied, 1 leg, 1 lid)");
            h.assertTrue(!be.isAssembled(), "not formed");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void creativeUsesNothing(GameTestHelper h) {
        AlchemyCauldronEntity be = bronze(h);
        ServerPlayer p = player(h, GameType.CREATIVE);
        MultiblockBuilds.toggle(p, h.absolutePos(CORE));
        h.succeedWhen(() -> h.assertTrue(be.isAssembled(), "creative builds without items"));
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void stopsWhenPlayerWalksAway(GameTestHelper h) {
        AlchemyCauldronEntity be = bronze(h);
        ServerPlayer p = player(h, GameType.CREATIVE);
        MultiblockBuilds.toggle(p, h.absolutePos(CORE));
        h.runAfterDelay(1, () -> p.teleportTo(p.getX() + 50, p.getY(), p.getZ()));
        h.runAfterDelay(60, () -> {
            h.assertTrue(!be.isAssembled(), "stopped before the end");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void intervalShrinksWithSize(GameTestHelper h) {
        h.assertTrue(net.ctd.ctdmod.multiblock.MultiblockBuilder.intervalFor(5) == 4, "bronze 4");
        h.assertTrue(net.ctd.ctdmod.multiblock.MultiblockBuilder.intervalFor(9) == 2, "jade 2");
        h.assertTrue(net.ctd.ctdmod.multiblock.MultiblockBuilder.intervalFor(29) == 1, "dragon 1");
        h.succeed();
    }
}
