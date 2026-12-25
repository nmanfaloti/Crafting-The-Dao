package net.ctd.ctdmod.gametest;

import java.util.UUID;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.FlameHearthEntity;
import net.ctd.ctdmod.alchemy.flame.FlameInfluence;
import net.ctd.ctdmod.alchemy.repair.RepairGame;
import net.ctd.ctdmod.alchemy.repair.RepairGame.Stage;
import net.ctd.ctdmod.alchemy.repair.RepairProfile;
import net.ctd.ctdmod.alchemy.repair.RepairSetup;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.ctd.ctdmod.minigame.MiniGameStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class RepairGameTests {
    private static final BlockPos CORE = new BlockPos(4, 2, 4);
    private static final UUID SOMEONE = new UUID(1, 2);

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) h.fail(what);
    }

    /** A formed bronze cauldron that lost some points, over this fire. */
    private static AlchemyCauldronEntity bronze(GameTestHelper h, Block fire, int wear) {
        h.setBlock(CORE.below(), fire);
        h.setBlock(CORE, CTDBlocks.BRONZE_CAULDRON.block());
        for (int x : new int[] {-1, 1}) for (int z : new int[] {-1, 1}) h.setBlock(CORE.offset(x, -1, z), CTDBlocks.BRONZE_CAULDRON_LEG.block());
        h.setBlock(CORE.above(), CTDBlocks.BRONZE_CAULDRON_LID.block());
        AlchemyCauldronEntity pot = h.getBlockEntity(CORE);
        pot.structure().tryAssemble(h.getLevel(), h.absolutePos(CORE));
        check(h, pot.isAssembled(), "formed");
        pot.damage(wear);
        return pot;
    }

    /** Someone of the third realm, whose flame burns under the cauldron if there is a brazier. */
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(4.5, 2, 1.5));
        p.moveTo(at.x, at.y, at.z);
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(5000, 10000, 9));
        if (h.getLevel().getBlockEntity(h.absolutePos(CORE.below())) instanceof FlameHearthEntity hearth) hearth.use(p);
        return p;
    }

    /** Plays without a fault. */
    private static void play(RepairGame game, UUID who) {
        RepairGame.State s = game.state();
        if (s.stage() == Stage.MELTING) {
            game.onInput(who, s.temperature() < s.zoneCenter() ? MiniGameInput.press(0) : MiniGameInput.release(0));
        } else if (s.seal().pills() == 0 && Math.abs(s.seal().needle() - s.seal().zoneCenter()) < s.seal().zoneWidth() / 2) {
            game.onInput(who, MiniGameInput.press(0));
        }
    }

    private static RepairGame game(GameTestHelper h, int items, int left) {
        RepairProfile profile = bronze(h, Blocks.CAMPFIRE, 1).tier().repair().orElseThrow();
        return new RepairGame(new RepairSetup(profile, () -> FlameInfluence.NEUTRAL, 0, new ItemStack(Items.COPPER_INGOT, items), left, 5));
    }

    /** The rules alone, all in one tick. */
    @GameTest(template = "empty")
    public static void repairPointsFollowTheSkill(GameTestHelper h) {
        RepairGame good = game(h, 3, 2);
        MiniGameStatus end = MiniGameStatus.RUNNING;
        int rounds = 0, points = 0, ticks = 0;
        while (end == MiniGameStatus.RUNNING && ticks++ < 3000) {
            play(good, SOMEONE);
            end = good.tick();
            int won = good.pollSealed();
            if (won > 0) {
                rounds++;
                points += won;
            }
        }
        check(h, end == MiniGameStatus.COMPLETED && rounds == 2 && points == 3, "2 then 1, no more than what is missing: " + rounds + " " + points);
        check(h, good.state().durability() == 5 && good.state().material().getCount() == 1, "like new, one item left");

        RepairGame lazy = game(h, 1, 1);
        end = MiniGameStatus.RUNNING;
        for (ticks = 0; end == MiniGameStatus.RUNNING && ticks < 3000; ticks++) {
            if (lazy.state().stage() == Stage.MELTING) play(lazy, SOMEONE);
            end = lazy.tick();
        }
        check(h, end == MiniGameStatus.COMPLETED && lazy.pollSealed() == 1, "one point when nobody seals");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 900)
    public static void cauldronIsRepaired(GameTestHelper h) {
        AlchemyCauldronEntity pot = bronze(h, CTDBlocks.FLAME_HEARTH.block(), 4);
        ServerPlayer p = player(h);
        pot.addObject(new ItemStack(Items.COPPER_INGOT, 3), p);
        float qi = p.getData(CTDAttachments.CULTIVATION).qi();
        check(h, pot.repairing().tryStart(p), "starts");
        RepairGame game = (RepairGame) MiniGameManager.sessionOf(p).game();
        ItemStack more = new ItemStack(Items.COPPER_INGOT);
        pot.addObject(more, p);
        check(h, more.getCount() == 1 && !pot.isLidClosed(), "nothing goes in meanwhile, the lid is open");
        h.onEachTick(() -> play(game, p.getUUID()));
        h.succeedWhen(() -> {
            h.assertTrue(!pot.repairing().isRunning() && pot.durabilityLeft() == 5, "like new: " + pot.durabilityLeft());
            h.assertTrue(pot.getInventory().inputList().get(0).getCount() == 1, "two items used");
            h.assertTrue(p.getData(CTDAttachments.CULTIVATION).qi() < qi, "for Qi");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void boilingOverNeverBreaksTheCauldron(GameTestHelper h) {
        AlchemyCauldronEntity pot = bronze(h, CTDBlocks.FLAME_HEARTH.block(), 3);
        ServerPlayer p = player(h);
        pot.addObject(new ItemStack(Items.COPPER_INGOT, 2), p);
        int[] expected = {1, 1};
        for (int i = 0; i < 2; i++) {
            int left = 1 - i, durability = expected[i];
            h.runAfterDelay(1 + i * 180, () -> {
                check(h, pot.repairing().tryStart(p), "starts");
                MiniGameManager.sessionOf(p).game().onInput(p.getUUID(), MiniGameInput.press(0));
            });
            h.runAfterDelay(170 + i * 180, () -> {
                check(h, !pot.repairing().isRunning() && pot.durabilityLeft() == durability, "one point left: " + pot.durabilityLeft());
                check(h, pot.getInventory().inputList().stream().mapToInt(ItemStack::getCount).sum() == left, "the item is lost");
            });
        }
        h.runAfterDelay(360, h::succeed);
    }

    @GameTest(template = "empty")
    public static void repairAsksForWearMetalAndFlame(GameTestHelper h) {
        AlchemyCauldronEntity pot = bronze(h, Blocks.CAMPFIRE, 0);
        ServerPlayer p = player(h);
        pot.addObject(new ItemStack(Items.COPPER_INGOT, 1), p);
        check(h, !pot.repairing().isReady(), "nothing to repair");
        pot.damage(2);
        check(h, pot.repairing().isReady() && !pot.repairing().tryStart(p), "a campfire is not enough");
        h.setBlock(CORE.below(), CTDBlocks.FLAME_HEARTH.block());
        ((FlameHearthEntity) h.getBlockEntity(CORE.below())).use(p);
        pot.addObject(new ItemStack(Items.IRON_INGOT), p);
        check(h, !pot.repairing().isReady(), "only the right metal");
        pot.takeOutputOrLastInput(p);
        check(h, pot.repairing().tryStart(p), "starts");
        MiniGameManager.leave(p);
        check(h, !pot.repairing().isRunning() && pot.durabilityLeft() == 3
                && pot.getInventory().inputList().get(0).getCount() == 1, "leaving costs nothing");
        h.succeed();
    }
}
