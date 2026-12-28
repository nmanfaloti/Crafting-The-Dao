package net.ctd.ctdmod.gametest;

import java.util.List;

import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.FusionOrder;
import net.ctd.ctdmod.alchemy.OpeningGesture;
import net.ctd.ctdmod.alchemy.RefiningGame;
import net.ctd.ctdmod.alchemy.RefiningGame.Stage;
import net.ctd.ctdmod.alchemy.alchemist.Alchemist;
import net.ctd.ctdmod.alchemy.alchemist.Alchemists;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class RefiningStagesGameTests {
    private static final BlockPos CORE = new BlockPos(4, 2, 4);
    private static final ResourceLocation HEALING = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "alchemy/pills/healing_pill");

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) h.fail(what);
    }

    private static int placeOf(FusionOrder f, Item item) {
        return f.floating().stream().filter(x -> x.stack().is(item)).findFirst().map(FusionOrder.Floating::place).orElse(-1);
    }

    @GameTest(template = "empty")
    public static void fusionOrderCountsMistakes(GameTestHelper h) {
        FusionOrder f = new FusionOrder(List.of(new ItemStack(CTDHerbs.GINSENG.item().get(), 2), new ItemStack(Items.SUGAR), new ItemStack(Items.KELP)));
        check(h, f.steps(false).size() == 3 && f.steps(false).stream().allMatch(s -> s.stack().isEmpty()), "unknown order hidden");
        check(h, f.steps(true).get(0).stack().is(CTDHerbs.GINSENG.item().get()), "known order shown");
        check(h, f.floating().size() == 3 && f.places() == 3, "all float");
        f.pick(7);
        f.pick(-1);
        check(h, f.pollNews() == null, "nothing there");
        int kelp = placeOf(f, Items.KELP);
        f.pick(kelp);
        FusionOrder.Pick pick = f.pollNews();
        check(h, pick != null && !pick.right() && f.mistakes() == 1, "kelp too early");
        f.pick(kelp);
        check(h, f.pollNews() == null && f.mistakes() == 1 && f.floating().size() == 2, "not twice");
        f.pick(placeOf(f, CTDHerbs.GINSENG.item().get()));
        check(h, f.pollNews().right(), "apple in turn");
        check(h, f.steps(false).get(0).stack().is(Items.KELP) && f.steps(false).get(2).stack().isEmpty(), "history shown");
        f.pick(placeOf(f, Items.SUGAR));
        check(h, f.isComplete() && f.mistakes() == 1 && f.floating().isEmpty(), "done, 1 mistake");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sameIngredientTwice(GameTestHelper h) {
        FusionOrder f = new FusionOrder(List.of(new ItemStack(CTDHerbs.GINSENG.item().get()), new ItemStack(Items.MELON_SLICE), new ItemStack(CTDHerbs.GINSENG.item().get())));
        check(h, f.floating().size() == 3 && f.isNeeded(), "three things float");
        f.pick(placeOf(f, CTDHerbs.GINSENG.item().get()));
        check(h, f.pollNews().right(), "either apple first");
        f.pick(placeOf(f, CTDHerbs.GINSENG.item().get()));
        check(h, !f.pollNews().right() && f.mistakes() == 1, "second apple before the melon");
        check(h, f.steps(true).get(2).added() && !f.steps(true).get(1).added(), "it takes its own step");
        f.pick(placeOf(f, Items.MELON_SLICE));
        check(h, f.pollNews().right() && f.isComplete(), "melon still right");
        check(h, !new FusionOrder(List.of(new ItemStack(CTDHerbs.GINSENG.item().get()), new ItemStack(CTDHerbs.GINSENG.item().get()))).isNeeded(), "no order with one kind");

        var recipe = (net.ctd.ctdmod.recipe.AlchemyRecipe) h.getLevel().getRecipeManager().byKey(HEALING).orElseThrow().value();
        var one = new net.ctd.ctdmod.recipe.AlchemyInput(List.of(new ItemStack(CTDHerbs.GINSENG.item().get()), new ItemStack(CTDHerbs.SPIRIT_DEW_GRASS.item().get())), net.neoforged.neoforge.fluids.FluidStack.EMPTY);
        check(h, recipe.computeConsumption(one) == null && java.util.Arrays.stream(recipe.computeMissing(one)).sum() == 1, "one apple is missing");
        var plenty = new net.ctd.ctdmod.recipe.AlchemyInput(List.of(new ItemStack(CTDHerbs.SPIRIT_DEW_GRASS.item().get(), 3), new ItemStack(CTDHerbs.GINSENG.item().get(), 5)), net.neoforged.neoforge.fluids.FluidStack.EMPTY);
        check(h, java.util.Arrays.equals(recipe.computeConsumption(plenty), new int[] {1, 2}), "takes 1 melon and 2 apples");
        var order = recipe.fusionOrder(plenty, 9);
        check(h, order.size() == 3 && order.get(0).is(CTDHerbs.GINSENG.item().get()) && order.get(1).is(CTDHerbs.SPIRIT_DEW_GRASS.item().get()) && order.get(2).is(CTDHerbs.GINSENG.item().get())
                && order.stream().allMatch(x -> x.getCount() == 1), "apple, melon, apple: " + order);
        h.succeed();
    }

    private static int openAt(float distance, int max) {
        OpeningGesture o = new OpeningGesture(max, 0.09f, 0.16f);
        while (!o.isReady() || Math.abs(Math.abs(o.needle() - o.zoneCenter()) - distance) > 0.05f) o.tick();
        o.open();
        return o.pills();
    }

    @GameTest(template = "empty")
    public static void openingCountsPills(GameTestHelper h) {
        check(h, openAt(0f, 3) == 3, "in the zone: 3");
        check(h, openAt(0.16f, 3) == 2, "near: 2");
        check(h, openAt(0.6f, 3) == 1, "far: 1");
        check(h, openAt(0.16f, 1) == 1, "beginner always 1");
        OpeningGesture late = new OpeningGesture(3, 0.09f, 0.16f);
        late.open();
        check(h, late.pills() == 0, "ignored during the lead-in");
        int ticks = 0;
        while (!late.tick()) ticks++;
        check(h, late.pills() == 1 && ticks < 260, "too late: 1 pill, " + ticks);
        check(h, new Alchemist(7, 0, java.util.Set.of()).maxPills() == 1 && new Alchemist(8, 0, java.util.Set.of()).maxPills() == 2
                && new Alchemist(15, 0, java.util.Set.of()).maxPills() == 3, "pills by level");
        h.succeed();
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.moveTo(h.absolutePos(CORE).getCenter().add(2, 0, 0));
        Alchemists.set(p, Alchemist.BEGINNER);
        return p;
    }

    private static AlchemyCauldronEntity pot(GameTestHelper h) {
        h.setBlock(CORE.below(), Blocks.CAMPFIRE);
        h.setBlock(CORE, CTDBlocks.ALCHEMY_CAULDRON.block());
        AlchemyCauldronEntity be = h.getBlockEntity(CORE);
        be.addObject(new ItemStack(CTDHerbs.SPIRIT_DEW_GRASS.item().get()), null);
        be.addObject(new ItemStack(CTDHerbs.GINSENG.item().get(), 2), null);
        return be;
    }

    private static int count(ServerPlayer p, Item item) {
        return p.getInventory().countItem(item);
    }

    private static void send(RefiningGame game, ServerPlayer p, Item item) {
        game.onInput(p.getUUID(), MiniGameInput.choose(placeOf(game.fusion(), item)));
    }

    /** Plays a whole refining; the wrong order if asked. */
    private static void play(GameTestHelper h, int level, boolean wrong, int pills) {
        ServerPlayer p = player(h);
        Alchemists.set(p, Alchemists.of(p).withLevel(level));
        AlchemyCauldronEntity be = pot(h);
        check(h, be.tryRefine(p), "starts");
        RefiningGame game = (RefiningGame) MiniGameManager.sessionOf(p).game();
        boolean[] fused = {false};
        h.onEachTick(() -> {
            RefiningGame.State s = game.stateFor(p.getUUID());
            if (s.stage().isHeated()) {
                game.onInput(p.getUUID(), s.temperature() < s.zoneCenter() ? MiniGameInput.press(0) : MiniGameInput.release(0));
            } else if (s.stage() == Stage.FUSION && !fused[0]) {
                check(h, be.isFusing() && !be.isLidClosed(), "lid open for the fusion");
                check(h, count(p, CTDHerbs.GINSENG.item().get()) == 0 && be.getInventory().inputList().get(1).getCount() == 2, "nothing given back");
                check(h, s.fusion().steps().get(0).stack().isEmpty(), "order unknown the first time");
                check(h, s.fusion().pos().equals(be.getBlockPos()), "position sent");
                ItemStack held = new ItemStack(Items.DIRT, 3);
                check(h, be.getInventory().insertInput(held, false).getCount() == 3, "pot locked");
                send(game, p, wrong ? CTDHerbs.SPIRIT_DEW_GRASS.item().get() : CTDHerbs.GINSENG.item().get());
                send(game, p, wrong ? CTDHerbs.GINSENG.item().get() : CTDHerbs.SPIRIT_DEW_GRASS.item().get());
                send(game, p, CTDHerbs.GINSENG.item().get());
                fused[0] = true;
            } else if (s.stage() == Stage.OPENING && s.opening().ready()
                    && Math.abs(s.opening().needle() - s.opening().zoneCenter()) < s.opening().zoneWidth() / 2) {
                game.onInput(p.getUUID(), MiniGameInput.press(0));
            }
        });
        h.succeedWhen(() -> {
            ItemStack out = be.getInventory().firstOutput();
            h.assertTrue(out.is(CTDItems.HEALING_PILL.get()), "pill made, stage " + game.stage() + " mastery " + game.mastery());
            h.assertTrue(out.getCount() == pills, "pills: " + out.getCount());
            h.assertTrue(!be.isRefining() && be.getInventory().lastInputSlot() < 0, "ingredients used");
            h.assertTrue(Alchemists.of(p).knows(HEALING), "recipe learned");
            h.assertTrue(wrong == game.state().mastery() < 0.93f, "mastery " + game.mastery());
        });
    }

    @GameTest(template = "empty", timeoutTicks = 900)
    public static void wholeRefiningThreePills(GameTestHelper h) {
        play(h, 15, false, 3);
    }

    @GameTest(template = "empty", timeoutTicks = 900)
    public static void wholeRefiningWrongOrder(GameTestHelper h) {
        play(h, 1, true, 1);
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void givingUpDuringFusionLosesNothing(GameTestHelper h) {
        ServerPlayer p = player(h);
        AlchemyCauldronEntity be = pot(h);
        check(h, be.tryRefine(p), "starts");
        RefiningGame game = (RefiningGame) MiniGameManager.sessionOf(p).game();
        h.onEachTick(() -> {
            RefiningGame.State s = game.state();
            if (s.stage() == Stage.EXTRACTION) {
                game.onInput(p.getUUID(), s.temperature() < s.zoneCenter() ? MiniGameInput.press(0) : MiniGameInput.release(0));
            } else if (s.stage() == Stage.FUSION && be.isRefining()) {
                send(game, p, CTDHerbs.SPIRIT_DEW_GRASS.item().get());
                p.setShiftKeyDown(true);
                be.useDuringFusion(p);
                check(h, !be.isRefining() && !be.isFusing(), "stopped");
                check(h, be.getInventory().inputList().get(0).is(CTDHerbs.SPIRIT_DEW_GRASS.item().get())
                        && be.getInventory().inputList().get(1).getCount() == 2, "nothing lost");
                h.succeed();
            }
        });
    }

    @GameTest(template = "empty")
    public static void alchemistLevels(GameTestHelper h) {
        Alchemist a = Alchemist.BEGINNER;
        check(h, a.xpToNext() == 100 && a.withLevel(4).xpToNext() == 800 && a.withLevel(20).xpToNext() == 0, "curve");
        check(h, a.gain(99).level() == 1 && a.gain(100).level() == 2 && a.gain(100 + 283 + 5).equals(new Alchemist(3, 5, java.util.Set.of())), "several levels at once");
        check(h, a.gain(10_000_000).level() == 20 && a.gain(10_000_000).xp() == 0, "stops at 20");
        int[] ranks = {1, 1, 2, 2, 3, 3, 4, 4};
        int[] levels = {1, 5, 6, 10, 11, 15, 16, 20};
        for (int i = 0; i < ranks.length; i++) check(h, a.withLevel(levels[i]).maxRank() == ranks[i], "rank at " + levels[i]);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Alchemists.set(p, a);
        check(h, Alchemists.reward(p, 1, 3, 1) == 40 && Alchemists.of(p).xp() == 40, "heavenly rank 1");
        check(h, Alchemists.reward(p, 1, 0, 1) == 5, "failure");
        check(h, Alchemists.reward(p, 2, 3, 1) == 80 && Alchemists.of(p).level() == 2 && Alchemists.of(p).xp() == 25, "level up");
        var tag = Alchemist.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, Alchemists.of(p)).getOrThrow();
        check(h, Alchemist.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag).getOrThrow().equals(Alchemists.of(p)), "saved");
        var stack = net.ctd.ctdmod.items.GradedItemStack.createFromStack(net.ctd.ctdmod.core.definition.CTDItems.HEALING_PILL.stack(1), 1).getStack();
        var pill = net.ctd.ctdmod.alchemy.pill.Pill.of(h.getLevel().registryAccess(), stack.getItem()).orElseThrow();
        float raw = net.ctd.ctdmod.alchemy.pill.PillConsumption.toxicity(pill, stack);
        stack.set(net.ctd.ctdmod.core.definition.CTDDataComponents.PURITY.get(), a.withLevel(11).purity());
        check(h, raw > 0 && Math.abs(net.ctd.ctdmod.alchemy.pill.PillConsumption.toxicity(pill, stack) - raw * 0.9f) < 1e-3, "purer pills");
        h.succeed();
    }
}
