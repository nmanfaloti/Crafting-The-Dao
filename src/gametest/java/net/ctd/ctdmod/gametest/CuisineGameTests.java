package net.ctd.ctdmod.gametest;

import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDCuisine;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.cuisine.CookingPotEntity;
import net.ctd.ctdmod.cuisine.CookingSettings;
import net.ctd.ctdmod.cuisine.Dish;
import net.ctd.ctdmod.cuisine.DishItem;
import net.ctd.ctdmod.cuisine.Doneness;
import net.ctd.ctdmod.cuisine.Feast;
import net.ctd.ctdmod.cuisine.FeastEntity;
import net.ctd.ctdmod.cuisine.Meal;
import net.ctd.ctdmod.cuisine.Quality;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.herb.HerbItem;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.toxicity.ToxicityManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The kitchen: a pot over a fire, dishes, and the feast. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class CuisineGameTests {
    private static final BlockPos FIRE = new BlockPos(5, 2, 5);

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    /** What the dish is made of, its herbs that old. */
    private static List<ItemStack> parts(Dish dish, int years) {
        return dish.ingredients().stream().map(stack -> stack.getItem() instanceof HerbItem herb ? herb.ofYears(years) : stack).toList();
    }

    private static CookingPotEntity pot(FormationScene s) {
        s.level.setBlockAndUpdate(s.at(FIRE), Blocks.CAMPFIRE.defaultBlockState());
        s.level.setBlockAndUpdate(s.at(FIRE.above()), CTDBlocks.COOKING_POT.block().defaultBlockState());
        return (CookingPotEntity) s.level.getBlockEntity(s.at(FIRE.above()));
    }

    /** As if the fire had burnt that long. */
    private static void cook(FormationScene s, CookingPotEntity pot, int ticks) {
        CompoundTag tag = pot.saveWithoutMetadata(s.level.registryAccess());
        tag.putInt("Cooked", ticks);
        pot.loadWithComponents(tag, s.level.registryAccess());
    }

    /** A click on the block, as the game does it. */
    private static void click(FormationScene s, ServerPlayer p, BlockPos at, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        p.gameMode.useItemOn(p, s.level, held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static void fill(FormationScene s, ServerPlayer p, Dish dish, int years) {
        BlockPos at = s.at(FIRE.above());
        click(s, p, at, new ItemStack(Items.WATER_BUCKET));
        parts(dish, years).forEach(part -> click(s, p, at, part.copy()));
        p.getInventory().clearContent();
    }

    private static ItemStack find(ServerPlayer p, net.minecraft.world.item.Item item) {
        return p.getInventory().items.stream().filter(stack -> stack.is(item)).findFirst().orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "empty")
    public static void eachDishIsItsOwn(GameTestHelper h) {
        for (Dish dish : Dish.values()) {
            List<ItemStack> parts = parts(dish, 100);
            List<ItemStack> inside = new ArrayList<>();
            for (ItemStack part : parts) {
                check(h, Dish.of(inside).isEmpty(), dish + " is not done before all is in: " + inside);
                inside.add(part);
                check(h, Dish.isStart(inside), dish + " is the start of something");
            }
            check(h, Dish.of(inside).orElse(null) == dish, dish + " is made of its parts: " + Dish.of(inside));
            check(h, Dish.of(inside.reversed()).orElse(null) == dish, dish + " in any order");
            inside.add(new ItemStack(Items.DIRT));
            check(h, !Dish.isStart(inside), "no dirt in " + dish);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void ageAndMomentMakeTheQuality(GameTestHelper h) {
        check(h, Quality.of(HerbStage.ANCESTRAL, Doneness.PERFECT) == Quality.HEAVENLY, "the best of both");
        check(h, Quality.of(HerbStage.ANCESTRAL, Doneness.LATE) == Quality.REFINED, "late");
        check(h, Quality.of(HerbStage.YOUNG, Doneness.PERFECT) == Quality.GOOD, "young, but on time");
        check(h, Quality.of(HerbStage.YOUNG, Doneness.TENDER) == Quality.BLAND, "young and too soon");
        check(h, Quality.of(HerbStage.ANCESTRAL, Doneness.BURNT) == Quality.BURNT, "burnt is burnt");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aPotIsFilledCookedAndServed(GameTestHelper h) {
        FormationScene.play(h, "pot", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(3, 2, 4));
            CookingPotEntity pot = pot(s);
            BlockPos at = s.at(FIRE.above());
            click(s, p, at, CTDHerbs.GINSENG.item().get().ofYears(1000));
            check(h, pot.inside().isEmpty(), "nothing without water");
            click(s, p, at, new ItemStack(Items.WATER_BUCKET));
            check(h, pot.hasWater() && p.getInventory().countItem(Items.BUCKET) == 1, "water, and the bucket back");
            click(s, p, at, CTDHerbs.GINSENG.item().get().ofYears(1000));
            click(s, p, at, new ItemStack(Items.EGG));
            check(h, pot.inside().size() == 1 && p.getMainHandItem().is(Items.EGG), "an egg does not go with ginseng");
            click(s, p, at, new ItemStack(CTDHerbs.JADE_WHEAT_EAR.get(), 2));
            click(s, p, at, p.getMainHandItem());
            check(h, pot.dish().orElse(null) == Dish.JADE_CONGEE && p.getMainHandItem().isEmpty(), "a congee");

            click(s, p, at, new ItemStack(Items.BOWL, 5));
            check(h, p.getInventory().countItem(CTDCuisine.dish(Dish.JADE_CONGEE)) == 0, "not raw");
            cook(s, pot, CookingSettings.PERFECT);
            for (int i = 0; i < 5; i++) {
                click(s, p, at, p.getMainHandItem());
                cookOn(s, pot);
            }
            ItemStack dish = find(p, CTDCuisine.dish(Dish.JADE_CONGEE));
            check(h, dish.getCount() == CookingSettings.BOWLS && DishItem.quality(dish) == Quality.HEAVENLY, "four bowls, as good as the first one: " + dish);
            check(h, p.getMainHandItem().getCount() == 1 && !pot.hasWater() && pot.inside().isEmpty(), "then nothing is left");
        });
    }

    /** Time goes on after the first bowl. */
    private static void cookOn(FormationScene s, CookingPotEntity pot) {
        if (pot.bowls() > 0) {
            cook(s, pot, CookingSettings.BURNT);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void onlyALitFireCooks(GameTestHelper h) {
        BlockPos lit = new BlockPos(3, 2, 3);
        BlockPos out = new BlockPos(6, 2, 6);
        for (BlockPos fire : List.of(lit, out)) {
            h.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, fire == lit));
            h.setBlock(fire.above(), CTDBlocks.COOKING_POT.block());
            CookingPotEntity pot = h.getBlockEntity(fire.above());
            var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            pot.use(new ItemStack(Items.WATER_BUCKET), p);
            parts(Dish.TEA_EGGS, 500).forEach(part -> pot.use(part.copy(), p));
        }
        h.runAfterDelay(100, () -> {
            CookingPotEntity hot = h.getBlockEntity(lit.above());
            CookingPotEntity cold = h.getBlockEntity(out.above());
            check(h, Math.abs(hot.progress() * CookingSettings.PERFECT - 100) <= 3 && cold.progress() == 0, "cooked: " + hot.progress() + ", " + cold.progress());
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void whatIsRawComesBack(GameTestHelper h) {
        FormationScene.play(h, "back", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(3, 2, 4));
            CookingPotEntity pot = pot(s);
            BlockPos at = s.at(FIRE.above());
            click(s, p, at, new ItemStack(Items.WATER_BUCKET));
            click(s, p, at, CTDHerbs.GINSENG.item().get().ofYears(500));
            click(s, p, at, new ItemStack(CTDHerbs.JADE_WHEAT_EAR.get()));
            p.getInventory().clearContent();
            p.setShiftKeyDown(true);
            click(s, p, at, ItemStack.EMPTY);
            p.setShiftKeyDown(false);
            check(h, pot.inside().size() == 1 && p.getInventory().countItem(CTDHerbs.JADE_WHEAT_EAR.get()) == 1, "the last one first");
            s.level.destroyBlock(at, false);
            List<ItemEntity> fallen = s.level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2), item -> item.getItem().is(CTDHerbs.GINSENG.item().get()));
            check(h, fallen.size() == 1, "the rest falls");
            // All scenes play at the same place
            fallen.forEach(ItemEntity::discard);
        });
    }

    private static List<MobEffectInstance> felt(ServerPlayer p) {
        return List.copyOf(p.getActiveEffects());
    }

    @GameTest(template = "empty")
    public static void aBodyFeelsOneDishAtATime(GameTestHelper h) {
        FormationScene.play(h, "dishes", s -> {
            ServerPlayer p = s.player("p", FormationLevel.ADVANCED, new BlockPos(2, 2, 2));
            for (Dish dish : Dish.values()) {
                ItemStack left = CTDCuisine.dish(dish).of(Quality.REFINED).finishUsingItem(s.level, p);
                check(h, left.is(Items.BOWL), "the bowl stays: " + left);
                check(h, felt(p).size() == 1 && felt(p).getFirst().getDuration() == new Meal(dish, Quality.REFINED).lasts(), dish + " alone is felt: " + felt(p));
            }
            p.removeAllEffects();
            p.addEffect(new MobEffectInstance(CTDMobEffects.ACCUMULATION, 1000, 40));
            CTDCuisine.dish(Dish.TEA_EGGS).of(Quality.GOOD).finishUsingItem(s.level, p);
            CTDCuisine.dish(Dish.GINGER_SOUP).of(Quality.GOOD).finishUsingItem(s.level, p);
            check(h, p.hasEffect(CTDMobEffects.ACCUMULATION) && p.getEffect(CTDMobEffects.ACCUMULATION).getAmplifier() == 40, "a dish does not take a pill away");
            p.removeAllEffects();
            CTDCuisine.dish(Dish.TEA_EGGS).of(Quality.BURNT).finishUsingItem(s.level, p);
            check(h, felt(p).isEmpty(), "burnt does nothing");
        });
    }

    @GameTest(template = "empty")
    public static void theirGoodIsSlow(GameTestHelper h) {
        FormationScene.play(h, "slow", s -> {
            ServerPlayer p = s.player("p", FormationLevel.ADVANCED, new BlockPos(2, 2, 2));
            net.ctd.ctdmod.data.CultivationUtil.setNiveau(p, 20);
            ReserveQi.prendre(p, ReserveQi.max(p));
            float before = ReserveQi.valeur(p);
            for (int i = 0; i < 12; i++) {
                CTDMobEffects.QI_SPRING.get().applyEffectTick(p, CTDMobEffects.toAmplifier(6));
            }
            float share = (ReserveQi.valeur(p) - before) / ReserveQi.max(p);
            check(h, Math.abs(share - 0.06f) < 0.005f, "six percent in a minute: " + share);
            ToxicityManager.add(p, 30);
            float poison = ToxicityManager.get(p).value();
            for (int i = 0; i < 12; i++) {
                CTDMobEffects.CLEANSING.get().applyEffectTick(p, CTDMobEffects.toAmplifier(15));
            }
            check(h, Math.abs(poison - ToxicityManager.get(p).value() - 1.5f) < 0.05f, "a point and a half in a minute");
            p.setTicksFrozen(100);
            CTDMobEffects.INNER_WARMTH.get().applyEffectTick(p, 0);
            check(h, p.getTicksFrozen() == 0, "warm");
        });
    }

    @GameTest(template = "empty")
    public static void aFeastIsShared(GameTestHelper h) {
        FormationScene.play(h, "feast", s -> {
            ServerPlayer first = s.player("first", FormationLevel.NOVICE, new BlockPos(3, 2, 4));
            ServerPlayer second = s.player("second", FormationLevel.NOVICE, new BlockPos(4, 2, 3));
            CookingPotEntity pot = pot(s);
            fill(s, first, Dish.HUNTER_STEW, 1000);
            cook(s, pot, CookingSettings.PERFECT);
            click(s, first, s.at(FIRE.above()), CTDBlocks.FEAST.stack());
            ItemStack table = find(first, CTDBlocks.FEAST.block().asItem()).copy();
            Feast feast = table.get(CTDDataComponents.FEAST.get());
            check(h, feast != null && feast.servings() == CookingSettings.FEAST && feast.meal().equals(new Meal(Dish.HUNTER_STEW, Quality.HEAVENLY)) && !pot.hasWater(), "the whole pot on the table: " + feast);

            BlockPos floor = s.at(new BlockPos(2, 1, 2));
            first.getInventory().clearContent();
            click(s, first, floor, table);
            BlockPos at = floor.above();
            check(h, s.level.getBlockEntity(at) instanceof FeastEntity set && set.feast().isPresent(), "set down with what is on it");
            first.getInventory().clearContent();
            click(s, first, at, ItemStack.EMPTY);
            click(s, first, at, ItemStack.EMPTY);
            FeastEntity set = (FeastEntity) s.level.getBlockEntity(at);
            check(h, set.feast().orElseThrow().servings() == CookingSettings.FEAST - 1, "one serving each");
            int alone = felt(first).getFirst().getDuration();
            click(s, second, at, ItemStack.EMPTY);
            int together = felt(second).getFirst().getDuration();
            check(h, together > alone && felt(first).getFirst().getDuration() == together, "longer together, for both: " + alone + ", " + together);

            s.level.destroyBlock(at, true);
            ItemEntity fallen = s.level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2), item -> item.getItem().is(CTDBlocks.FEAST.block().asItem())).getFirst();
            ItemStack kept = fallen.getItem();
            fallen.discard();
            check(h, kept.get(CTDDataComponents.FEAST.get()).guests().size() == 2, "moved, it remembers who ate");
        });
    }

    @GameTest(template = "empty")
    public static void theKitchenIsCrafted(GameTestHelper h) {
        ItemStack none = ItemStack.EMPTY;
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        ItemStack wood = new ItemStack(Items.OAK_PLANKS);
        ItemStack carpet = new ItemStack(Items.RED_CARPET);
        ItemStack stick = new ItemStack(Items.STICK);
        crafts(h, CTDBlocks.COOKING_POT.stack(), List.of(none, copper, none, copper, new ItemStack(Items.CAULDRON), copper, none, none, none));
        crafts(h, CTDBlocks.FEAST.stack(), List.of(carpet, carpet, carpet, wood, wood, wood, stick, none, stick));
        h.succeed();
    }

    private static void crafts(GameTestHelper h, ItemStack wanted, List<ItemStack> grid) {
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var made = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel());
        check(h, made.isPresent() && made.get().value().assemble(input, h.getLevel().registryAccess()).is(wanted.getItem()), wanted + " is made: " + made);
    }
}
