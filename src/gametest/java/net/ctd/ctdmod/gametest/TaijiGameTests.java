package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.boon.Circle;
import net.ctd.ctdmod.combat.boon.Cling;
import net.ctd.ctdmod.combat.boon.Hoard;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.shape.EddyShape;
import net.ctd.ctdmod.skill.art.shape.GivenBackShape;
import net.ctd.ctdmod.skill.art.shape.PrinciplesShape;
import net.ctd.ctdmod.skill.art.shape.ThreadShape;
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

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.CombatGameTests.player;
import static net.ctd.ctdmod.gametest.CombatGameTests.ticks;
import static net.ctd.ctdmod.gametest.CombatGameTests.unprotected;

/** The sword of the great ultimate and the arts of Wudang: see docs/specs/sects-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class TaijiGameTests {
    private static final String TAIJI = "sword/taiji";
    private static final float HURTS = 6;

    private static ServerPlayer armed(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:wudang_master_sword"))));
        MasteryGameTests.master(p, TAIJI, MasteryLevel.MASTER);
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(TAIJI), "the style is " + Fighter.of(p).style());
        return p;
    }

    /** One that nothing kills, at this distance ahead. */
    private static Husk post(GameTestHelper h, ServerPlayer p, double far) {
        Husk husk = h.spawnWithNoFreeWill(EntityType.HUSK, 1, 2, 1);
        husk.setPos(p.position().add(Fighter.of(p).heading(0).scale(far)));
        husk.setNoAi(true);
        husk.setNoGravity(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        husk.setHealth(1000);
        return husk;
    }

    /** The same, but it goes where it is taken. */
    private static Husk loose(GameTestHelper h, ServerPlayer p, double far) {
        Husk husk = post(h, p, far);
        husk.setNoAi(false);
        husk.setNoGravity(false);
        husk.goalSelector.removeAllGoals(goal -> true);
        husk.targetSelector.removeAllGoals(goal -> true);
        return husk;
    }

    private static boolean strikes(Husk husk, ServerPlayer p) {
        p.invulnerableTime = 0;
        return p.hurt(p.damageSources().mobAttack(husk), HURTS);
    }

    private static QiArt art(GameTestHelper h, String name) {
        return (QiArt) Skills.get(h.getLevel().registryAccess(), ResourceLocation.parse("ctdmod:" + name)).orElseThrow().effect();
    }

    /** Degrees from ahead of them, to the left. */
    private static double side(ServerPlayer p, Husk husk) {
        var off = husk.position().subtract(p.position());
        return Math.toDegrees(Math.atan2(off.dot(Fighter.of(p).heading(-90)), off.dot(Fighter.of(p).heading(0))));
    }

    @GameTest(template = "empty")
    public static void onlyWudangTeachesTheGreatUltimate(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, CombatStyles.learnable(registries).anyMatch(TAIJI::equals), "it can be learned");
        check(h, CombatStyles.common(registries).noneMatch(TAIJI::equals), "only from Wudang");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyBlowOfTheGreatUltimateReaches(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2);
        check(h, f.rules().strikes().size() == 5, "five blows");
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
    public static void theBladeThatWaitsTakesWhoeverStrikesIt(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Husk husk = loose(h, p, 2);
        Fighter f = Fighter.of(p);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        check(h, technique.needsBlow(), "it waits for a blow");
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, technique.blow().from() + 1);
        check(h, f.boon() instanceof Cling, "they wait");
        float health = p.getHealth();
        check(h, !strikes(husk, p) && p.getHealth() == health, "the blow goes nowhere");
        double[] turned = {0, side(p, husk)};
        h.onEachTick(() -> {
            f.tick(true);
            double now = side(p, husk);
            turned[0] += net.minecraft.util.Mth.wrapDegrees(now - turned[1]);
            turned[1] = now;
        });
        h.runAfterDelay(26, () -> {
            check(h, turned[0] > 200, "it is taken round them, to the left: " + turned[0]);
            check(h, husk.getHealth() < 1000, "and met where it comes back");
            check(h, f.boon() == null, "once only");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theBladeThatNobodyStrikesDoesNothing(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Husk husk = post(h, p, 2);
        Fighter f = Fighter.of(p);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        f.press(CombatInput.TECHNIQUE);
        ticks(f, technique.blow().length() + 2);
        check(h, husk.getHealth() == 1000 && f.boon() == null, "nobody is touched");
        check(h, f.tired(technique) > 0, "and it has to rest");
        float health = p.getHealth();
        strikes(husk, p);
        check(h, p.getHealth() < health, "it is over");
        h.succeed();
    }

    /** Twice the same circle, struck and not. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theCircleGivesBackWhatItTook(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk near = post(h, p, 3), jumps = post(h, p, 3);
        jumps.setPos(jumps.position().add(0, 1.6, 0));
        check(h, f.press(CombatInput.SECRET), "it starts");
        ticks(f, f.rules().secret().orElseThrow().blow().from() + 1);
        check(h, f.boon() instanceof Circle, "it stands");
        float health = p.getHealth();
        for (int i = 0; i < 3; i++) {
            check(h, !strikes(near, p) && p.getHealth() == health, "nothing gets in");
        }
        check(h, f.boon().charge() == 3, "it keeps all of them: " + f.boon().charge());
        ticks(f, 50);
        h.runAfterDelay(14, () -> {
            check(h, near.getHealth() < 1000, "it all comes back");
            check(h, jumps.getHealth() == 1000, "but not to those who jump");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theCircleIsWiderForEachBlow(GameTestHelper h) {
        check(h, Circle.size(0) >= 4 && Circle.size(4) > Circle.size(0) + 2 && Circle.size(100) == Circle.size(50), "from " + Circle.size(0) + " to " + Circle.size(100));
        h.succeed();
    }

    // ------------------------------------------------------------------ the arts

    @GameTest(template = "empty")
    public static void theThreadBringsThemBack(GameTestHelper h) {
        ServerPlayer p = SectArtScoreGameTests.author(h, 1.5);
        Husk caught = loose(h, p, 6), aside = post(h, p, 6);
        caught.setNoGravity(false);
        aside.setPos(aside.position().add(Fighter.of(p).heading(90).scale(2)));
        QiArt thread = art(h, "ink_thread");
        ThreadShape shape = (ThreadShape) thread.shape();
        check(h, shape.width() / 2 + 0.3 < 0.28 * shape.timing().warn(), "nobody could run across it");
        double before = caught.distanceTo(p);
        thread.unleash(p, 1, () -> { });
        double[] nearest = {before};
        h.onEachTick(() -> nearest[0] = Math.min(nearest[0], caught.distanceTo(p)));
        h.runAfterDelay(shape.timing().delay() + 24, () -> {
            check(h, caught.getHealth() < 1000 && nearest[0] < before - 3, "it winds round them and brings them back: " + before + " " + nearest[0]);
            check(h, aside.getHealth() == 1000, "it is narrow");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void theCircleWithoutEndCarriesRound(GameTestHelper h) {
        ServerPlayer p = SectArtScoreGameTests.author(h, 4.5);
        Husk caught = loose(h, p, 2.5);
        double[] turned = {0, side(p, caught)};
        new QiArt(art(h, "endless_circle").ward(), 1, 0, 0, 1, new net.ctd.ctdmod.skill.art.ArtColor(0, 0), "", java.util.Optional.empty(),
                new EddyShape(net.ctd.ctdmod.skill.art.shape.Aim.AUTHOR, 4, 4, 4, 3, 40, 10, 0.13f, 0.045f, 0, new net.ctd.ctdmod.skill.art.shape.Timing(0, 0, 0), new net.ctd.ctdmod.skill.art.shape.Blow(0, 0, 0))).unleash(p, 1, () -> { });
        h.onEachTick(() -> {
            double now = side(p, caught);
            turned[0] += net.minecraft.util.Mth.wrapDegrees(now - turned[1]);
            turned[1] = now;
        });
        h.runAfterDelay(38, () -> {
            check(h, turned[0] > 60, "to the left: " + turned[0]);
            check(h, caught.distanceTo(p) < 4, "and it does not let go: " + caught.distanceTo(p));
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void onlyWhatHeWasGivenComesBack(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setNoGravity(true);
        Husk husk = post(h, p, 3);
        QiArt given = art(h, "force_returned");
        GivenBackShape shape = (GivenBackShape) given.shape();
        h.onEachTick(() -> Fighter.of(p).tick(true));
        given.unleash(p, 1, () -> { });
        int once = shape.opens() + shape.lasts() + 10;
        h.runAfterDelay(once, () -> {
            check(h, husk.getHealth() == 1000, "nobody struck, nothing comes back");
            given.unleash(p, 1, () -> { });
        });
        h.runAfterDelay(once + shape.opens() + 4, () -> {
            check(h, Fighter.of(p).boon() instanceof Hoard, "it stands");
            float health = p.getHealth();
            check(h, !strikes(husk, p) && p.getHealth() == health, "nothing gets in");
        });
        h.runAfterDelay(2 * once, () -> {
            check(h, husk.getHealth() < 1000, "and it comes back");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void oneHalfAfterTheOther(GameTestHelper h) {
        QiArt art = art(h, "two_principles");
        PrinciplesShape shape = (PrinciplesShape) art.shape();
        WudangLeaderGameTests.takesTurns(h, shape, shape.turns(), shape.radius());
        h.succeed();
    }
}
