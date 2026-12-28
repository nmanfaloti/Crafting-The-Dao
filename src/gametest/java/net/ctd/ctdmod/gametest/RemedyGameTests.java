package net.ctd.ctdmod.gametest;

import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.core.definition.CTDRemedies;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.remedy.DryingRackEntity;
import net.ctd.ctdmod.remedy.MortarEntity;
import net.ctd.ctdmod.remedy.Remedy;
import net.ctd.ctdmod.remedy.RemedyItem;
import net.ctd.ctdmod.remedy.RemedyKind;
import net.ctd.ctdmod.remedy.RemedySettings;
import net.ctd.ctdmod.toxicity.Toxicity;
import net.ctd.ctdmod.toxicity.ToxicityManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The remedies: herbs dried, ground, then drunk or laid on a body. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class RemedyGameTests {
    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static ItemStack water() {
        return PotionContents.createItemStack(Items.POTION, Potions.WATER);
    }

    /** As if they had hung there long enough. */
    private static void wait(FormationScene s, DryingRackEntity rack) {
        CompoundTag tag = rack.saveWithoutMetadata(s.level.registryAccess());
        long[] since = tag.getLongArray("Since");
        java.util.Arrays.setAll(since, i -> since[i] - RemedySettings.DRYING);
        tag.putLongArray("Since", since);
        rack.loadWithComponents(tag, s.level.registryAccess());
    }

    @GameTest(template = "empty")
    public static void herbsDryOnTheRack(GameTestHelper h) {
        FormationScene.play(h, "rack", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            BlockPos at = s.at(new BlockPos(5, 2, 5));
            s.level.setBlockAndUpdate(at, CTDBlocks.DRYING_RACK.block().defaultBlockState());
            DryingRackEntity rack = (DryingRackEntity) s.level.getBlockEntity(at);
            ItemStack herbs = CTDHerbs.GINSENG.item().get().ofYears(1000);
            herbs.setCount(3);
            rack.hang(herbs, p);
            rack.hang(herbs, p);
            check(h, herbs.getCount() == 1 && !rack.isDry(0), "one on each hook, still fresh");
            rack.take(p);
            check(h, p.getInventory().countItem(CTDHerbs.GINSENG.item().get()) == 1, "a fresh herb comes back as it was");
            wait(s, rack);
            check(h, rack.isDry(0), "dry");
            rack.take(p);
            ItemStack dry = p.getInventory().items.stream().filter(stack -> stack.is(CTDRemedies.DRIED_HERB.get())).findFirst().orElse(ItemStack.EMPTY);
            check(h, RemedyItem.remedy(dry).equals(new Remedy(RemedyKind.GINSENG, HerbStage.ANCESTRAL)) && dry.getCount() == 1, "a dry ancestral ginseng: " + dry);

            rack.hang(herbs, p);
            s.level.destroyBlock(at, false);
            check(h, s.level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2), item -> item.getItem().is(CTDHerbs.GINSENG.item().get())).size() == 1, "what hung falls");
        });
    }

    @GameTest(template = "empty")
    public static void whatAnHerbIsGoodFor(GameTestHelper h) {
        for (CTDHerbs.Herb herb : CTDHerbs.all()) {
            boolean rare = herb.item().get().constitution().isPresent();
            check(h, RemedyKind.of(new ItemStack(herb.item().get())).isPresent() != rare, herb.plant().getId() + " is dried, or too rare for that");
        }
        ItemStack soiled = new ItemStack(CTDHerbs.BLACK_ACONITE.item().get());
        HerbAge.set(soiled, HerbAge.kept(1000, false));
        check(h, Remedy.of(soiled).orElseThrow().equals(new Remedy(RemedyKind.ANTIDOTE, HerbStage.MATURE)), "a soiled herb loses a stage");
        HerbAge.set(soiled, HerbAge.kept(100, false));
        check(h, Remedy.of(soiled).orElseThrow().stage() == HerbStage.YOUNG, "but not the first one");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aFewTurnsMakePowder(GameTestHelper h) {
        BlockPos spot = new BlockPos(5, 2, 5);
        h.setBlock(spot, CTDBlocks.MORTAR.block());
        MortarEntity mortar = h.getBlockEntity(spot);
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        Remedy remedy = new Remedy(RemedyKind.DEW, HerbStage.MATURE);
        mortar.use(CTDRemedies.DRIED_HERB.get().of(remedy, 1), p);
        mortar.grind();
        mortar.grind();
        check(h, mortar.ground() == 1f / RemedySettings.GRINDS, "not two turns at once");
        for (int turn = 1; turn < RemedySettings.GRINDS; turn++) {
            h.runAfterDelay(10L * turn, mortar::grind);
        }
        h.runAfterDelay(60, () -> {
            check(h, mortar.ground() == 1, "powder: " + mortar.ground());
            ItemStack bottle = water();
            mortar.use(bottle, p);
            check(h, bottle.isEmpty() && mortar.remedy().isEmpty(), "the water takes it all");
            ItemStack made = p.getInventory().items.stream().filter(stack -> stack.is(CTDRemedies.INFUSION.get())).findFirst().orElse(ItemStack.EMPTY);
            check(h, made.getCount() == 1 && RemedyItem.remedy(made).equals(remedy), "an infusion: " + made);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void infusionsWorkFromTheInside(GameTestHelper h) {
        FormationScene.play(h, "tea", s -> {
            ServerPlayer p = s.player("p", FormationLevel.ADVANCED, new BlockPos(2, 2, 2));
            net.ctd.ctdmod.data.CultivationUtil.setNiveau(p, 20);
            float max = ReserveQi.max(p);
            check(h, max > 0, "a cultivator with a reserve");
            ReserveQi.prendre(p, max);
            drink(s, p, RemedyKind.GINSENG);
            check(h, Math.abs(ReserveQi.valeur(p) - max * 0.6f) < 0.5f && p.hasEffect(CTDMobEffects.ACCUMULATION), "Qi: " + ReserveQi.valeur(p) + " of " + max);
            check(h, p.getInventory().countItem(Items.GLASS_BOTTLE) == 1 || p.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle is left");
            check(h, p.getCooldowns().isOnCooldown(CTDRemedies.INFUSION.get()), "one at a time");

            ToxicityManager.set(p, new Toxicity(50, false));
            drink(s, p, RemedyKind.DEW);
            check(h, ToxicityManager.get(p).value() == 15, "toxicity: " + ToxicityManager.get(p).value());
            ToxicityManager.set(p, new Toxicity(0, false));

            p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            drink(s, p, RemedyKind.ANTIDOTE);
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            check(h, !p.hasEffect(MobEffects.POISON), "no poison, now or later");

            p.setTicksFrozen(100);
            drink(s, p, RemedyKind.GINGER);
            drink(s, p, RemedyKind.MUSHROOM);
            check(h, p.getTicksFrozen() == 0 && p.hasEffect(CTDMobEffects.HASTENED) && p.hasEffect(MobEffects.NIGHT_VISION), "warm, light, and sees at night");
        });
    }

    private static void drink(FormationScene s, ServerPlayer p, RemedyKind kind) {
        ItemStack tea = CTDRemedies.INFUSION.get().of(new Remedy(kind, HerbStage.ANCESTRAL), 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, tea.finishUsingItem(s.level, p));
    }

    @GameTest(template = "empty")
    public static void poulticesHealCompanionsToo(GameTestHelper h) {
        FormationScene.play(h, "balm", s -> {
            ServerPlayer healer = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            ServerPlayer hurt = s.player("q", FormationLevel.NOVICE, new BlockPos(3, 2, 2));
            hurt.setHealth(5);
            ItemStack balm = CTDRemedies.POULTICE.get().of(new Remedy(RemedyKind.GINSENG, HerbStage.MATURE), 2);
            healer.setItemInHand(InteractionHand.MAIN_HAND, balm);
            balm.interactLivingEntity(healer, hurt, InteractionHand.MAIN_HAND);
            balm.interactLivingEntity(healer, hurt, InteractionHand.MAIN_HAND);
            check(h, hurt.getHealth() == 12 && balm.getCount() == 1, "healed once: " + hurt.getHealth() + ", " + balm.getCount() + " left");

            hurt.addEffect(new MobEffectInstance(CTDMobEffects.STUNNED, 100));
            hurt.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
            new Remedy(RemedyKind.ANTIDOTE, HerbStage.YOUNG).lay(hurt);
            check(h, hurt.getActiveEffects().isEmpty(), "free of venom: " + hurt.getActiveEffects());
            hurt.setRemainingFireTicks(100);
            new Remedy(RemedyKind.DEW, HerbStage.YOUNG).lay(hurt);
            new Remedy(RemedyKind.MUSHROOM, HerbStage.ANCESTRAL).lay(hurt);
            check(h, !hurt.isOnFire() && hurt.hasEffect(MobEffects.FIRE_RESISTANCE) && hurt.getAbsorptionAmount() == 12, "fire out, skin hard: " + hurt.getAbsorptionAmount());
        });
    }

    @GameTest(template = "empty")
    public static void theToolsAreCrafted(GameTestHelper h) {
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack string = new ItemStack(Items.STRING);
        ItemStack stone = new ItemStack(Items.COBBLESTONE);
        ItemStack none = ItemStack.EMPTY;
        crafts(h, CTDBlocks.DRYING_RACK.stack(), List.of(stick, stick, stick, string, string, string, stick, none, stick));
        crafts(h, CTDBlocks.MORTAR.stack(), List.of(none, stick, none, stone, none, stone, stone, stone, stone));
        h.succeed();
    }

    private static void crafts(GameTestHelper h, ItemStack wanted, List<ItemStack> grid) {
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var made = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel());
        check(h, made.isPresent() && made.get().value().assemble(input, h.getLevel().registryAccess()).is(wanted.getItem()), wanted + " is made: " + made);
    }

    /** A click on the block, as the game does it. */
    private static void click(FormationScene s, ServerPlayer p, BlockPos at, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        p.gameMode.useItemOn(p, s.level, held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    @GameTest(template = "empty")
    public static void allIsDoneByClicking(GameTestHelper h) {
        FormationScene.play(h, "clicks", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(3, 2, 4));
            BlockPos hooks = s.at(new BlockPos(5, 2, 5));
            BlockPos bowl = s.at(new BlockPos(4, 2, 5));
            s.level.setBlockAndUpdate(hooks, CTDBlocks.DRYING_RACK.block().defaultBlockState());
            s.level.setBlockAndUpdate(bowl, CTDBlocks.MORTAR.block().defaultBlockState());
            click(s, p, hooks, CTDHerbs.MOON_DATURA.item().get().ofYears(500));
            check(h, p.getMainHandItem().isEmpty(), "hung");
            wait(s, (DryingRackEntity) s.level.getBlockEntity(hooks));
            click(s, p, hooks, ItemStack.EMPTY);
            ItemStack dry = p.getInventory().items.stream().filter(stack -> stack.is(CTDRemedies.DRIED_HERB.get())).findFirst().orElse(ItemStack.EMPTY).copy();
            check(h, !dry.isEmpty(), "taken dry");
            p.getInventory().clearContent();

            MortarEntity mortar = (MortarEntity) s.level.getBlockEntity(bowl);
            click(s, p, bowl, dry);
            check(h, mortar.remedy().isPresent() && p.getMainHandItem().isEmpty(), "in the bowl");
            click(s, p, bowl, new ItemStack(Items.PAPER));
            check(h, p.getInventory().countItem(Items.PAPER) == 1 && mortar.ground() > 0, "paper takes nothing before it is powder, and does not stop the pestle");
            CompoundTag tag = mortar.saveWithoutMetadata(s.level.registryAccess());
            tag.putInt("Grinds", RemedySettings.GRINDS);
            mortar.loadWithComponents(tag, s.level.registryAccess());
            click(s, p, bowl, new ItemStack(Items.PAPER));
            check(h, p.getInventory().countItem(CTDRemedies.POULTICE.get()) == 2 && p.getInventory().countItem(Items.PAPER) == 0, "two poultices for one paper");
        });
    }
}
