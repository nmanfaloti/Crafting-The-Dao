package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.FlameGameTests.*;

import java.util.List;
import java.util.function.BiConsumer;

import net.ctd.ctdmod.alchemy.*;
import net.ctd.ctdmod.alchemy.flame.*;
import net.ctd.ctdmod.cultivation.BodyGains;
import net.ctd.ctdmod.cultivation.CultivationGains;
import net.ctd.ctdmod.data.*;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

/** The Heavenly and Divine flames, and the size of the attacks. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class HighFlameGameTests {
    static final int REALM_8 = 29, REALM_11 = 41;
    static final ResourceLocation COLD = id("bone_chill"), DRAGONS = id("nine_dragons"), STARS = id("three_thousand"), LIFE = id("life_spirit"),
            PURE = id("purifying_lotus"), VOID = id("void_devourer");

    static Husk tough(GameTestHelper h, double x, double z) {
        Husk k = husk(h, x, 2, z);
        k.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        k.setHealth(500);
        k.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 2000));
        return k;
    }

    /**
     * Puts the player there, looking along z, and takes away the barriers the game puts round a test, that stop the flames,
     * and the monsters left by the tests around, that would draw them.
     */
    static ServerPlayer stand(GameTestHelper h, ServerPlayer p, double z) {
        Vec3 v = h.absoluteVec(new Vec3(4.5, 2, z));
        p.moveTo(v.x, v.y, v.z, 0, 0);
        BlockPos.betweenClosed(h.absolutePos(new BlockPos(-2, -2, -2)), h.absolutePos(new BlockPos(11, 12, 11))).forEach(at -> {
            if (h.getLevel().getBlockState(at).is(Blocks.BARRIER)) {
                h.getLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
            }
        });
        h.getLevel().getEntitiesOfClass(Monster.class, new AABB(p.blockPosition()).inflate(40)).forEach(Monster::discard);
        return p;
    }

    /** Casts the flame at full charge on two enemies, then looks at what they lost. */
    static void attack(GameTestHelper h, ResourceLocation flame, int level, double z, int ticks, BiConsumer<ServerPlayer, float[]> then) {
        ServerPlayer p = stand(h, player(h, level, flame), z);
        Husk a = tough(h, 6, 4), b = tough(h, 2, 6);
        var cow = h.spawn(net.minecraft.world.entity.EntityType.COW, new Vec3(3, 2, 3));
        cow.setNoAi(true);
        p.setHealth(10);
        cast(h, p, 32);
        h.runAfterDelay(34 + ticks, () -> {
            check(h, cow.getHealth() == cow.getMaxHealth(), "cattle spared");
            check(h, p.getHealth() >= 10, "owner safe");
            then.accept(p, new float[] {500 - a.getHealth(), 500 - b.getHealth()});
            check(h, h.getLevel().getEntitiesOfClass(FlameField.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(60)).isEmpty(), "over");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "flameFrost")
    public static void iceHoldsThenBreaks(GameTestHelper h) {
        attack(h, COLD, REALM_8, 2.5, 85, (p, lost) -> {
            near(h, lost[0], 23, "frost then crystals");
            near(h, lost[1], 23, "both of them");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "flameFrostStun")
    public static void iceStunsUntilItBursts(GameTestHelper h) {
        ServerPlayer p = stand(h, player(h, REALM_8, COLD), 2.5);
        Husk foe = tough(h, 6, 4);
        foe.setNoAi(false);
        cast(h, p, 32);
        h.runAfterDelay(62, () -> {
            check(h, Grip.isStunned(foe), "stunned");
            Husk other = husk(h, 1, 2, 1);
            check(h, !other.hurt(h.getLevel().damageSources().mobAttack(foe), 4) && other.hurt(h.getLevel().damageSources().mobAttack(p), 4),
                    "strikes nobody");
        });
        h.runAfterDelay(80, () -> check(h, !Grip.isHeld(foe), "free once the crystals burst"));
        h.runAfterDelay(125, h::succeed);
    }

    /** All in one tick. */
    @GameTest(template = "empty")
    public static void stunnedPlayersCannotActNorBeStunnedAgain(GameTestHelper h) {
        ServerPlayer p = player(h, 9, YELLOW);                                  // from Mahayana on, no harmful effect works
        FlameHit stunning = new FlameHit(0.1f, 0, 0, 0, 10, List.of());
        FlameField field = new FlameField(net.ctd.ctdmod.core.definition.CTDEntities.FLAME_FIELD.get(), h.getLevel());
        Husk foe = tough(h, 6, 4);
        check(h, stunning.strike(field, foe, p.position()) && Grip.isStunned(foe), "stunned");
        foe.removeEffect(net.ctd.ctdmod.core.definition.CTDMobEffects.STUNNED);
        foe.invulnerableTime = 0;
        check(h, stunning.strike(field, foe, p.position()) && !Grip.isStunned(foe), "not twice in a row");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD));
        p.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        check(h, p.isUsingItem(), "raises a shield");
        p.addEffect(new MobEffectInstance(net.ctd.ctdmod.core.definition.CTDMobEffects.STUNNED, 10));
        check(h, Grip.isStunned(p) && !p.isUsingItem(), "lowers it");
        p.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        check(h, !p.isUsingItem(), "uses nothing");
        float qi = SkillGameTests.qi(p);
        FlameCaster.onKey(p, true);
        FlameCaster.onKey(p, false);
        check(h, qi == SkillGameTests.qi(p), "casts nothing");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 260, batch = "flameDragons")
    public static void dragonsStrikeOneByOne(GameTestHelper h) {
        attack(h, DRAGONS, REALM_8, 2.5, 165, (p, lost) -> check(h, lost[0] >= 60 && lost[1] >= 60, "dragons " + lost[0] + " " + lost[1]));
    }

    @GameTest(template = "empty", timeoutTicks = 260, batch = "flameStars")
    public static void starsRain(GameTestHelper h) {
        attack(h, STARS, REALM_8, 2.5, 140, (p, lost) -> check(h, lost[0] > 0 && lost[1] > 0 && lost[0] + lost[1] >= 28, "stars " + lost[0] + " " + lost[1]));
    }

    /** Three, as one star in three falls at random: the others must still take turns on all of them. */
    @GameTest(template = "empty", timeoutTicks = 260, batch = "flameStarsThree")
    public static void starsSpareNoneOfThree(GameTestHelper h) {
        ServerPlayer p = stand(h, player(h, REALM_8, STARS), 2.5);
        List<Husk> foes = List.of(tough(h, 4.5, 1), tough(h, 1, 7.5), tough(h, 8, 7.5));
        cast(h, p, 32);
        h.runAfterDelay(34 + 140, () -> {
            check(h, foes.stream().allMatch(foe -> foe.getHealth() < 500), "all struck " + foes.stream().map(Husk::getHealth).toList());
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 360, batch = "flameTree")
    public static void treeBurnsAndHeals(GameTestHelper h) {
        attack(h, LIFE, REALM_11, 7.5, 230, (p, lost) -> {
            check(h, lost[0] >= 56 && lost[0] == lost[1], "roots " + lost[0] + " " + lost[1]);
            check(h, p.getHealth() > 15, "healed " + p.getHealth());
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "flameRoots")
    public static void rootsHoldButBlowsStillThrow(GameTestHelper h) {
        ServerPlayer p = stand(h, player(h, REALM_11, LIFE), 7.5);
        inLivingChunks(h, p, () -> {
            Husk foe = tough(h, 6, 4);
            foe.setNoAi(false);                                                     // without it, it would never move at all
            cast(h, p, 32);
            Vec3[] at = new Vec3[1];
            h.runAfterDelay(80, () -> {
                check(h, Grip.isHeld(foe), "held");
                near(h, foe.getAttributeValue(Attributes.MOVEMENT_SPEED), 0, "speed");
                near(h, foe.getAttributeValue(Attributes.JUMP_STRENGTH), 0, "jump");
                at[0] = foe.position();
            });
            h.runAfterDelay(125, () -> {                                            // the roots have struck twice meanwhile
                check(h, foe.position().distanceTo(at[0]) < 0.05, "did not move " + foe.position().distanceTo(at[0]));
                foe.knockback(1, 1, 0);
            });
            h.runAfterDelay(140, () -> check(h, foe.position().distanceTo(at[0]) > 0.5, "thrown " + foe.position().distanceTo(at[0])));
            h.runAfterDelay(275, () -> h.succeedWhen(() -> check(h, !Grip.isHeld(foe), "free")));
        });
    }

    @GameTest(template = "empty", timeoutTicks = 260, batch = "flameJudgement")
    public static void lotusFallsAndLeavesACrater(GameTestHelper h) {
        floor(h);
        attack(h, PURE, REALM_11, 4.5 - 24 * 0.72, 145, (p, lost) -> {
            near(h, lost[0], 70, "ray and crash");
            check(h, count(h, Blocks.DIRT) < 81, "wild ground torn");
            check(h, count(h, Blocks.STONE_BRICKS) == 81, "buildings kept");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 260, batch = "flameJudgementTame")
    public static void sceneryIsKeptWithoutGriefing(GameTestHelper h) {
        floor(h);
        var rule = h.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        rule.set(false, h.getLevel().getServer());
        attack(h, PURE, REALM_11, 4.5 - 24 * 0.72, 145, (p, lost) -> {
            int left = count(h, Blocks.DIRT);
            rule.set(true, h.getLevel().getServer());
            check(h, left == 81, "ground kept " + left);
        });
    }

    /** Dirt above, bricks under it. */
    static void floor(GameTestHelper h) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) {
            h.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE_BRICKS);
        }
    }

    static int count(GameTestHelper h, Block block) {
        int n = 0;
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) for (int y = 0; y < 2; y++) if (h.getBlockState(new BlockPos(x, y, z)).is(block)) n++;
        return n;
    }

    @GameTest(template = "empty", timeoutTicks = 260, batch = "flameVoid")
    public static void holeDrawsInThenBursts(GameTestHelper h) {
        // it opens 13 blocks ahead: in the middle of the test, the only place whose chunks are sure to run
        ServerPlayer p = stand(h, player(h, REALM_11, VOID), 4.5 - 13);
        Husk a = tough(h, 1, 1);
        a.setNoAi(false);
        a.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        Vec3 hole = h.absoluteVec(new Vec3(4.5, 9, 4.5));
        double before = a.position().distanceTo(hole);
        double[] pulled = new double[1];
        cast(h, p, 32);
        h.runAfterDelay(34 + 80, () -> pulled[0] = a.position().distanceTo(hole));
        h.runAfterDelay(34 + 150, () -> {
            check(h, pulled[0] < before - 2, "pulled from " + before + " to " + pulled[0]);
            check(h, 500 - a.getHealth() >= 45, "burst " + a.getHealth());
            check(h, p.getHealth() == p.getMaxHealth(), "owner safe");
            check(h, h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.FallingBlockEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(60)).isEmpty(), "no block left flying");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void attacksGrowWithTheRealm(GameTestHelper h) {
        AlchemyFlame yellow = flame(h, YELLOW), pure = flame(h, PURE);
        near(h, FlameMastery.growth(player(h, 9, null), yellow), 1, "at the realm it asks for");
        near(h, FlameMastery.growth(player(h, 17, null), yellow), 1.16, "two realms beyond");
        near(h, FlameMastery.growth(player(h, 56, null), yellow), 1.6, "never more");
        near(h, FlameMastery.growth(player(h, 9, null), pure), 1, "never less");
        near(h, FlameAttack.size(1, 1.16f), 1.16, "full");
        near(h, FlameAttack.size(0, 1), FlameAttack.SMALLEST, "tap");
        float before = 0;
        for (ResourceLocation id : List.of(YELLOW, LOTUS, COLD, PURE)) {
            float radius = flame(h, id).carried().get().attack().get().radius();
            check(h, radius > before, "a higher rank strikes wider: " + id);
            before = radius;
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void flamesAreShownByRank(GameTestHelper h) {
        PlayerFlames mixed = PlayerFlames.BEGINNER.with(PURE).with(COLD).with(VOID).with(YELLOW).with(DRAGONS).with(SEA);
        var registry = h.getLevel().registryAccess().registryOrThrow(net.ctd.ctdmod.core.definition.CTDRegistries.ALCHEMY_FLAME);
        List<ResourceLocation> shown = PlayerFlame.byRank(mixed, registry).stream().map(flame -> flame.key().location()).toList();
        check(h, shown.equals(List.of(PlayerFlame.QI.location(), YELLOW, SEA, COLD, DRAGONS, PURE, VOID)), "order " + shown);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void divinePillsAskForAHighFlame(GameTestHelper h) {
        near(h, RefiningProfile.DEFAULT.gradeFor(0.95f), 3, "heavenly");
        near(h, RefiningProfile.DEFAULT.gradeFor(1), 4, "divine");
        near(h, flame(h, YELLOW).influence().pillGrade(), ItemGrade.HEAVENLY.level(), "mortal flame");
        near(h, flame(h, SEA).influence().pillGrade(), ItemGrade.HEAVENLY.level(), "earthly flame");
        for (ResourceLocation id : List.of(COLD, DRAGONS, STARS, LIFE, PURE, VOID)) {
            near(h, flame(h, id).influence().at(0.1f).pillGrade(), ItemGrade.DIVINE.level(), "allowed by " + id);
        }
        near(h, flame(h, PURE).influence().at(0.5f).purity(), 0.5, "purity follows the power");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void lightningHurtsLess(GameTestHelper h) {
        ServerPlayer p = player(h, REALM_8, DRAGONS), other = player(h, REALM_8, COLD);
        for (ServerPlayer one : List.of(p, other)) {
            for (int i = 0; i < 61; i++) one.tick();                // new players are safe for three seconds
            one.setHealth(one.getMaxHealth());
            one.invulnerableTime = 0;
            one.hurt(one.damageSources().lightningBolt(), 8);
        }
        float lost = p.getMaxHealth() - p.getHealth(), whole = other.getMaxHealth() - other.getHealth();
        check(h, whole > 0, "struck");
        near(h, lost / whole, 0.75, "ward");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "flamePassives")
    public static void lifeComesBackAndCropsGrow(GameTestHelper h) {
        ServerPlayer burning = player(h, REALM_8, STARS);
        burning.getFoodData().setFoodLevel(10);
        BodyGains.update(burning);
        burning.setHealth(5);
        ServerPlayer gardener = player(h, REALM_11, LIFE);
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            h.setBlock(new BlockPos(x, 1, z), Blocks.WHEAT);
        }
        FixedDraws.fix(h);
        for (int i = 1; i <= 160; i++) {
            burning.tickCount = i;
            gardener.tickCount = i;
            net.neoforged.neoforge.event.EventHooks.firePlayerTickPost(burning);
            net.neoforged.neoforge.event.EventHooks.firePlayerTickPost(gardener);
        }
        // their realm gives some back too, each second
        float recovered = 160 / 20 * CultivationGains.of(burning.registryAccess()).recovery().share() * burning.getMaxHealth();
        near(h, burning.getHealth(), 9 + recovered, "half a heart, four times");
        int grown = 0;
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) {
            var state = h.getBlockState(new BlockPos(x, 1, z));
            if (state.is(Blocks.WHEAT) && state.getValue(CropBlock.AGE) > 0) grown++;
        }
        check(h, grown > 3, "crops grown " + grown);
        h.succeed();
    }
}
