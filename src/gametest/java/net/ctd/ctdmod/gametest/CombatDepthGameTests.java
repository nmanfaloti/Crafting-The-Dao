package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.Clash;
import net.ctd.ctdmod.combat.action.ClashAction;
import net.ctd.ctdmod.combat.action.TossedAction;
import net.ctd.ctdmod.combat.action.ChaseAction;
import net.ctd.ctdmod.combat.action.TechniqueAction;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Opening;
import net.ctd.ctdmod.combat.Posture;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.StaggerAction;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the fight gained in depth: see docs/specs/combat-depth.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class CombatDepthGameTests {
    /** A cultivator that decides nothing, two blocks ahead of a player who looks at them. */
    private static WanderingCultivator still(GameTestHelper h, double z, String style) {
        WanderingCultivator foe = cultivator(h, 4.5, z, DuelSkill.MASTER, style);
        foe.setNoAi(true);
        foe.setYRot(180);
        Fighter.of(foe).tick(true);
        return foe;
    }

    private static void learn(ServerPlayer p, String style) { StyleKnowledge.set(p, StyleKnowledge.of(p).with(style)); }

    // ------------------------------------------------------------------ the counter

    @GameTest(template = "empty")
    public static void aDeflectionOpensTheCounter(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        WanderingCultivator foe = still(h, 6.5, "sword");
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        ticks(f, 1);
        him.begin(blow(him, Signal.NONE));
        ticks(him, him.rules().strikes().getFirst().from() - 1);
        f.press(CombatInput.GUARD);
        ticks(f, 1);
        ticks(him, 2);
        check(h, p.getHealth() == p.getMaxHealth() && f.openings().has(Opening.COUNTER), "deflected, and open");
        f.press(CombatInput.UNGUARD);
        click(f);
        check(h, f.action() instanceof StrikeAction s && s.profile().movement().equals("counter"), "the click is the counter");
        him.posture().set(Posture.MAX);
        foe.invulnerableTime = 0;
        float health = foe.getHealth();
        ticks(f, f.rules().counter().orElseThrow().to());
        check(h, foe.getHealth() < health, "it goes in");
        check(h, him.action() instanceof StaggerAction, "and cuts them short, not " + him.action());
        check(h, !f.openings().has(Opening.COUNTER), "once");
        ticks(f, 30);
        click(f);
        check(h, f.action() instanceof StrikeAction s && s.profile().movement().equals("strike_1"), "then the usual blows");
        foe.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theCounterDoesNotWait(GameTestHelper h) {
        Fighter f = Fighter.of(player(h));
        ticks(f, 1);
        f.openings().grant(Opening.COUNTER, 0);
        ticks(f, 15);
        click(f);
        check(h, f.action() instanceof StrikeAction s && s.profile().movement().equals("strike_1"), "too late");
        h.succeed();
    }

    // ------------------------------------------------------------------ the perfect dodge

    @GameTest(template = "empty")
    public static void aLastMomentDodgeIsPerfect(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        WanderingCultivator foe = still(h, 6.5, "sword");
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        ticks(f, 1);
        int from = him.rules().strikes().getFirst().from();
        him.begin(blow(him, Signal.NONE));
        ticks(him, from - 2);
        f.press(CombatInput.DODGE_BACK);
        p.setPos(p.getX(), p.getY(), p.getZ() - 3);                  // already out of reach: it is where they were that counts
        for (int i = 0; i < 4; i++) { ticks(f, 1); ticks(him, 1); }
        check(h, f.openings().has(Opening.FLOW), "they flow");
        check(h, him.isLeftBehind() || slowedFor(him) > 0, "the other is slowed");
        ticks(f, 10);
        f.begin(blow(f, Signal.NONE));
        float heavier = ((StrikeAction) f.action()).posture();
        check(h, heavier == f.rules().strikes().getFirst().posture() * 1.5f && !f.openings().has(Opening.FLOW), "the next blow weighs " + heavier);
        foe.discard();
        h.succeed();
    }

    /** Ticks someone still takes to come back to their usual time: a movement tells. */
    private static int slowedFor(Fighter him) {
        him.begin(blow(him, Signal.NONE));
        int n = 0;
        for (; n < 60 && him.action() != null && him.action().age() < 4; n++) him.tick(true);
        return n - 4;
    }

    @GameTest(template = "empty")
    public static void anEarlyDodgeIsAnOrdinaryOne(GameTestHelper h) {
        ServerPlayer p = player(h);
        WanderingCultivator foe = still(h, 6.5, "sword");
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        ticks(f, 1);
        f.press(CombatInput.DODGE_LEFT);
        ticks(f, 6);
        him.begin(blow(him, Signal.NONE));
        ticks(him, him.rules().strikes().getFirst().from());
        check(h, p.getHealth() == p.getMaxHealth() && !f.openings().has(Opening.FLOW), "avoided, no more");
        foe.discard();
        h.succeed();
    }

    /** A dodge far from any blow earns nothing, and time only slows for who was there. */
    @GameTest(template = "empty")
    public static void slowedOnesLiveOneTickInThree(GameTestHelper h) {
        WanderingCultivator foe = still(h, 6.5, "sword");
        ServerPlayer p = player(h, 4.5, 4.5, 0, GameType.SURVIVAL);
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        ticks(f, 1);
        f.press(CombatInput.DODGE_LEFT);
        ticks(f, 3);
        check(h, !f.openings().has(Opening.FLOW), "nobody struck");
        ticks(f, 30);
        him.begin(blow(him, Signal.NONE));
        ticks(him, him.rules().strikes().getFirst().from() - 1);
        f.press(CombatInput.DODGE_BACK);
        ticks(him, 1);
        int age = him.action().age();
        ticks(him, 9);
        check(h, him.action().age() - age == 3, "nine ticks are three: " + (him.action().age() - age));
        foe.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ the weight of the blows

    @GameTest(template = "empty")
    public static void onlyGreatBlowsAreFelt(GameTestHelper h) {
        for (String style : java.util.List.of("sword", "spear", "gauntlets", "sword/swallow", "spear/dragon", "gauntlets/extremes")) {
            var rules = net.ctd.ctdmod.combat.style.CombatStyles.get(h.getLevel().registryAccess(), style);
            check(h, rules.isGreat(rules.heavy()) && rules.isGreat(rules.counter().orElseThrow()), style + " heavy and counter");
            check(h, rules.strikes().stream().noneMatch(rules::isGreat), style + " light ones are not");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aGuardHoldsAgainstTheAftermath(GameTestHelper h) {
        ServerPlayer p = player(h);
        WanderingCultivator foe = still(h, 6.5, "sword");
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        ticks(f, 1);
        him.press(CombatInput.GUARD);
        ticks(him, 10);
        f.openings().grant(Opening.COUNTER, 0);
        click(f);
        ticks(f, 6);
        check(h, him.action() instanceof net.ctd.ctdmod.combat.action.GuardAction, "still on guard, not " + him.action());
        foe.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ the secret technique

    @GameTest(template = "empty")
    public static void theSecretTechniqueRestsApart(GameTestHelper h) {
        ServerPlayer p = player(h);
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        check(h, !f.press(CombatInput.SECRET), "none without a style");
        learn(p, "sword/swallow");
        ticks(f, 1);
        TechniqueProfile first = f.rules().technique().orElseThrow(), secret = f.rules().secret().orElseThrow();
        check(h, secret.qi() > first.qi() && secret.rest() > first.rest(), "dearer");
        check(h, f.press(CombatInput.SECRET) && f.action() instanceof TechniqueAction, "it starts");
        ticks(f, secret.blow().length() + 1);
        check(h, f.tired(secret) > 0 && f.tired(first) == 0, "only the one that was done rests");
        check(h, !f.press(CombatInput.SECRET), "not twice");
        check(h, f.press(CombatInput.TECHNIQUE), "but the other one, yes");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void secretTechniquesReachWhoIsThere(GameTestHelper h) {
        int i = 0;
        for (String style : java.util.List.of("sword/swallow", "spear/dragon", "gauntlets/extremes")) {
            WanderingCultivator one = still(h, 6.5, style), other = still(h, 4.3, "sword");
            one.setPos(one.getX(), one.getY(), one.getZ() - 0.1);
            Fighter f = Fighter.of(one), him = Fighter.of(other);
            other.setYRot(0);
            one.setTarget(null);
            ServerPlayer p = player(h, 4.5, 4.3, 0, GameType.SURVIVAL);
            unprotected(p);
            float health = p.getHealth();
            f.beginTechnique(f.rules().secret().orElseThrow(), 0);
            for (int t = 0; t < 45 && p.getHealth() == health; t++) ticks(f, 1);
            check(h, p.getHealth() < health, style + " touches");
            one.discard();
            other.discard();
            p.discard();
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ how a string ends

    /** So many light blows, then the button held. */
    private static StrikeProfile end(GameTestHelper h, Fighter f, int blows) {
        for (int i = 0; i < blows; i++) {
            check(h, click(f), "blow " + i);
            ticks(f, ((StrikeAction) f.action()).profile().next());
        }
        f.press(CombatInput.STRIKE);
        ticks(f, 4);
        check(h, f.press(CombatInput.HEAVY), "held");
        StrikeProfile blow = ((StrikeAction) f.action()).profile();
        f.press(CombatInput.RELEASE);
        return blow;
    }

    @GameTest(template = "empty")
    public static void theLongerTheStringTheGreaterItsEnd(GameTestHelper h) {
        java.util.List<String> expected = java.util.List.of("heavy", "heavy", "ender_rise", "ender_repel", "ender_sweep", "ender_sweep");
        for (int blows = 0; blows < expected.size(); blows++) {
            Fighter f = Fighter.of(player(h));
            ticks(f, 1);
            String got = end(h, f, blows).movement();
            check(h, got.equals(expected.get(blows)), "after " + blows + ": " + got);
            f.body().discard();
        }
        h.succeed();
    }

    /** Gives this end of a string to someone two blocks ahead, and lets it land. */
    private static void give(Fighter f, StrikeProfile blow) {
        f.begin(StrikeAction.sudden(blow));
        ticks(f, blow.to());
    }

    @GameTest(template = "empty")
    public static void endersMoveWhoDoesNotGuard(GameTestHelper h) {
        ServerPlayer p = player(h);
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        WanderingCultivator foe = still(h, 6.5, "sword");
        Fighter him = Fighter.of(foe);
        give(f, f.rules().ending(2));
        check(h, foe.getDeltaMovement().y > 0.6 && him.action() instanceof TossedAction, "up: " + foe.getDeltaMovement() + " " + him.action());
        check(h, !him.press(CombatInput.STRIKE) && !him.press(CombatInput.GUARD), "helpless up there");
        foe.discard();
        foe = still(h, 6.5, "sword");
        give(f, f.rules().ending(3));
        check(h, foe.getDeltaMovement().z > 1, "away: " + foe.getDeltaMovement());
        foe.discard();
        foe = still(h, 6.5, "sword");
        WanderingCultivator behind = still(h, 2.5, "sword");
        give(f, f.rules().ending(4));
        check(h, foe.getHealth() < foe.getMaxHealth() && behind.getHealth() < behind.getMaxHealth(), "all around");
        foe.discard();
        behind.discard();
        foe = still(h, 6.5, "sword");
        him = Fighter.of(foe);
        him.press(CombatInput.GUARD);
        ticks(him, 10);
        give(f, f.rules().ending(2));
        check(h, foe.getDeltaMovement().y < 0.6 && !(him.action() instanceof TossedAction), "a guard holds");
        foe.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ in the air

    @GameTest(template = "empty")
    public static void oneFollowsWhoTheyThrewUp(GameTestHelper h) {
        ServerPlayer p = player(h);
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        check(h, !f.press(CombatInput.CHASE), "nobody to follow");
        WanderingCultivator foe = still(h, 6.5, "sword");
        give(f, f.rules().ending(2));
        check(h, f.openings().has(Opening.CHASE), "open");
        ticks(f, 1);
        check(h, f.press(CombatInput.CHASE) && f.action() instanceof ChaseAction && f.flight().isOn(), "gone after them");
        check(h, foe.getDeltaMovement().y > 0.3, "who waits up there: " + foe.getDeltaMovement());
        p.setOnGround(false);
        ticks(f, 5);
        for (int i = 0; i < 3; i++) {
            foe.invulnerableTime = 0;
            foe.setPos(p.getX(), p.getY(), p.getZ() + 2);
            foe.setDeltaMovement(0, -0.5, 0);
            float health = foe.getHealth();
            check(h, click(f), "blow in the air " + i);
            StrikeProfile blow = ((StrikeAction) f.action()).profile();
            check(h, blow.movement().startsWith("air_"), blow.movement());
            ticks(f, blow.next());
            check(h, foe.getHealth() == health - 6 && foe.getDeltaMovement().y > 0, "hurts as any other, and holds them: " + (health - foe.getHealth()) + " " + foe.getDeltaMovement());
        }
        check(h, !click(f), "three at most");
        foe.setPos(p.getX(), p.getY(), p.getZ() + 2);
        foe.invulnerableTime = 0;
        check(h, f.press(CombatInput.HEAVY) && ((StrikeAction) f.action()).profile().movement().equals("air_slam"), "the slam");
        f.press(CombatInput.RELEASE);
        ticks(f, 6);
        check(h, foe.getDeltaMovement().y < -1, "down: " + foe.getDeltaMovement());
        p.fallDistance = 9;
        ticks(f, 1);
        check(h, p.fallDistance == 0, "no harm from the fall");
        p.setOnGround(true);
        ticks(f, 1);
        check(h, !f.flight().isOn(), "landed");
        foe.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ the clash

    /** Both strike at once, from the front. */
    private static void meet(GameTestHelper h, Fighter f, Fighter him) {
        him.begin(new StrikeAction(him.rules().heavy(), Signal.GOLD, StrikeAction.Hold.NONE, 1, 0));
        f.begin(StrikeAction.sudden(f.rules().heavy()));
        for (int i = 0; i < f.rules().heavy().to() && !(f.action() instanceof ClashAction); i++) { ticks(f, 1); ticks(him, 1); }
        check(h, f.action() instanceof ClashAction && him.action() instanceof ClashAction, "locked: " + f.action() + " " + him.action());
    }

    @GameTest(template = "empty")
    public static void whoPushesOnTheBeatWins(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        WanderingCultivator foe = still(h, 6.5, "sword");
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        ticks(f, 1);
        meet(h, f, him);
        check(h, p.getHealth() == p.getMaxHealth() && foe.getHealth() == foe.getMaxHealth(), "nobody is hurt");
        int age = 0;
        for (; f.action() instanceof ClashAction clash && age < 60; age++) {
            if (clash.age() == Clash.BEAT * Clash.beat(clash.age()) && clash.age() > 0) click(f);
            ticks(f, 1);
            ticks(him, 1);
        }
        check(h, age > 25 && age < 40, "three beats: " + age);
        check(h, him.posture().value() < Posture.MAX - 40 && f.posture().value() == Posture.MAX, "the loser pays: " + him.posture().value());
        check(h, him.action() instanceof StaggerAction && foe.getDeltaMovement().z > 0.4, "and goes back: " + him.action() + foe.getDeltaMovement());
        foe.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void clicksOffTheBeatLose(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        WanderingCultivator foe = still(h, 6.5, "sword");
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        ticks(f, 1);
        meet(h, f, him);
        ticks(f, 4);
        for (int i = 0; i < 3; i++) click(f);
        ticks(f, 1);
        check(h, !(f.action() instanceof ClashAction) && f.posture().value() < Posture.MAX - 40, "lost: " + f.action() + " " + f.posture().value());
        foe.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nobodyPushesNobodyWins(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        WanderingCultivator foe = still(h, 6.5, "sword");
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        ticks(f, 1);
        meet(h, f, him);
        for (int i = 0; i < 46; i++) { ticks(f, 1); ticks(him, 1); }
        check(h, !(f.action() instanceof ClashAction) && !(him.action() instanceof ClashAction), "over");
        check(h, f.posture().value() == Posture.MAX && him.posture().value() == Posture.MAX, "at no cost");
        foe.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aLightBlowDoesNotLock(GameTestHelper h) {
        ServerPlayer p = player(h);
        WanderingCultivator foe = still(h, 6.5, "sword");
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        ticks(f, 1);
        him.begin(new StrikeAction(him.rules().heavy(), Signal.GOLD, StrikeAction.Hold.NONE, 1, 0));
        ticks(him, him.rules().heavy().from() - 3);
        f.begin(blow(f, Signal.NONE));
        ticks(f, 6);
        check(h, !(f.action() instanceof ClashAction) && foe.getHealth() < foe.getMaxHealth(), "it goes in");
        foe.discard();
        h.succeed();
    }
}
