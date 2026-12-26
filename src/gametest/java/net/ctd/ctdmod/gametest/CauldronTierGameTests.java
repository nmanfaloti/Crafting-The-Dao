package net.ctd.ctdmod.gametest;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.RefiningGame;
import net.ctd.ctdmod.alchemy.RefiningProfile;
import net.ctd.ctdmod.block.alchemy.AlchemyCauldron;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.multiblock.MultiblockPartBlock;
import net.ctd.ctdmod.multiblock.MultiblockPattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class CauldronTierGameTests {
    private static final BlockPos CORE = new BlockPos(4, 2, 4);

    private static AlchemyCauldronEntity core(GameTestHelper h, Block block) {
        h.setBlock(CORE, block);
        return h.getBlockEntity(CORE);
    }

    private static void set(GameTestHelper h, int dx, int dy, int dz, Block block) {
        h.setBlock(CORE.offset(dx, dy, dz), block);
    }

    private static void bronzeLegs(GameTestHelper h, int count) {
        int[][] corners = {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
        for (int i = 0; i < count; i++) {
            set(h, corners[i][0], -1, corners[i][1], CTDBlocks.BRONZE_CAULDRON_LEG.block());
        }
        if (count == 4) {
            set(h, 0, 1, 0, CTDBlocks.BRONZE_CAULDRON_LID.block());
        }
    }

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) h.fail(what);
    }

    private static List<String> keys(AlchemyCauldronEntity be, GameTestHelper h) {
        InsightTooltip t = new InsightTooltip();
        be.addInsight(t, new InsightContext(h.makeMockPlayer(GameType.SURVIVAL), h.getLevel(), h.absolutePos(CORE), true, true));
        return t.lines().stream().map(l -> l.text().getContents() instanceof TranslatableContents tc ? tc.getKey() : "").toList();
    }

    @GameTest(template = "empty")
    public static void tiersAreLoaded(GameTestHelper h) {
        check(h, core(h, CTDBlocks.ALCHEMY_CAULDRON.block()).tier().maxRank() == 1, "clay rank 1 (same id)");
        check(h, core(h, CTDBlocks.BRONZE_CAULDRON.block()).tier().maxRank() == 2, "bronze rank 2");
        check(h, core(h, CTDBlocks.JADE_CAULDRON.block()).tier().greenZoneBonus() == 0.1f, "jade +10%");
        AlchemyCauldronEntity dragon = core(h, CTDBlocks.DRAGON_CAULDRON.block());
        check(h, dragon.tier().maxRank() == 4 && dragon.tier().greenZoneBonus() == 0.2f, "dragon rank 4 +20%");
        check(h, core(h, CTDBlocks.ALCHEMY_CAULDRON.block()).structure() == null, "clay has no structure");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void bronzeFormsAndBreaks(GameTestHelper h) {
        AlchemyCauldronEntity be = core(h, CTDBlocks.BRONZE_CAULDRON.block());
        check(h, be.structure().missing(h.getLevel(), h.absolutePos(CORE)).size() == 5, "4 legs + lid missing");
        check(h, keys(be, h).contains("insight.ctdmod.alchemy_cauldron.structure_incomplete"), "insight: incomplete");
        check(h, keys(be, h).contains("insight.ctdmod.multiblock.missing"), "insight: next block");
        bronzeLegs(h, 3);
        List<MultiblockPattern.Missing> missing = be.structure().missing(h.getLevel(), h.absolutePos(CORE));
        check(h, missing.size() == 2 && missing.get(0).offset().equals(new BlockPos(1, -1, 1)), "1 leg + lid missing: " + missing);
        check(h, !be.structure().tryAssemble(h.getLevel(), h.absolutePos(CORE)), "does not form incomplete");
        bronzeLegs(h, 4);
        // Forms on its own within a second
        h.succeedWhen(() -> {
            h.assertTrue(be.isAssembled(), "formed automatically");
            h.assertBlockProperty(CORE, AlchemyCauldron.FORMED, true);
            h.assertBlockProperty(CORE.offset(-1, -1, -1), MultiblockPartBlock.FORMED, true);
        });
    }

    /** A chunk can be sent before the first tick of the cauldrons it has just loaded. */
    @GameTest(template = "empty")
    public static void formedIsSentBeforeTheFirstTick(GameTestHelper h) {
        AlchemyCauldronEntity be = core(h, CTDBlocks.BRONZE_CAULDRON.block());
        bronzeLegs(h, 4);
        check(h, be.structure().tryAssemble(h.getLevel(), h.absolutePos(CORE)), "forms");
        var registries = h.getLevel().registryAccess();
        AlchemyCauldronEntity loaded = new AlchemyCauldronEntity(be.getBlockPos(), be.getBlockState());
        loaded.loadWithComponents(be.saveWithoutMetadata(registries), registries);
        loaded.setLevel(h.getLevel());
        check(h, loaded.getUpdateTag(registries).getBoolean("Formed"), "formed state sent without any tick");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingAPartUndoesTheStructure(GameTestHelper h) {
        AlchemyCauldronEntity be = core(h, CTDBlocks.BRONZE_CAULDRON.block());
        bronzeLegs(h, 4);
        check(h, be.structure().tryAssemble(h.getLevel(), h.absolutePos(CORE)), "forms");
        be.getInventory().insertInput(new ItemStack(Items.IRON_INGOT), false);
        h.getLevel().destroyBlock(h.absolutePos(CORE.offset(1, -1, 1)), true);
        check(h, !be.isAssembled(), "undone");
        h.assertBlockProperty(CORE, AlchemyCauldron.FORMED, false);
        h.assertBlockProperty(CORE.offset(-1, -1, -1), MultiblockPartBlock.FORMED, false);
        check(h, !be.getInventory().inputList().get(0).isEmpty(), "contents kept");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void twoCoresCannotShareLegs(GameTestHelper h) {
        AlchemyCauldronEntity a = core(h, CTDBlocks.BRONZE_CAULDRON.block());
        bronzeLegs(h, 4);
        check(h, a.structure().tryAssemble(h.getLevel(), h.absolutePos(CORE)), "first forms");
        // Second core 2 blocks east shares the legs at x+1
        BlockPos other = CORE.offset(2, 0, 0);
        h.setBlock(other, CTDBlocks.BRONZE_CAULDRON.block());
        h.setBlock(other.offset(1, -1, -1), CTDBlocks.BRONZE_CAULDRON_LEG.block());
        h.setBlock(other.offset(1, -1, 1), CTDBlocks.BRONZE_CAULDRON_LEG.block());
        AlchemyCauldronEntity b = h.getBlockEntity(other);
        check(h, b.structure().missing(h.getLevel(), h.absolutePos(other)).size() == 3, "shared legs (+ lid) count as missing");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void jadeAndDragonForm(GameTestHelper h) {
        AlchemyCauldronEntity jade = core(h, CTDBlocks.JADE_CAULDRON.block());
        for (int[] c : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) set(h, c[0], -1, c[1], CTDBlocks.JADE_CAULDRON_LEG.block());
        for (int[] c : new int[][]{{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) set(h, c[0], 0, c[1], CTDBlocks.JADE_CAULDRON_WALL.block());
        set(h, 0, 1, 0, CTDBlocks.JADE_CAULDRON_LID.block());
        check(h, jade.structure().tryAssemble(h.getLevel(), h.absolutePos(CORE)), "jade forms");
        jade.structure().disassemble(h.getLevel(), h.absolutePos(CORE));
        for (int x = -4; x <= 4; x++) for (int y = -1; y <= 3; y++) for (int z = -4; z <= 4; z++)
            if (!(x == 0 && y == 0 && z == 0)) set(h, x, y, z, Blocks.AIR);

        AlchemyCauldronEntity dragon = core(h, CTDBlocks.DRAGON_CAULDRON.block());
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
            if (!(x == 0 && z == 0)) set(h, x, -1, z, CTDBlocks.DRAGON_CAULDRON_BASE.block());
        for (int[] c : new int[][]{{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) set(h, c[0], 0, c[1], CTDBlocks.DRAGON_CAULDRON_WALL.block());
        set(h, 0, 1, 0, CTDBlocks.DRAGON_CAULDRON_LID.block());
        List<MultiblockPattern.Missing> missing = dragon.structure().missing(h.getLevel(), h.absolutePos(CORE));
        check(h, missing.isEmpty(), "dragon complete: " + missing);
        check(h, dragon.structure().tryAssemble(h.getLevel(), h.absolutePos(CORE)), "dragon forms");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void greenZoneBonus(GameTestHelper h) {
        AlchemyFlame flame = new AlchemyFlame(HolderSet.empty(), 4, net.ctd.ctdmod.alchemy.flame.FlameInfluence.NEUTRAL, 0, Optional.empty());
        float plain = new RefiningGame(RefiningProfile.DEFAULT, 100, 1, flame, 0f).state().zoneWidth();
        float jade = new RefiningGame(RefiningProfile.DEFAULT, 100, 1, flame, 0.1f).state().zoneWidth();
        float dragon = new RefiningGame(RefiningProfile.DEFAULT, 100, 1, flame, 0.2f).state().zoneWidth();
        check(h, Math.abs(jade / plain - 1.1f) < 1e-4 && Math.abs(dragon / plain - 1.2f) < 1e-4,
                "zone widths " + plain + " " + jade + " " + dragon);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void rankLimitShownInInsight(GameTestHelper h) {
        set(h, 0, -1, 0, Blocks.CAMPFIRE);
        AlchemyCauldronEntity clay = core(h, CTDBlocks.ALCHEMY_CAULDRON.block());
        clay.getInventory().insertInput(new ItemStack(Items.BARRIER), false);
        clay.updateRecipe();
        check(h, clay.getCurrentRecipe() != null && clay.getCurrentRecipe().value().rank() == 3, "rank 3 recipe matched");
        check(h, keys(clay, h).contains("insight.ctdmod.alchemy_cauldron.cauldron_too_weak"), "too weak: " + keys(clay, h));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void explosionReactions(GameTestHelper h) {
        // Clay shatters: block gone, contents dropped
        AlchemyCauldronEntity clay = core(h, CTDBlocks.ALCHEMY_CAULDRON.block());
        clay.getInventory().insertInput(new ItemStack(Items.IRON_INGOT), false);
        clay.tier().onExplosion().react(clay);
        h.assertBlockNotPresent(CTDBlocks.ALCHEMY_CAULDRON.block(), CORE);
        check(h, !h.getEntities(net.minecraft.world.entity.EntityType.ITEM).isEmpty(), "contents dropped");
        h.getEntities(net.minecraft.world.entity.EntityType.ITEM).forEach(ItemEntity::discard);

        // Bronze wears: 5 -> 4, the wear is kept on the item, breaks at 0
        AlchemyCauldronEntity bronze = core(h, CTDBlocks.BRONZE_CAULDRON.block());
        bronze.tier().onExplosion().react(bronze);
        check(h, bronze.durabilityLeft() == 4, "bronze 4/5: " + bronze.durabilityLeft());
        check(h, bronze.collectComponents().getOrDefault(CTDDataComponents.CAULDRON_WEAR.get(), 0) == 1, "wear on item");
        bronze.repair(1);
        check(h, bronze.durabilityLeft() == 5, "repair entry point");
        for (int i = 0; i < 5; i++) {
            bronze.tier().onExplosion().react(bronze);
        }
        h.assertBlockNotPresent(CTDBlocks.BRONZE_CAULDRON.block(), CORE);

        // Dragon takes nothing
        AlchemyCauldronEntity dragon = core(h, CTDBlocks.DRAGON_CAULDRON.block());
        dragon.tier().onExplosion().react(dragon);
        h.assertBlockPresent(CTDBlocks.DRAGON_CAULDRON.block(), CORE);
        h.succeed();
    }

    private static net.minecraft.world.phys.shapes.VoxelShape shape(GameTestHelper h, int dx, int dy, int dz) {
        BlockPos pos = h.absolutePos(CORE.offset(dx, dy, dz));
        return h.getLevel().getBlockState(pos).getCollisionShape(h.getLevel(), pos);
    }

    /** Whether something (a tiny box) collides at a place given in pixels from the core's corner. */
    private static boolean solid(GameTestHelper h, double x, double y, double z) {
        var at = net.minecraft.world.phys.Vec3.atLowerCornerOf(h.absolutePos(CORE)).add(x / 16, y / 16, z / 16);
        return !h.getLevel().noCollision(net.minecraft.world.phys.AABB.ofSize(at, 0.01, 0.01, 0.01));
    }

    @GameTest(template = "empty")
    public static void formedCollisionFollowsModel(GameTestHelper h) {
        AlchemyCauldronEntity be = core(h, CTDBlocks.BRONZE_CAULDRON.block());
        bronzeLegs(h, 4);
        h.setBlock(CORE.below(), Blocks.CAMPFIRE);
        h.setBlock(CORE.offset(0, 0, -1), Blocks.STONE); // In the way: must be left alone
        check(h, shape(h, -1, -1, -1).bounds().getYsize() == 1 && shape(h, -1, -1, -1).toAabbs().size() > 3, "leg alone follows its model");
        check(h, be.structure().tryAssemble(h.getLevel(), h.absolutePos(CORE)), "forms");
        h.assertBlockPresent(CTDBlocks.MULTIBLOCK_FILLER.get(), CORE.offset(1, 0, 0));
        h.assertBlockPresent(Blocks.STONE, CORE.offset(0, 0, -1));
        h.assertBlockPresent(Blocks.CAMPFIRE, CORE.below());
        check(h, solid(h, 22, 4, 8), "flank of the belly, outside the core block");
        check(h, solid(h, 25, 4, 8), "dragon handle");
        check(h, !solid(h, 25, 4, 15), "air beside the belly");
        check(h, !solid(h, 8, 14, 8), "hollow inside");
        check(h, solid(h, 8, 1, 8), "inner floor");
        check(h, !solid(h, 8, 25, 8), "lid set aside: open above");
        be.setLidShut(true);
        check(h, solid(h, 8, 21, 8), "lid closed");
        be.setLidShut(false);
        var filler = h.absolutePos(CORE.offset(1, 0, 0));
        ServerPlayerBreaker.breakBlock(h, filler);
        h.assertBlockNotPresent(CTDBlocks.BRONZE_CAULDRON.block(), CORE);
        for (BlockPos p : BlockPos.betweenClosed(CORE.offset(-2, -1, -2), CORE.offset(2, 2, 2))) {
            h.assertBlockNotPresent(CTDBlocks.MULTIBLOCK_FILLER.get(), p.immutable());
        }
        h.assertBlockPresent(CTDBlocks.BRONZE_CAULDRON_LEG.block(), CORE.offset(1, -1, 1));
        h.succeed();
    }

    private static final class ServerPlayerBreaker {
        @SuppressWarnings("removal")
        static void breakBlock(GameTestHelper h, BlockPos pos) {
            var player = h.makeMockServerPlayerInLevel();
            player.setGameMode(GameType.CREATIVE);
            player.moveTo(pos.getCenter());
            player.gameMode.destroyBlock(pos);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void lidByHand(GameTestHelper h) {
        AlchemyCauldronEntity be = core(h, CTDBlocks.BRONZE_CAULDRON.block());
        bronzeLegs(h, 4);
        be.structure().tryAssemble(h.getLevel(), h.absolutePos(CORE));
        var player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.setShiftKeyDown(true);
        check(h, be.isAssembled() && !be.isLidClosed(), "starts open");
        check(h, click(h, player, CORE) && be.isLidClosed(), "closes");
        click(h, player, CORE);
        check(h, be.isLidClosed(), "held click does nothing");
        h.runAfterDelay(25, () -> {
            check(h, click(h, player, CORE.offset(1, 0, 0)) && !be.isLidClosed(), "opens, clicked on its side");
            h.runAfterDelay(25, () -> {
                click(h, player, CORE);
                check(h, be.isLidClosed(), "closes again");
                be.addObject(new ItemStack(Items.APPLE), null);
                check(h, !be.isLidClosed(), "an ingredient opens it");
                h.runAfterDelay(25, () -> {
                    click(h, player, CORE);
                    check(h, !be.isLidClosed() && player.getMainHandItem().is(Items.APPLE), "takes the apple back instead");
                    player.getInventory().clearContent();
                    click(h, player, CORE);
                    check(h, !be.isLidClosed(), "not right after emptying it");
                    h.succeed();
                });
            });
        });
    }

    private static boolean click(GameTestHelper h, net.minecraft.server.level.ServerPlayer player, BlockPos at) {
        BlockPos pos = h.absolutePos(at);
        return player.gameMode.useItemOn(player, h.getLevel(), ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(pos.getCenter(), net.minecraft.core.Direction.UP, pos, false)).consumesAction();
    }
}
