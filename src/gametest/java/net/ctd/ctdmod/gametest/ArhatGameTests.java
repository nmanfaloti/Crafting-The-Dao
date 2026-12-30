package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.boon.Tolling;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.shape.BellShape;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.boon.Reply;
import net.ctd.ctdmod.combat.feat.PalmFeat;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The eighteen hands of the arhat, the gauntlets of Shaolin: see docs/specs/sects-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class ArhatGameTests {
    private static final String ARHAT = "gauntlets/arhat";
    private static final float HURTS = 6;

    private static ServerPlayer armed(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:shaolin_master_gauntlets"))));
        MasteryGameTests.master(p, ARHAT, MasteryLevel.MASTER);
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(ARHAT), "the style is " + Fighter.of(p).style());
        return p;
    }

    /** One that nothing kills nor moves, at this distance ahead. */
    private static Husk post(GameTestHelper h, ServerPlayer p, double far) {
        Husk husk = h.spawnWithNoFreeWill(EntityType.HUSK, 1, 2, 1);
        husk.setPos(p.position().add(Fighter.of(p).heading(0).scale(far)));
        husk.setNoAi(true);
        husk.setNoGravity(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        husk.setHealth(1000);
        return husk;
    }

    /** They have asked for their technique, and stand behind their palm. */
    private static Fighter waiting(GameTestHelper h, ServerPlayer p) {
        Fighter f = Fighter.of(p);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        check(h, technique.needsBlow(), "it waits for a blow");
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, technique.blow().from() + 1);
        check(h, f.boon() instanceof Reply, "they wait");
        return f;
    }

    private static boolean strikes(Husk husk, ServerPlayer p) {
        p.invulnerableTime = 0;
        return p.hurt(p.damageSources().mobAttack(husk), HURTS);
    }

    @GameTest(template = "empty")
    public static void onlyShaolinTeachesTheEighteenHands(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, CombatStyles.learnable(registries).anyMatch(ARHAT::equals), "it can be learned");
        check(h, CombatStyles.common(registries).noneMatch(ARHAT::equals), "only from Shaolin");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyBlowOfTheArhatReaches(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2);
        check(h, f.rules().strikes().size() == 6, "six blows");
        for (StrikeProfile blow : f.rules().strikes()) {
            float before = husk.getHealth();
            husk.invulnerableTime = 0;
            f.begin(StrikeAction.sudden(blow));
            ticks(f, blow.length());
            check(h, husk.getHealth() < before, blow.movement() + " touches");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aBlowOnThePalmIsGivenBack(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Husk husk = post(h, p, 2);
        Fighter f = waiting(h, p);
        float health = p.getHealth(), posture = f.posture().value();
        check(h, !strikes(husk, p), "it goes nowhere");
        check(h, p.getHealth() == health && f.posture().value() == posture, "they feel nothing");
        ticks(f, 1);
        check(h, f.boon() == null, "once only");
        ticks(f, 8);
        check(h, husk.getHealth() < 1000, "and it comes back");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void thePalmThatNobodyStrikesLeavesAlone(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Husk husk = post(h, p, 2);
        Fighter f = waiting(h, p);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        float shaken = husk.getHealth();
        Husk away = post(h, p, 5);
        ticks(f, technique.blow().length());
        check(h, f.boon() == null && husk.getHealth() < shaken, "nothing came: a lesser one leaves by itself");
        check(h, f.tired(technique) > 0, "and it has to rest");
        float health = p.getHealth();
        strikes(husk, p);
        check(h, p.getHealth() < health, "it is over");
        h.runAfterDelay(PalmFeat.GOES + 1, () -> {
            check(h, away.getHealth() < 1000, "and it goes farther than the arm");
            h.succeed();
        });
    }

    /** The combo is a matter of fists: nothing of it flies. */
    @GameTest(template = "empty")
    public static void theBlowsOfTheComboStayClose(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        for (StrikeProfile blow : f.rules().strikes()) {
            check(h, blow.feats().isEmpty(), blow.movement() + " sets something loose");
        }
        f.rules().enders().forEach(ender -> check(h, ender.blow().feats().isEmpty(), ender.blow().movement() + " sets something loose"));
        check(h, !f.rules().heavy().feats().isEmpty(), "what is gathered does");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theHeavyBlowSendsAWaveInTheGround(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        StrikeProfile heavy = f.rules().heavy();
        Husk aside = post(h, p, 2.6), jumps = post(h, p, 2.6), far = post(h, p, 9);
        aside.setPos(aside.position().add(f.heading(90).scale(3)));
        jumps.setPos(jumps.position().add(f.heading(-90).scale(3)).add(0, 1, 0));
        f.begin(StrikeAction.sudden(heavy));
        ticks(f, heavy.length());
        h.runAfterDelay(10, () -> {
            check(h, aside.getHealth() < 1000, "all those it passes under");
            check(h, jumps.getHealth() == 1000, "but not those who jump");
            check(h, far.getHealth() == 1000, "and it ends");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void eighteenHandsStrike(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2);
        check(h, f.press(CombatInput.SECRET), "it starts");
        int hands = 0;
        for (int t = 0; t < f.rules().secret().orElseThrow().blow().length(); t++) {
            float health = husk.getHealth();
            ticks(f, 1);
            hands += husk.getHealth() < health ? 1 : 0;
        }
        check(h, hands == 18, "eighteen hands, not " + hands);
        h.succeed();
    }

    private static QiArt art(GameTestHelper h, String name) {
        return (QiArt) Skills.get(h.getLevel().registryAccess(), ResourceLocation.parse("ctdmod:" + name)).orElseThrow().effect();
    }

    /** Their weapon is put away: it is not from it that the bell comes. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void theBellGivesBackEachBlow(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setNoGravity(true);
        Husk husk = post(h, p, 2), still = post(h, p, 3);
        QiArt bell = art(h, "golden_bell");
        BellShape shape = (BellShape) bell.shape();
        int[] served = {0};
        bell.unleash(p, 1, () -> served[0]++);
        h.onEachTick(() -> Fighter.of(p).tick(true));
        float health = p.getHealth();
        float[] left = {0};
        h.runAfterDelay(shape.opens() + 3, () -> {
            check(h, Fighter.of(p).boon() instanceof Tolling, "it stands");
            check(h, !strikes(husk, p) && p.getHealth() == health, "nothing gets in");
            left[0] = husk.getHealth();
            check(h, left[0] < 1000, "it comes back");
            check(h, !strikes(husk, p) && husk.getHealth() == left[0], "stopped, but not twice at once");
        });
        h.runAfterDelay(shape.opens() + 4 + shape.again(), () -> {
            strikes(husk, p);
            check(h, husk.getHealth() < left[0], "again a moment later");
        });
        h.runAfterDelay(shape.opens() + shape.lasts() + 3, () -> {
            check(h, still.getHealth() == 1000, "nothing happens to who does not strike");
            check(h, served[0] == 1, "it has served");
            check(h, Fighter.of(p).boon() == null, "it is gone");
            strikes(husk, p);
            check(h, p.getHealth() < health, "and they can be hurt");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void anArtGoesThroughTheBell(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        ServerPlayer other = player(h, 4.5, 1.5, 0, GameType.SURVIVAL);
        Fighter.of(p).grant(new Tolling(200, 5, giver -> h.fail("an art is not given back")));
        float health = p.getHealth();
        art(h, "buddha_palm").unleash(other, 1, () -> { });
        h.succeedWhen(() -> check(h, p.getHealth() < health, "it goes through"));
    }

    /** Seen from above, the hand that lies on it hides what it dug. */
    @GameTest(template = "empty")
    public static void theHandLeavesACrater(GameTestHelper h) {
        ServerPlayer p = SectArtScoreGameTests.author(h, 1.5);
        Husk foe = mob(h, EntityType.HUSK, p, 0, 3);
        BlockPos under = new BlockPos(4, 1, 4);
        check(h, h.getBlockState(under).is(Blocks.STONE), "whole before");
        art(h, "buddha_palm").unleash(p, 1, () -> { });
        h.runAfterDelay(50, () -> {
            check(h, h.getBlockState(under).isAir(), "the ground is dug under the hand: " + h.getBlockState(under));
            foe.discard();
            h.succeed();
        });
    }
}
