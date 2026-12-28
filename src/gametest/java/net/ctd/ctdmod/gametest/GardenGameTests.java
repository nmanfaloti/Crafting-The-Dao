package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDGarden;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.garden.Crossing;
import net.ctd.ctdmod.garden.Garden;
import net.ctd.ctdmod.garden.Neighbours;
import net.ctd.ctdmod.garden.SpiritBee;
import net.ctd.ctdmod.garden.SpiritHiveEntity;
import net.ctd.ctdmod.garden.SpiritSoilBlock;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.remedy.Remedy;
import net.ctd.ctdmod.remedy.RemedyKind;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The living garden: spirit soil, neighbours, crossings, spirit bees and their honey. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class GardenGameTests {
    private static final BlockPos SOIL = new BlockPos(4, 2, 4);

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static BlockState soil(int qi) {
        return CTDBlocks.SPIRIT_SOIL.block().defaultBlockState().setValue(SpiritSoilBlock.QI, qi);
    }

    private static int qi(GameTestHelper h) {
        return h.getBlockState(SOIL).getValue(SpiritSoilBlock.QI);
    }

    /** A real right click, on the server. */
    private static void click(FormationScene s, ServerPlayer p, BlockPos at, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        p.gameMode.useItemOn(p, s.level, held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
    }

    @GameTest(template = "empty")
    public static void crystalsFillTheSoil(GameTestHelper h) {
        FormationScene.play(h, "soil", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            BlockPos at = s.at(new BlockPos(4, 1, 4));
            s.level.setBlockAndUpdate(at, soil(0));
            click(s, p, at, CTDItems.SPIRIT_CRYSTAL.stack(2));
            check(h, s.level.getBlockState(at).getValue(SpiritSoilBlock.QI) == 1 && p.getMainHandItem().getCount() == 1, "a crystal gives a point");
            click(s, p, at, CTDItems.SPIRIT_CRYSTAL.get().ofGrade(ItemGrade.DIVINE));
            check(h, s.level.getBlockState(at).getValue(SpiritSoilBlock.QI) == 3 && p.getMainHandItem().isEmpty(), "a divine one fills it");
            click(s, p, at, CTDItems.SPIRIT_CRYSTAL.stack(1));
            check(h, s.level.getBlockState(at).getValue(SpiritSoilBlock.QI) == 3, "never more");
            s.level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
        });
    }

    @GameTest(template = "empty")
    public static void aVeinFillsTheSoil(GameTestHelper h) {
        h.setBlock(SOIL, soil(0));
        BlockPos at = h.absolutePos(SOIL);
        RandomSource random = RandomSource.create(5);
        for (int i = 0; i < 100; i++) {
            h.getLevel().getBlockState(at).randomTick(h.getLevel(), at, random);
        }
        check(h, qi(h) == 0, "nothing without a vein");
        h.setBlock(SOIL.offset(3, 0, 0), net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spirit_vein")));
        for (int i = 0; i < 100 && h.getLevel().getBlockState(at).isRandomlyTicking(); i++) {
            h.getLevel().getBlockState(at).randomTick(h.getLevel(), at, random);
        }
        check(h, qi(h) == 3, "a vein fills it: " + qi(h));
        h.setBlock(SOIL.offset(3, 0, 0), Blocks.AIR);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void herbsDrinkTheQiOfTheSoil(GameTestHelper h) {
        h.setBlock(SOIL, soil(3));
        BlockPos herb = h.absolutePos(SOIL.above());
        check(h, Garden.speed(h.getLevel(), herb, ForgeElement.EARTH) == 2, "twice as fast");
        h.setBlock(SOIL.above(3), Blocks.GLOWSTONE);
        h.setBlock(SOIL.above(), CTDHerbs.GINSENG.plant().get());
        h.runAfterDelay(20, () -> drunk(h, herb));
    }

    private static void drunk(GameTestHelper h, BlockPos herb) {
        RandomSource random = RandomSource.create(5);
        for (int i = 0; i < 3000 && h.getLevel().getBlockState(herb).isRandomlyTicking(); i++) {
            h.getLevel().getBlockState(herb).randomTick(h.getLevel(), herb, random);
        }
        check(h, qi(h) == 0 && Garden.speed(h.getLevel(), herb, ForgeElement.EARTH) == 1, "it is all drunk: " + qi(h) + h.getBlockState(SOIL.above()));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void neighboursHelpOrHarm(GameTestHelper h) {
        h.setBlock(SOIL, Blocks.DIRT);
        BlockPos herb = h.absolutePos(SOIL.above());
        h.setBlock(SOIL.above().east(), CTDHerbs.MILLENNIAL_GINGER.plant().get().aged(0));
        check(h, Neighbours.of(h.getLevel(), herb, ForgeElement.EARTH).equals(new Neighbours(0, 0)), "a sprout does nothing");
        h.getLevel().setBlock(h.absolutePos(SOIL.above().east()), CTDHerbs.MILLENNIAL_GINGER.plant().get().aged(500), Block.UPDATE_CLIENTS);
        h.getLevel().setBlock(h.absolutePos(SOIL.above().west()), CTDHerbs.SHADOW_MUSHROOM.plant().get().aged(500), Block.UPDATE_CLIENTS);
        check(h, Neighbours.of(h.getLevel(), herb, ForgeElement.EARTH).equals(new Neighbours(1, 1)), "fire feeds earth, wood chokes it");
        h.getLevel().setBlock(h.absolutePos(SOIL.above().west()), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        check(h, Garden.speed(h.getLevel(), herb, ForgeElement.EARTH) > 1 && Garden.speed(h.getLevel(), herb, ForgeElement.METAL) < 1, "faster, slower");
        h.succeed();
    }

    /** Two herbs, one block apart, and free soil between them. */
    private static void couple(GameTestHelper h, CTDHerbs.Herb one, CTDHerbs.Herb other, int years, int qi) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                h.setBlock(SOIL.offset(x, 1, z), Blocks.AIR);
                h.setBlock(SOIL.offset(x, 0, z), soil(qi));
            }
        }
        h.getLevel().setBlock(h.absolutePos(SOIL.offset(-1, 1, 0)), one.plant().get().aged(years), Block.UPDATE_CLIENTS);
        h.getLevel().setBlock(h.absolutePos(SOIL.offset(1, 1, 0)), other.plant().get().aged(years), Block.UPDATE_CLIENTS);
    }

    private static boolean cross(GameTestHelper h) {
        BlockState pollen = h.getBlockState(SOIL.offset(-1, 1, 0));
        RandomSource random = RandomSource.create(11);
        for (int i = 0; i < 60; i++) {
            if (Crossing.pollinate(h.getLevel(), h.absolutePos(SOIL.offset(1, 1, 0)), pollen, random)) {
                return true;
            }
        }
        return false;
    }

    @GameTest(template = "empty")
    public static void herbsCross(GameTestHelper h) {
        for (Crossing crossing : Crossing.ALL) {
            couple(h, crossing.one(), crossing.other(), 500, 2);
            check(h, cross(h), "they cross: " + crossing.child().plant().getId());
            boolean born = BlockPos.betweenClosedStream(SOIL.offset(-1, 1, -1), SOIL.offset(1, 1, 1)).anyMatch(at -> h.getBlockState(at).is(crossing.child().plant().get()) && HerbBlock.years(h.getBlockState(at)) == 0);
            check(h, born, "a sprout of " + crossing.child().plant().getId());
            couple(h, crossing.other(), crossing.one(), 500, 1);
            check(h, cross(h), "either way");
            couple(h, crossing.one(), crossing.other(), 400, 3);
            check(h, !cross(h), "not while young");
            couple(h, crossing.one(), crossing.other(), 1000, 0);
            check(h, !cross(h), "not without Qi");
        }
        couple(h, CTDHerbs.GINSENG, CTDHerbs.SPIRIT_DEW_GRASS, 1000, 3);
        check(h, !cross(h), "not just any two");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void aBeeCarriesThePollen(GameTestHelper h) {
        couple(h, CTDHerbs.GINSENG, CTDHerbs.MILLENNIAL_GINGER, 1000, 3);
        SpiritBee bee = h.spawn(CTDGarden.SPIRIT_BEE.get(), SOIL.offset(-1, 2, 0));
        CompoundTag tag = bee.saveWithoutId(new CompoundTag());
        tag.putBoolean("HasNectar", true);
        bee.load(tag);
        bee.setSavedFlowerPos(h.absolutePos(SOIL.offset(-1, 1, 0)));
        Vec3 there = Vec3.atBottomCenterOf(h.absolutePos(SOIL.offset(1, 1, 0)));
        h.succeedWhen(() -> {
            h.assertTrue(bee.delivered(), "it brings it");
            h.assertTrue(bee.position().distanceTo(there) < 3, "to the other herb: " + bee.position().distanceTo(there));
            bee.discard();
        });
    }

    @GameTest(template = "empty")
    public static void beesAwakenInTheHive(GameTestHelper h) {
        FormationScene.play(h, "hive", s -> {
            BlockPos at = s.at(new BlockPos(4, 2, 4));
            s.level.setBlockAndUpdate(at, CTDBlocks.SPIRIT_HIVE.block().defaultBlockState());
            SpiritHiveEntity hive = (SpiritHiveEntity) s.level.getBlockEntity(at);
            Bee bee = s.mob(EntityType.BEE, new BlockPos(4, 3, 4));
            hive.addOccupant(bee);
            check(h, bee.isRemoved() && hive.getOccupantCount() == 1, "it went in");
            CompoundTag saved = hive.saveWithFullMetadata(s.level.registryAccess());
            check(h, net.minecraft.world.level.block.entity.BlockEntity.loadStatic(at, s.level.getBlockState(at), saved, s.level.registryAccess()) instanceof SpiritHiveEntity again && again.getOccupantCount() == 1, "kept when the world is saved");
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            click(s, p, at, new ItemStack(Items.GLASS_BOTTLE));
            check(h, p.getMainHandItem().is(Items.GLASS_BOTTLE), "no honey yet");
            s.level.setBlockAndUpdate(at, s.level.getBlockState(at).setValue(BeehiveBlock.HONEY_LEVEL, 5));
            click(s, p, at, new ItemStack(Items.GLASS_BOTTLE));
            check(h, p.getMainHandItem().is(CTDGarden.SPIRIT_HONEY.get()) && s.level.getBlockState(at).getValue(BeehiveBlock.HONEY_LEVEL) == 0, "spirit honey: " + p.getMainHandItem());
            var out = s.level.getEntitiesOfClass(SpiritBee.class, new AABB(at).inflate(4));
            check(h, out.size() == 1, "a spirit bee comes out: " + out);
            out.forEach(SpiritBee::discard);
            s.level.removeBlock(at, false);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void beesFindTheHiveByThemselves(GameTestHelper h) {
        h.setBlock(SOIL.above(), CTDBlocks.SPIRIT_HIVE.block());
        Bee bee = h.spawn(EntityType.BEE, SOIL.offset(-1, 1, -2));
        CompoundTag tag = bee.saveWithoutId(new CompoundTag());
        tag.putBoolean("HasNectar", true);
        bee.load(tag);
        SpiritHiveEntity hive = h.getBlockEntity(SOIL.above());
        h.succeedWhen(() -> h.assertTrue(hive.getOccupantCount() == 1, "it sleeps in the hive"));
    }

    @GameTest(template = "empty")
    public static void honeyAndNewRemedies(GameTestHelper h) {
        FormationScene.play(h, "honey", s -> {
            ServerPlayer p = s.player("p", FormationLevel.ADVANCED, new BlockPos(2, 2, 2));
            net.ctd.ctdmod.data.CultivationUtil.setNiveau(p, 20);
            ReserveQi.prendre(p, ReserveQi.max(p));
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            ItemStack left = CTDGarden.SPIRIT_HONEY.stack(1).finishUsingItem(s.level, p);
            check(h, left.is(Items.GLASS_BOTTLE) && !p.hasEffect(MobEffects.POISON) && Math.abs(ReserveQi.valeur(p) - ReserveQi.max(p) / 4) < 1, "honey: " + ReserveQi.valeur(p));
            left = CTDGarden.SPIRIT_HONEY.stack(3).finishUsingItem(s.level, p);
            check(h, left.getCount() == 2 && p.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "the bottle comes back");
            new Remedy(RemedyKind.DAWN, HerbStage.MATURE).drink(p);
            new Remedy(RemedyKind.LINGZHI, HerbStage.ANCESTRAL).drink(p);
            check(h, p.hasEffect(MobEffects.DAMAGE_BOOST) && p.getMaxHealth() >= 32, "strength and life: " + p.getMaxHealth());
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
            p.addEffect(new MobEffectInstance(MobEffects.WITHER, 200));
            new Remedy(RemedyKind.LILY, HerbStage.YOUNG).lay(p);
            check(h, !p.hasEffect(MobEffects.WEAKNESS) && !p.hasEffect(MobEffects.WITHER) && p.hasEffect(MobEffects.DAMAGE_BOOST), "only the ills go");
        });
    }

    @GameTest(template = "empty")
    public static void theGardenCanBeMade(GameTestHelper h) {
        for (String name : new String[] {"spirit_soil", "spirit_hive"}) {
            check(h, h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "tools/" + name)).isPresent(), "a recipe for " + name);
        }
        h.succeed();
    }
}
