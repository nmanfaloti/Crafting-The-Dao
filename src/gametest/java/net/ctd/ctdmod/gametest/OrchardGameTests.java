package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.core.definition.CTDOrchard;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.garden.SpiritSoilBlock;
import net.ctd.ctdmod.orchard.PeachFruitBlock;
import net.ctd.ctdmod.orchard.PeachLeavesBlock;
import net.ctd.ctdmod.orchard.TeaBushBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The spirit trees: peaches and what they give, tea, jade bamboo. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class OrchardGameTests {
    private static final BlockPos GROUND = new BlockPos(4, 1, 4);
    private static final int MANY = 4000;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    /** Until it is no longer the same, or for long enough. */
    private static BlockState grown(FormationScene s, BlockPos at) {
        BlockState before = s.level.getBlockState(at);
        for (int i = 0; i < MANY && s.level.getBlockState(at) == before; i++) {
            before.randomTick(s.level, at, s.level.random);
        }
        return s.level.getBlockState(at);
    }

    private static void click(FormationScene s, ServerPlayer p, BlockPos at) {
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.gameMode.useItemOn(p, s.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static int dropped(FormationScene s, BlockPos at, Item item) {
        return s.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(2)).stream()
                .map(net.minecraft.world.entity.item.ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static BlockState soil(int qi) {
        return CTDBlocks.SPIRIT_SOIL.block().defaultBlockState().setValue(SpiritSoilBlock.QI, qi);
    }

    private static BlockState peach(int age) {
        return CTDOrchard.PEACH_FRUIT.get().defaultBlockState().setValue(PeachFruitBlock.AGE, age);
    }

    @GameTest(template = "empty")
    public static void pitsBecomeTrees(GameTestHelper h) {
        FormationScene.play(h, "peach_tree", s -> {
            BlockPos at = s.at(GROUND);
            s.level.setBlockAndUpdate(at, soil(3));
            s.level.setBlockAndUpdate(at.above(), CTDOrchard.PEACH_SAPLING.get().defaultBlockState());
            CTDOrchard.PEACH_SAPLING.get().grow(s.level, at.above(), s.level.getBlockState(at.above()), s.level.random);
            boolean trunk = s.level.getBlockState(at.above()).is(Blocks.CHERRY_LOG);
            long leaves = BlockPos.betweenClosedStream(at.offset(-6, 2, -6), at.offset(6, 14, 6)).filter(p -> s.level.getBlockState(p).is(CTDOrchard.PEACH_LEAVES.block())).count();
            clear(s);
            check(h, trunk, "a trunk stands where the sapling was");
            check(h, s.level.getBlockState(at).is(CTDBlocks.SPIRIT_SOIL.block()), "the tree keeps its spirit soil");
            check(h, leaves > 40, "it has leaves");
        });
    }

    @GameTest(template = "empty")
    public static void peachesFlowerRipenAndTurnToGold(GameTestHelper h) {
        FormationScene.play(h, "peach", s -> {
            BlockPos soil = s.at(GROUND);
            s.level.setBlockAndUpdate(soil, soil(2));
            BlockPos top = soil.above(5);
            BlockPos.betweenClosed(soil.above(), top).forEach(p -> s.level.setBlockAndUpdate(p, Blocks.CHERRY_LOG.defaultBlockState()));
            BlockPos leaf = top.east();
            BlockState leaves = CTDOrchard.PEACH_LEAVES.block().defaultBlockState().setValue(PeachLeavesBlock.DISTANCE, 1);
            BlockPos fruit = leaf.below();
            s.level.setBlockAndUpdate(leaf, leaves.setValue(PeachLeavesBlock.PERSISTENT, true));
            for (int i = 0; i < MANY; i++) {
                s.level.getBlockState(leaf).randomTick(s.level, leaf, s.level.random);
            }
            check(h, s.level.isEmptyBlock(fruit), "leaves put by a player give nothing");
            s.level.setBlockAndUpdate(leaf, leaves);
            for (int i = 0; i < MANY && s.level.isEmptyBlock(fruit); i++) {
                s.level.getBlockState(leaf).randomTick(s.level, leaf, s.level.random);
            }
            check(h, s.level.getBlockState(fruit) == peach(0), "a flower comes under the leaves");
            check(h, grown(s, fruit) == peach(1) && grown(s, fruit) == peach(2), "it becomes a ripe peach");
            check(h, grown(s, fruit) == peach(2), "it stays so while the soil is not full");
            s.level.setBlockAndUpdate(soil, soil(3));
            check(h, grown(s, fruit) == peach(3), "it turns to gold over a full soil");
            check(h, s.level.getBlockState(soil).getValue(SpiritSoilBlock.QI) == 0, "it drank all the Qi");
            click(s, s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2)), fruit);
            check(h, s.level.isEmptyBlock(fruit) && dropped(s, fruit, CTDOrchard.IMMORTAL_PEACH.asItem()) == 1, "a click picks it");
            s.level.setBlockAndUpdate(fruit, peach(2));
            s.level.removeBlock(leaf, false);
            check(h, s.level.isEmptyBlock(fruit), "it does not float once its leaf is gone");
            clear(s);
        });
    }

    @GameTest(template = "empty")
    public static void thePeachOfImmortalitySavesOnce(GameTestHelper h) {
        FormationScene.play(h, "longevity", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            CTDOrchard.IMMORTAL_PEACH.stack().finishUsingItem(s.level, p);
            check(h, p.hasEffect(CTDMobEffects.LONGEVITY), "it gives longevity");
            check(h, p.getInventory().contains(CTDOrchard.PEACH_PIT.stack()), "and its pit");
            p.hurt(p.damageSources().magic(), 10000);
            check(h, p.isAlive() && p.getHealth() >= 1 && !p.hasEffect(CTDMobEffects.LONGEVITY), "death is refused once");
            p.addEffect(new MobEffectInstance(CTDMobEffects.LONGEVITY, 200));
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().fellOutOfWorld(), 10000);
            check(h, p.isDeadOrDying(), "nothing saves from the void");
        });
    }

    @GameTest(template = "empty")
    public static void teaIsPickedAgain(GameTestHelper h) {
        FormationScene.play(h, "tea", s -> {
            BlockPos at = s.at(GROUND).above();
            s.level.setBlockAndUpdate(at.below(), soil(0));
            BlockState bush = CTDOrchard.TEA_BUSH.get().defaultBlockState();
            s.level.setBlockAndUpdate(at, bush.setValue(TeaBushBlock.AGE, 3));
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            click(s, p, at);
            int leaves = dropped(s, at, CTDOrchard.TEA_LEAVES.asItem());
            check(h, TeaBushBlock.isDawn(s.level) ? leaves >= 4 && leaves <= 6 : leaves >= 2 && leaves <= 3, "it gives leaves: " + leaves);
            check(h, s.level.getBlockState(at).getValue(TeaBushBlock.AGE) == 1, "the bush stays");
            click(s, p, at);
            check(h, dropped(s, at, CTDOrchard.TEA_LEAVES.asItem()) == leaves, "nothing more before new buds");
        });
    }

    @GameTest(template = "empty")
    public static void jadeBambooClimbs(GameTestHelper h) {
        FormationScene.play(h, "bamboo", s -> {
            BlockPos foot = s.at(GROUND).above();
            s.level.setBlockAndUpdate(foot.below(), soil(3));
            s.level.setBlockAndUpdate(foot, CTDOrchard.JADE_BAMBOO.block().defaultBlockState());
            int high = 1;
            for (int i = 0; i < MANY; i++) {
                BlockPos top = foot.above(high - 1);
                s.level.getBlockState(top).randomTick(s.level, top, s.level.random);
                high += s.level.getBlockState(top.above()).is(CTDOrchard.JADE_BAMBOO.block()) ? 1 : 0;
            }
            BlockState stalk = s.level.getBlockState(foot.above(3));
            s.level.removeBlock(foot.above(2), false);
            boolean stands = stalk.canSurvive(s.level, foot.above(3));
            clear(s);
            check(h, high >= 9 && high <= 14, "it stops between 9 and 14 high: " + high);
            check(h, !stands, "what is above a cut does not stand");
        });
    }

    /** What grew is higher than what the other tests expect there. */
    private static void clear(FormationScene s) {
        BlockPos at = s.at(GROUND);
        BlockPos.betweenClosed(at.offset(-9, 1, -9), at.offset(9, 18, 9)).forEach(p -> s.level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
    }
}
