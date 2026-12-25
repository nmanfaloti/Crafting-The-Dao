package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.combat.foe.Temperament;
import net.ctd.ctdmod.combat.WeaponTemper;
import net.ctd.ctdmod.combat.action.CombatAction;
import net.ctd.ctdmod.combat.action.FeintAction;
import net.ctd.ctdmod.combat.action.GuardAction;
import net.ctd.ctdmod.combat.action.RouseAction;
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

    // ------------------------------------------------------------------ the temperaments

    @GameTest(template = "empty")
    public static void aTemperamentIsWrittenAndKept(GameTestHelper h) {
        WanderingCultivator foe = still(h, 6.5, "sword");
        String plain = foe.getName().toString();
        foe.setTemperament(Temperament.CUNNING);
        check(h, !foe.getName().toString().equals(plain) && foe.getName().toString().contains("cunning"), "in the name: " + foe.getName());
        var tag = new net.minecraft.nbt.CompoundTag();
        foe.addAdditionalSaveData(tag);
        WanderingCultivator again = still(h, 2.5, "sword");
        again.readAdditionalSaveData(tag);
        check(h, again.temperament() == Temperament.CUNNING, "kept");
        java.util.Set<Temperament> seen = new java.util.HashSet<>();
        for (int i = 0; i < 60; i++) {
            again.finalizeSpawn(h.getLevel(), h.getLevel().getCurrentDifficultyAt(again.blockPosition()), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG, null);
            seen.add(again.temperament());
        }
        check(h, seen.size() == 3 && !seen.contains(Temperament.EVEN), "all three by chance: " + seen);
        foe.discard();
        again.discard();
        h.succeed();
    }

    /** Someone who can be fought for as long as it takes, and only stands there. */
    private static ServerPlayer target(GameTestHelper h, java.util.List<WanderingCultivator> foes) {
        ServerPlayer p = player(h, 4.5, 4.5, 0, GameType.SURVIVAL);
        h.onEachTick(() -> {
            foes.stream().filter(WanderingCultivator::isAlive).forEach(foe -> foe.setTarget(p));
            p.setHealth(p.getMaxHealth());
            Fighter.of(p).posture().set(Posture.MAX);
            p.teleportTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 0, 0)).x, p.getY(), h.absoluteVec(new net.minecraft.world.phys.Vec3(0, 0, 4.5)).z);
        });
        return p;
    }

    /** A blow that does not come has no signal, and another one comes right after. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void theCunningFeint(GameTestHelper h) {
        WanderingCultivator foe = cultivator(h, 4.5, 7, DuelSkill.EXPERT, "sword");
        foe.setTemperament(Temperament.CUNNING);
        target(h, java.util.List.of(foe));
        Fighter him = Fighter.of(foe);
        int[] since = {-1};
        boolean[] struck = new boolean[1];
        h.onEachTick(() -> {
            if (him.action() instanceof FeintAction) since[0] = 0;
            else if (since[0] >= 0 && !struck[0]) { since[0]++; struck[0] = him.action() instanceof StrikeAction s && s.signal() == Signal.PLAIN; }
        });
        h.succeedWhen(() -> {
            check(h, struck[0], "no feint yet");
            check(h, since[0] <= 40, "the real one is late: " + since[0]);
            foe.discard();
        });
    }

    /** The first blow of an attack can be seen long enough to be deflected, whatever the weapon; the less they know, the longer. */
    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void aPlainBlowIsSeenComing(GameTestHelper h) {
        java.util.List<DuelSkill> skills = java.util.List.of(DuelSkill.DISCIPLE, DuelSkill.EXPERT, DuelSkill.MASTER);
        int[] least = {12, 10, 8};
        java.util.List<WanderingCultivator> foes = new java.util.ArrayList<>();
        int[] seen = new int[3];
        boolean[] fell = new boolean[3];
        CombatAction[] last = new CombatAction[3];
        boolean[] first = new boolean[3];
        for (int i = 0; i < 3; i++) foes.add(cultivator(h, 1.5 + 3 * i, 7, skills.get(i), "gauntlets"));
        target(h, foes);
        h.onEachTick(() -> {
            for (int i = 0; i < 3; i++) {
                CombatAction now = Fighter.of(foes.get(i)).action();
                if (now != last[i]) {
                    first[i] = now instanceof StrikeAction strike && strike.signal() == Signal.PLAIN && !(last[i] instanceof StrikeAction);
                    seen[i] = 0;
                }
                last[i] = now;
                if (first[i] && now instanceof StrikeAction strike) {
                    if (strike.age() < strike.profile().from()) seen[i]++;
                    else {
                        check(h, seen[i] >= least[i] - 1, skills.get(i) + " strikes after " + seen[i]);
                        fell[i] = true;
                        first[i] = false;
                    }
                }
            }
        });
        h.succeedWhen(() -> {
            check(h, fell[0] && fell[1] && fell[2], "not all have struck");
            foes.forEach(WanderingCultivator::discard);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 800)
    public static void thePatientWaitOnGuard(GameTestHelper h) {
        WanderingCultivator foe = cultivator(h, 4.5, 7, DuelSkill.DISCIPLE, "sword");
        foe.setTemperament(Temperament.PATIENT);
        target(h, java.util.List.of(foe));
        int[] guarded = new int[1];
        boolean[] struck = new boolean[1];
        h.onEachTick(() -> {
            CombatAction now = Fighter.of(foe).action();
            if (now instanceof GuardAction) guarded[0]++;
            struck[0] |= now instanceof StrikeAction;
        });
        h.succeedWhen(() -> {
            check(h, guarded[0] > 25 && struck[0], "guards while nobody strikes " + guarded[0] + ", but attacks in the end " + struck[0]);
            foe.discard();
        });
    }

    // ------------------------------------------------------------------ several at once

    private static void together(GameTestHelper h, int many, int atOnce) {
        java.util.List<WanderingCultivator> foes = new java.util.ArrayList<>();
        for (int i = 0; i < many; i++) foes.add(cultivator(h, 2.5 + 4 * (i % 2), 2.5 + 4 * (i / 2), DuelSkill.DISCIPLE, "sword"));
        target(h, foes);
        java.util.Set<WanderingCultivator> who = new java.util.HashSet<>();
        int[] most = new int[1];
        h.onEachTick(() -> {
            var now = foes.stream().filter(foe -> Fighter.of(foe).action() instanceof StrikeAction).toList();
            most[0] = Math.max(most[0], now.size());
            who.addAll(now);
        });
        h.runAfterDelay(500, () -> {
            check(h, most[0] <= atOnce, "too many at once: " + most[0]);
            check(h, who.size() == many, "each has their turn: " + who.size());
            foes.forEach(net.minecraft.world.entity.Entity::discard);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "duels", timeoutTicks = 600)
    public static void threeAttackOneAfterTheOther(GameTestHelper h) { together(h, 3, 1); }

    @GameTest(template = "empty", batch = "duels", timeoutTicks = 600)
    public static void fourAttackTwoByTwo(GameTestHelper h) { together(h, 4, 2); }

    // ------------------------------------------------------------------ the second half of a master

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aMasterLightsTheirWeaponAtHalfHealth(GameTestHelper h) {
        WanderingCultivator foe = cultivator(h, 4.5, 6.5, DuelSkill.MASTER, "sword/swallow");
        ServerPlayer p = target(h, java.util.List.of(foe));
        Fighter him = Fighter.of(foe);
        h.runAfterDelay(5, () -> check(h, !foe.isRoused(), "not before"));
        boolean[] roused = new boolean[1], untouched = new boolean[1];
        h.onEachTick(() -> {
            if (h.getTick() > 6 && !roused[0]) foe.setHealth(foe.getMaxHealth() * 0.4f);
            if (him.action() instanceof RouseAction) { roused[0] = true; untouched[0] = him.isUntouched(); }
        });
        h.succeedWhen(() -> {
            check(h, roused[0] && untouched[0], "they stop, and nothing touches them");
            check(h, !(him.action() instanceof RouseAction) && foe.isRoused() && WeaponTemper.on(foe) != null, "then their weapon burns");
            foe.discard();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void onlyMastersHaveASecondHalf(GameTestHelper h) {
        WanderingCultivator foe = cultivator(h, 4.5, 6.5, DuelSkill.EXPERT, "sword");
        target(h, java.util.List.of(foe));
        foe.setHealth(4);
        h.runAfterDelay(60, () -> {
            check(h, !foe.isRoused() && WeaponTemper.on(foe) == null, "an expert goes on as before");
            foe.discard();
            h.succeed();
        });
    }
}
