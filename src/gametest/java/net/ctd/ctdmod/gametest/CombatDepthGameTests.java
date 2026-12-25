package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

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
import net.minecraft.world.entity.EntityType;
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
}
