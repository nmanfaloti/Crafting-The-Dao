package net.ctd.ctdmod.gametest;

import java.util.Arrays;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDInsects;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.herb.Constitution;
import net.ctd.ctdmod.herb.Constitutions;
import net.ctd.ctdmod.herb.HerbNeed;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.insect.InsectJarEntity;
import net.ctd.ctdmod.insect.InsectKind;
import net.ctd.ctdmod.insect.InsectSettings;
import net.ctd.ctdmod.insect.JarredInsect;
import net.ctd.ctdmod.insect.Venom;
import net.ctd.ctdmod.insect.VenomCoating;
import net.ctd.ctdmod.insect.VenomItem;
import net.ctd.ctdmod.insect.VenomousInsect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The venomous insects: caught, fed and milked, and what their venom does on a weapon. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class InsectGameTests {
    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    @GameTest(template = "empty")
    public static void anInsectIsCaughtAndStaysInItsJar(GameTestHelper h) {
        FormationScene.play(h, "jar", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            VenomousInsect insect = s.mob(CTDInsects.type(InsectKind.BLACK_SCORPION), new BlockPos(3, 2, 3));
            insect.setStage(HerbStage.MATURE);
            p.setItemInHand(InteractionHand.MAIN_HAND, CTDBlocks.INSECT_JAR.stack());
            p.getMainHandItem().interactLivingEntity(p, insect, InteractionHand.MAIN_HAND);
            ItemStack full = p.getInventory().items.stream().filter(stack -> stack.has(CTDDataComponents.JARRED_INSECT.get())).findFirst().orElse(ItemStack.EMPTY);
            JarredInsect caught = full.get(CTDDataComponents.JARRED_INSECT.get());
            check(h, insect.isRemoved() && caught != null && caught.kind() == InsectKind.BLACK_SCORPION && caught.stage() == HerbStage.MATURE, "caught as it was: " + caught);
            check(h, p.getInventory().countItem(CTDBlocks.INSECT_JAR.asItem()) == 1, "one jar for one insect");

            BlockPos at = s.at(new BlockPos(5, 2, 5));
            s.level.setBlockAndUpdate(at, CTDBlocks.INSECT_JAR.block().defaultBlockState());
            InsectJarEntity jar = (InsectJarEntity) s.level.getBlockEntity(at);
            jar.applyComponentsFromItemStack(full);
            check(h, jar.insect().filter(caught::equals).isPresent(), "placed with it");
            ItemStack broken = Block.getDrops(jar.getBlockState(), s.level, at, jar).getFirst();
            s.level.removeBlock(at, false);
            check(h, caught.equals(broken.get(CTDDataComponents.JARRED_INSECT.get())), "broken with it: " + broken.getComponents());
        });
    }

    @GameTest(template = "empty")
    public static void aMealGivesOneDoseOfVenom(GameTestHelper h) {
        FormationScene.play(h, "meal", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            BlockPos at = s.at(new BlockPos(5, 2, 5));
            s.level.setBlockAndUpdate(at, CTDBlocks.INSECT_JAR.block().defaultBlockState());
            InsectJarEntity jar = (InsectJarEntity) s.level.getBlockEntity(at);
            ItemStack full = CTDBlocks.INSECT_JAR.stack();
            full.set(CTDDataComponents.JARRED_INSECT.get(), JarredInsect.caught(InsectKind.ICE_SILKWORM, HerbStage.YOUNG));
            jar.applyComponentsFromItemStack(full);

            ItemStack bottles = new ItemStack(Items.GLASS_BOTTLE, 2);
            jar.use(bottles, p);
            check(h, bottles.getCount() == 2, "nothing from a hungry one");
            check(h, InsectJarEntity.meal(CTDHerbs.GINSENG.item().get().ofYears(1000)) == 0, "it only eats poison");
            ItemStack meal = CTDHerbs.BLACK_ACONITE.item().get().ofYears(1000);
            meal.setCount(2);
            jar.use(meal, p);
            jar.use(meal, p);
            check(h, meal.getCount() == 1, "one meal at a time");
            check(h, jar.insect().orElseThrow().stage() == HerbStage.MATURE, "an ancestral herb makes it grow at once");
            jar.use(bottles, p);
            check(h, bottles.getCount() == 2, "not before it has digested");
            long now = s.level.getGameTime();
            check(h, !jar.insect().get().isReady(now + InsectSettings.DIGESTION - 1) && jar.insect().get().isReady(now + InsectSettings.DIGESTION), "five minutes");
            s.level.removeBlock(at, false);

            JarredInsect fed = JarredInsect.caught(InsectKind.ICE_SILKWORM, HerbStage.YOUNG);
            for (int i = 0; i < 40; i++) {
                fed = fed.fed(InsectJarEntity.meal(CTDHerbs.TOXIC_SLUDGE.stack()), 0);
            }
            check(h, fed.stage() == HerbStage.ANCESTRAL && fed.milked().isHungry(), "even sludge does in the end");
        });
    }

    @GameTest(template = "empty")
    public static void venomLastsTwentyBlows(GameTestHelper h) {
        FormationScene.play(h, "venom", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            p.setItemInHand(InteractionHand.MAIN_HAND, sword);
            p.setItemInHand(InteractionHand.OFF_HAND, CTDInsects.VENOM.get().of(new Venom(InsectKind.ICE_SILKWORM, HerbStage.ANCESTRAL)));
            p.gameMode.useItem(p, s.level, p.getOffhandItem(), InteractionHand.OFF_HAND);
            check(h, p.getInventory().countItem(Items.GLASS_BOTTLE) == 1 && !(p.getOffhandItem().getItem() instanceof VenomItem), "the vial is emptied");
            Husk husk = s.mob(EntityType.HUSK, new BlockPos(3, 2, 3));
            for (int i = 0; i < InsectSettings.BLOWS; i++) {
                check(h, sword.has(CTDDataComponents.VENOM_COATING.get()), "still coated at blow " + i);
                husk.setHealth(husk.getMaxHealth());
                husk.invulnerableTime = 0;
                husk.hurt(p.damageSources().playerAttack(p), 2);
            }
            check(h, husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the cold slows");
            check(h, !sword.has(CTDDataComponents.VENOM_COATING.get()), "then dry");
            check(h, !VenomCoating.canCoat(new ItemStack(Items.BOW)) && !VenomCoating.canCoat(new ItemStack(Items.BREAD)) && VenomCoating.canCoat(new ItemStack(Items.IRON_AXE)), "blades only");

            ServerPlayer pure = s.player("q", FormationLevel.NOVICE, new BlockPos(4, 2, 4));
            Venom gnawing = new Venom(InsectKind.BLACK_SCORPION, HerbStage.YOUNG);
            gnawing.strike(pure, p);
            check(h, pure.hasEffect(MobEffects.POISON), "poisoned");
            pure.removeAllEffects();
            Constitutions.give(pure, Constitution.PURE_HEART);
            Arrays.stream(InsectKind.values()).forEach(kind -> new Venom(kind, HerbStage.ANCESTRAL).strike(pure, p));
            check(h, pure.getActiveEffects().isEmpty(), "a Pure Heart refuses all venoms");
            Constitutions.clear(pure);
        });
    }

    @GameTest(template = "empty")
    public static void insectsComeOutInTheirBiomes(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        Map.of(InsectKind.AZURE_CENTIPEDE, Biomes.JUNGLE, InsectKind.BLACK_SCORPION, Biomes.DESERT, InsectKind.ICE_SILKWORM, Biomes.SNOWY_PLAINS)
                .forEach((kind, biome) -> check(h, biomes.getOrThrow(biome).getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
                        .anyMatch(spawner -> spawner.type == CTDInsects.type(kind)), kind + " comes out in " + biome));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void poisonHerbsHurtBareHands(GameTestHelper h) {
        FormationScene.play(h, "thorn", s -> {
            BlockPos at = s.at(new BlockPos(5, 2, 5));
            s.level.setBlockAndUpdate(at.below(), Blocks.DIRT.defaultBlockState());
            s.level.setBlockAndUpdate(at, CTDHerbs.HEARTBREAK_GRASS.plant().get().aged(500));
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            p.setItemInHand(InteractionHand.MAIN_HAND, CTDHerbs.JADE_SHEARS.stack());
            var state = s.level.getBlockState(at);
            state.getBlock().playerWillDestroy(s.level, at, state, p);
            check(h, !p.hasEffect(MobEffects.POISON), "jade protects");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            state.getBlock().playerWillDestroy(s.level, at, state, p);
            check(h, p.hasEffect(MobEffects.POISON), "bare hands do not");
            s.level.removeBlock(at, false);

            long hour = s.level.getDayTime();
            s.level.setDayTime(6000);
            boolean noon = HerbNeed.MOON.isMet(s.level, s.at(new BlockPos(2, 4, 2)));
            s.level.setDayTime(18000);
            boolean midnight = HerbNeed.MOON.isMet(s.level, s.at(new BlockPos(2, 4, 2)));
            s.level.setDayTime(hour);
            check(h, !noon && midnight, "a moon herb grows at night: " + noon + " " + midnight);
        });
    }

    /** By a true click: the game clears the hand once its stack is used up. */
    @GameTest(template = "empty")
    public static void theLastJarAndTheLastVialAreNotLost(GameTestHelper h) {
        FormationScene.play(h, "last", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            VenomousInsect insect = s.mob(CTDInsects.type(InsectKind.BLACK_SCORPION), new BlockPos(3, 2, 3));
            p.setItemInHand(InteractionHand.MAIN_HAND, CTDBlocks.INSECT_JAR.stack());
            p.interactOn(insect, InteractionHand.MAIN_HAND);
            check(h, insect.isRemoved() && p.getInventory().items.stream().filter(stack -> stack.has(CTDDataComponents.JARRED_INSECT.get())).count() == 1, "the only jar holds the insect");

            p.getInventory().clearContent();
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_SWORD));
            p.setItemInHand(InteractionHand.MAIN_HAND, CTDInsects.VENOM.get().of(Venom.DEFAULT));
            p.gameMode.useItem(p, s.level, p.getMainHandItem(), InteractionHand.MAIN_HAND);
            check(h, p.getOffhandItem().has(CTDDataComponents.VENOM_COATING.get()) && p.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "the last vial leaves its bottle");
        });
    }
}
