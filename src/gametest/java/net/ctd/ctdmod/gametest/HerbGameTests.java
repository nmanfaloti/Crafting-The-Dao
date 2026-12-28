package net.ctd.ctdmod.gametest;

import java.util.List;
import java.util.Optional;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.herb.AgedHerbIngredient;
import net.ctd.ctdmod.herb.BoxedHerbs;
import net.ctd.ctdmod.herb.Constitution;
import net.ctd.ctdmod.herb.Constitutions;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.herb.HerbItem;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.herb.JadeWheat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The spirit herbs: how they grow, are cut, age and are kept, and what the rare ones do to a body. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class HerbGameTests {
    private static final BlockPos PLANT = new BlockPos(4, 3, 4);
    /** Far more random ticks than any herb needs. */
    private static final int LONG = 3000;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    // GROWING

    private static void sow(GameTestHelper h, CTDHerbs.Herb herb, Block soil) {
        h.setBlock(PLANT.below(), soil);
        h.setBlock(PLANT, herb.plant().get());
    }

    /** Its years after a long time. */
    private static int grow(GameTestHelper h) {
        BlockPos pos = h.absolutePos(PLANT);
        RandomSource random = RandomSource.create(7);
        for (int i = 0; i < LONG && h.getLevel().getBlockState(pos).isRandomlyTicking(); i++) {
            h.getLevel().getBlockState(pos).randomTick(h.getLevel(), pos, random);
        }
        return HerbBlock.years(h.getLevel().getBlockState(pos));
    }

    @GameTest(template = "empty")
    public static void anHerbGrowsOnceItsNeedIsMet(GameTestHelper h) {
        sow(h, CTDHerbs.SPIRIT_DEW_GRASS, Blocks.CLAY);
        check(h, grow(h) == 0, "dew grass waits for water");
        h.setBlock(PLANT.below().east(3), Blocks.WATER);
        check(h, grow(h) == HerbAge.OLDEST, "then becomes ancestral");
        check(h, h.getBlockState(PLANT).getLightEmission(h.getLevel(), h.absolutePos(PLANT)) > 0, "and glows");
        sow(h, CTDHerbs.PRIMORDIAL_BLOOD_GINGER, Blocks.NETHERRACK);
        check(h, grow(h) == HerbAge.OLDEST, "blood ginger needs nothing but its soil");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void eachHerbHasItsSoil(GameTestHelper h) {
        for (CTDHerbs.Herb herb : CTDHerbs.all()) {
            HerbBlock plant = herb.plant().get();
            BlockPos pos = h.absolutePos(PLANT);
            h.setBlock(PLANT.below(), Blocks.OAK_PLANKS);
            check(h, !plant.defaultBlockState().canSurvive(h.getLevel(), pos), herb.item() + " on planks");
            check(h, h.getLevel().registryAccess().registryOrThrow(Registries.BLOCK).getTag(plant.soils()).filter(soils -> soils.size() > 0).isPresent(),
                    herb.item() + " has soils");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theManualIsMadeOfABookAndSeeds(GameTestHelper h) {
        var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(new ItemStack(net.minecraft.world.item.Items.BOOK), new ItemStack(net.minecraft.world.item.Items.WHEAT_SEEDS)));
        var made = h.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, h.getLevel());
        check(h, made.isPresent() && made.get().value().assemble(input, h.getLevel().registryAccess()).is(net.ctd.ctdmod.core.definition.CTDItems.HERBALIST_MANUAL.asItem()), "a manual: " + made);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyHerbGrowsWild(GameTestHelper h) {
        for (CTDHerbs.Herb herb : CTDHerbs.wild()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "wild_" + herb.plant().getId().getPath());
            var features = h.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
            var feature = features.get(ResourceKey.create(Registries.CONFIGURED_FEATURE, id));
            check(h, feature != null, "no " + id);
            check(h, h.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE).containsKey(id), id + " is never placed");
            sow(h, herb, soil(herb));
            h.setBlock(PLANT, Blocks.AIR);
            h.setBlock(PLANT.below().east(3), Blocks.WATER);
            check(h, feature.place(h.getLevel(), h.getLevel().getChunkSource().getGenerator(), RandomSource.create(3), h.absolutePos(PLANT)), id + " grows");
            BlockState wild = h.getBlockState(PLANT);
            check(h, wild.is(herb.plant().get()) && HerbBlock.years(wild) >= HerbAge.CENTURY, id + " can be picked: " + wild);
        }
        h.succeed();
    }

    private static Block soil(CTDHerbs.Herb herb) {
        return herb == CTDHerbs.PRIMORDIAL_BLOOD_GINGER ? Blocks.NETHERRACK : herb == CTDHerbs.ICE_SOUL_FLOWER ? Blocks.SNOW_BLOCK : Blocks.DIRT;
    }

    // CUTTING

    private static List<ItemStack> cut(GameTestHelper h, CTDHerbs.Herb herb, int years, ItemStack tool) {
        return Block.getDrops(herb.plant().get().aged(years), h.getLevel(), h.absolutePos(PLANT), null, null, tool);
    }

    private static Optional<HerbAge> picked(List<ItemStack> drops) {
        return drops.stream().filter(drop -> drop.getItem() instanceof HerbItem).findFirst().map(HerbAge::of);
    }

    private static int seeds(List<ItemStack> drops, CTDHerbs.Herb herb) {
        return drops.stream().filter(drop -> drop.is(herb.seeds().get())).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "empty")
    public static void onlyJadeKeepsAnHerbPure(GameTestHelper h) {
        ItemStack jade = CTDHerbs.JADE_SHEARS.stack();
        check(h, picked(cut(h, CTDHerbs.GINSENG, 500, jade)).filter(age -> age.pure() && age.years() == 500).isPresent(), "jade keeps it pure");
        for (ItemStack tool : List.of(ItemStack.EMPTY, new ItemStack(Items.IRON_SWORD), new ItemStack(Items.SHEARS))) {
            check(h, picked(cut(h, CTDHerbs.GINSENG, 500, tool)).filter(age -> !age.pure()).isPresent(), tool + " soils it");
        }
        List<ItemStack> sprout = cut(h, CTDHerbs.GINSENG, 0, jade);
        check(h, picked(sprout).isEmpty() && seeds(sprout, CTDHerbs.GINSENG) == 1, "a sprout only gives its seed back");
        boolean second = false;
        for (int i = 0; i < 100; i++) {
            second |= seeds(cut(h, CTDHerbs.GINSENG, 100, jade), CTDHerbs.GINSENG) == 2;
            check(h, seeds(cut(h, CTDHerbs.ICE_SOUL_FLOWER, 1000, jade), CTDHerbs.ICE_SOUL_FLOWER) == 1, "a rare herb gives one seed");
        }
        check(h, second, "a common herb may give two");
        h.succeed();
    }

    // AGING

    @GameTest(template = "empty")
    public static void aPickedHerbAgesAndABoxKeepsIt(GameTestHelper h) {
        HerbAge picked = HerbAge.picked(1000, true, 10);
        check(h, picked.on(11).years() == 1000 && picked.on(12).years() == 900, "a day of rest, then a century each day");
        check(h, picked.on(12).on(14).equals(picked.on(14)) && picked.on(14).years() == 700, "however often it is looked at");
        check(h, picked.on(500).years() == HerbAge.CENTURY, "never less than a century");

        ItemStack herbs = CTDHerbs.GINSENG.item().stack(10);
        HerbAge.set(herbs, picked);
        BoxedHerbs box = BoxedHerbs.EMPTY.insert(herbs, 12).box();
        check(h, box.count() == 10 && HerbAge.of(box.herbs().getFirst()).equals(HerbAge.kept(900, true)), "stored with the age of that day");
        BoxedHerbs.Removed removed = box.removeLast(400);
        check(h, removed.box().isEmpty() && HerbAge.of(removed.taken()).equals(HerbAge.picked(900, true, 400)), "it ages again once out");
        check(h, BoxedHerbs.EMPTY.insert(new ItemStack(Items.WHEAT), 1).amount() == 0, "nothing but herbs");
        BoxedHerbs full = BoxedHerbs.EMPTY;
        for (int i = 0; i < 5; i++) {
            full = full.insert(CTDHerbs.GINSENG.item().stack(16), 1).box();
        }
        check(h, full.count() == BoxedHerbs.CAPACITY, "no more than it holds: " + full.count());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aRecipeLooksAtTheAge(GameTestHelper h) {
        HerbItem ginseng = CTDHerbs.GINSENG.item().get();
        AgedHerbIngredient mature = new AgedHerbIngredient(ginseng, HerbStage.MATURE.years());
        check(h, mature.test(ginseng.ofYears(500)) && mature.test(ginseng.ofYears(1000)), "old enough");
        check(h, !mature.test(ginseng.ofYears(400)) && !mature.test(CTDHerbs.ICE_SOUL_FLOWER.item().get().ofYears(1000)), "too young, or another");
        check(h, mature.getItems().allMatch(mature::test), "what the recipe shows would do");
        h.succeed();
    }

    // BODIES

    private static void eat(ServerPlayer player, ItemStack herb) {
        herb.getItem().finishUsingItem(herb, player.level(), player);
    }

    @GameTest(template = "empty")
    public static void aRareHerbChangesABodyOnce(GameTestHelper h) {
        FormationScene.play(h, "herb", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            HerbItem flower = CTDHerbs.ICE_SOUL_FLOWER.item().get();
            ItemStack soiled = flower.ofYears(1000);
            HerbAge.set(soiled, HerbAge.kept(1000, false));
            for (ItemStack refused : List.of(flower.ofYears(900), soiled, CTDHerbs.GINSENG.item().get().ofYears(1000))) {
                eat(p, refused);
                check(h, refused.getCount() == 1 && Constitutions.of(p).isEmpty(), "refused: " + HerbAge.of(refused));
            }
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            ItemStack good = flower.ofYears(1000);
            eat(p, good);
            check(h, good.isEmpty() && Constitutions.has(p, Constitution.PURE_HEART), "a Pure Heart");
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200));
            check(h, !p.hasEffect(MobEffects.POISON) && !p.hasEffect(MobEffects.WEAKNESS) && p.hasEffect(MobEffects.MOVEMENT_SPEED), "no poison nor weakness");
            check(h, Constitutions.toxicityFactor(p) < 1, "pills are less toxic");
            check(h, flower.refusal(p, flower.ofYears(1000)).isPresent(), "not twice");

            DamageSource blow = p.damageSources().generic();
            DamageSource bolt = p.damageSources().lightningBolt();
            check(h, lost(p, bolt) > 0, "lightning hurts");
            eat(p, CTDHerbs.THUNDER_ESSENCE_FRUIT.item().get().ofYears(1000));
            check(h, lost(p, bolt) == 0, "not any more");
            DamageSource cactus = p.damageSources().cactus();
            float before = lost(p, cactus);
            eat(p, CTDHerbs.PRIMORDIAL_BLOOD_GINGER.item().get().ofYears(1000));
            check(h, lost(p, cactus) < before, "less physical damage than " + before);
            check(h, lost(p, blow) > 0 && Constitutions.of(p).size() == Constitution.values().length, "all three at once");
            Constitutions.clear(p);
        });
    }

    private static float lost(ServerPlayer player, DamageSource source) {
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        player.hurt(source, 5);
        return player.getMaxHealth() - player.getHealth();
    }

    // JADE WHEAT

    @GameTest(template = "empty")
    public static void ripeWheatTurnsToJadeInASpring(GameTestHelper h) {
        FormationScene.play(h, "jade", s -> {
            BlockPos core = new BlockPos(4, 2, 4);
            BlockPos wheat = s.at(new BlockPos(6, 2, 4));
            s.level.setBlockAndUpdate(wheat.below(), Blocks.FARMLAND.defaultBlockState());
            BlockState ripe = ((CropBlock) Blocks.WHEAT).getStateForAge(CropBlock.MAX_AGE);
            s.level.setBlockAndUpdate(wheat, ripe);
            check(h, !JadeWheat.mutate(s.level, wheat), "not without a spring");
            s.run(s.player("p", FormationLevel.ADVANCED, new BlockPos(2, 2, 2)), FormationScene.formation("eternal_spring"), core, 5);
            s.level.setBlockAndUpdate(wheat, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
            check(h, !JadeWheat.mutate(s.level, wheat), "not before it is ripe");
            s.level.setBlockAndUpdate(wheat, ripe);
            boolean turned = JadeWheat.mutate(s.level, wheat);
            boolean jade = s.level.getBlockState(wheat).is(CTDHerbs.JADE_WHEAT.get());
            s.level.removeBlock(wheat, false);
            check(h, turned && jade, "ripe wheat turns to jade");
        });
    }
}
