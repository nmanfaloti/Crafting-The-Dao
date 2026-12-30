package net.ctd.ctdmod.gametest;

import java.io.InputStreamReader;
import java.util.*;

import com.google.gson.*;

import net.ctd.ctdmod.combat.*;
import net.ctd.ctdmod.combat.action.*;
import net.ctd.ctdmod.combat.foe.*;
import net.ctd.ctdmod.combat.style.*;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.*;

/** The rules of the fight: blows, guard, deflection, dodge and posture. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class CombatGameTests {
    static void check(GameTestHelper h, boolean ok, String what) { if (!ok) h.fail(what); }

    static ServerPlayer player(GameTestHelper h, double x, double z, float yaw, GameType mode) {
        // as on any server, unlike the one of the tests
        h.getLevel().getServer().setPvpAllowed(true);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(mode);
        Vec3 v = h.absoluteVec(new Vec3(x, 2, z));
        p.moveTo(v.x, v.y, v.z, yaw, 0);
        p.setYHeadRot(yaw);
        p.setOnGround(true);
        // what the sword gives, that only a player who is ticked receives
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(6);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        Fighter.of(p).tick(true);
        return p;
    }

    /** Nothing hurts a player who has just come into the world: time passes for those who are ticked, not for these. */
    static void unprotected(ServerPlayer p) {
        try {
            var time = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            time.setAccessible(true);
            time.setInt(p, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static ServerPlayer player(GameTestHelper h) { return player(h, 4.5, 4.5, 0, GameType.SURVIVAL); }

    static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, Entity from, double x, double z) {
        T mob = type.create(h.getLevel());
        mob.moveTo(from.getX() + x, from.getY(), from.getZ() + z, 180, 0);
        mob.setNoAi(true);
        h.getLevel().addFreshEntity(mob);
        return mob;
    }

    static void ticks(Fighter f, int n) { for (int i = 0; i < n; i++) f.tick(true); }

    /** A short press of the left button. */
    static boolean click(Fighter f) {
        boolean done = f.press(CombatInput.STRIKE);
        f.press(CombatInput.RELEASE);
        return done;
    }

    static String movement(Fighter f) {
        String last = "";
        for (Fighter.Shown s = f.nextShown(); s != null; s = f.nextShown()) if (!s.cue().movement().isEmpty()) last = s.cue().movement();
        return last;
    }

    static StrikeAction blow(Fighter f, Signal signal) { return new StrikeAction(f.rules().strikes().get(0), signal, StrikeAction.Hold.NONE, 1, 0); }

    @GameTest(template = "empty")
    public static void nobodyFightsAsleep(GameTestHelper h) {
        ServerPlayer p = player(h);
        Fighter f = Fighter.of(p);
        p.startSleeping(p.blockPosition());
        f.tick(true);
        check(h, !f.isFree(), "asleep is not free to fight");
        for (CombatInput input : CombatInput.values()) {
            f.press(input);
            f.tick(true);
            check(h, f.action() == null, input + " did something asleep");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void bladeHurtsWhenItPassesAndOnce(GameTestHelper h) {
        ServerPlayer p = player(h);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        Fighter f = Fighter.of(p);
        StrikeProfile first = f.rules().strikes().get(0);
        check(h, click(f), "strike");
        ticks(f, first.from() - 1);
        check(h, husk.getHealth() == husk.getMaxHealth(), "not before the blade");
        ticks(f, first.length());
        float lost = husk.getMaxHealth() - husk.getHealth();
        check(h, Math.abs(lost - 6) < 0.01, "the damage of an iron sword, once, was " + lost);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyBlowOfTheComboHurts(GameTestHelper h) {
        ServerPlayer p = player(h);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
        husk.setHealth(100);
        Fighter f = Fighter.of(p);
        List<String> seen = new ArrayList<>();
        click(f);
        for (int i = 0; i < 48; i++) {                       // clicks as fast as a hand can
            String m = movement(f);
            if (!m.isEmpty()) seen.add(m);
            f.tick(true);
            husk.invulnerableTime = Math.max(0, husk.invulnerableTime - 1);
            click(f);
        }
        check(h, seen.equals(List.of("strike_1", "strike_2", "strike_3", "strike_4")), "one blow after the other: " + seen);
        check(h, Math.abs(100 - husk.getHealth() - 24) < 0.01, "four whole blows, not " + (100 - husk.getHealth()));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nervousClickIsNotASecondBlow(GameTestHelper h) {
        Fighter f = Fighter.of(player(h));
        click(f);
        check(h, !click(f), "ignored at once");
        ticks(f, 22);
        check(h, f.action() == null, "only one blow");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void swordOfTheInventoryHangsOnTheBack(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getInventory().setItem(20, new ItemStack(Items.DIAMOND_SWORD));
        check(h, SwordOnBack.of(p).isEmpty(), "nothing on the back while a sword is in hand");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        check(h, SwordOnBack.of(p).is(Items.DIAMOND_SWORD), "the sword of the bag");
        p.getInventory().setItem(4, new ItemStack(Items.IRON_SWORD));
        check(h, SwordOnBack.of(p).is(Items.IRON_SWORD), "the one of the bar first");
        p.getInventory().clearContent();
        check(h, SwordOnBack.of(p).isEmpty(), "no sword");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void lastBlowSweepsBothSides(GameTestHelper h) {
        ServerPlayer p = player(h);
        Husk left = mob(h, EntityType.HUSK, p, 2, 1), right = mob(h, EntityType.HUSK, p, -2, 1);
        Fighter f = Fighter.of(p);
        StrikeProfile last = f.rules().strikes().getLast();
        Set<Entity> struck = new HashSet<>();
        Blows.sweep(f, StrikeAction.light(last), last.sweepAt(0), last.sweepAt(last.to() - last.from() + 1), struck);
        check(h, struck.contains(left) && struck.contains(right), "both are touched, not " + struck);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sweepSparesCattleAndBack(GameTestHelper h) {
        ServerPlayer p = player(h);
        var cow = mob(h, EntityType.COW, p, 1.8, 1.4);
        Husk ahead = mob(h, EntityType.HUSK, p, -1.4, 1.8), behind = mob(h, EntityType.HUSK, p, 0, -2);
        Fighter f = Fighter.of(p);
        click(f);
        ticks(f, 10);
        check(h, ahead.getHealth() < ahead.getMaxHealth(), "ahead");
        check(h, behind.getHealth() == behind.getMaxHealth(), "behind");
        check(h, cow.getHealth() == cow.getMaxHealth(), "cow");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void heldButtonGathersAHeavyBlow(GameTestHelper h) {
        Fighter f = Fighter.of(player(h));
        f.press(CombatInput.STRIKE);
        ticks(f, 3);
        check(h, f.press(CombatInput.HEAVY), "heavy");
        ticks(f, 15);
        check(h, "heavy".equals(movement(f)) && f.action().age() < f.rules().heavy().from(), "waits");
        f.press(CombatInput.RELEASE);
        ticks(f, 3);
        check(h, ((StrikeAction) f.action()).posture() > f.rules().heavy().posture(), "gathers");
        check(h, f.action().age() >= f.rules().heavy().from(), "falls");
        h.succeed();
    }

    /** At any place of the combo, and even if the message of the button comes late, no light blow lands before the heavy one. */
    @GameTest(template = "empty")
    public static void heavyBlowComesWithoutALightOne(GameTestHelper h) {
        ServerPlayer p = player(h);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
        Fighter f = Fighter.of(p);
        for (int before = 0; before < f.rules().strikes().size(); before++) {
            for (int i = 0; i < before; i++) {
                check(h, click(f), "blow " + i);
                ticks(f, f.rules().strikes().get(i).next());
            }
            husk.setHealth(100);
            f.press(CombatInput.STRIKE);
            ticks(f, 6);
            check(h, husk.getHealth() == 100, "nothing lands while the button is down, blow " + (before + 1));
            check(h, f.press(CombatInput.HEAVY), "heavy");
            StrikeProfile ending = f.rules().ending(before);
            check(h, ending.movement().equals(movement(f)), "at once, after " + before);
            f.press(CombatInput.RELEASE);
            husk.invulnerableTime = 0;
            ticks(f, ending.length() + 1);
            husk.moveTo(p.getX(), p.getY(), p.getZ() + 2);
            check(h, husk.getHealth() < 100, "the heavy blow lands");
            check(h, f.action() == null, "over");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void guardCoversTheFrontOnly(GameTestHelper h) {
        ServerPlayer p = player(h);
        Fighter f = Fighter.of(p);
        Husk ahead = mob(h, EntityType.HUSK, p, 0, 2), behind = mob(h, EntityType.HUSK, p, 0, -2);
        f.press(CombatInput.GUARD);
        ticks(f, 10);
        Incoming front = Incoming.of(p.damageSources().mobAttack(ahead), 6), back = Incoming.of(p.damageSources().mobAttack(behind), 6);
        check(h, Defence.receive(f, front) == Defence.Outcome.GUARDED, "front");
        check(h, f.posture().value() < Posture.MAX, "costs posture");
        check(h, Defence.receive(f, back) == Defence.Outcome.RECEIVED, "back");
        check(h, Defence.receive(f, Incoming.of(p.damageSources().lava(), 4)) == Defence.Outcome.RECEIVED, "lava");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void deflectionHasAWindow(GameTestHelper h) {
        ServerPlayer p = player(h);
        Fighter f = Fighter.of(p);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        Incoming blow = Incoming.of(p.damageSources().mobAttack(husk), 6);
        f.press(CombatInput.GUARD);
        ticks(f, 2);
        check(h, Defence.receive(f, blow) == Defence.Outcome.DEFLECTED, "in time");
        check(h, husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the monster staggers");
        check(h, f.posture().value() == Posture.MAX, "no posture lost");
        ticks(f, 10);
        check(h, Defence.receive(f, blow) == Defence.Outcome.GUARDED, "too late");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void hammeringTheGuardClosesTheWindow(GameTestHelper h) {
        Fighter f = Fighter.of(player(h));
        for (int i = 0; i < 4; i++) {
            f.press(CombatInput.GUARD);
            ticks(f, 1);
            if (i < 3) { f.press(CombatInput.UNGUARD); ticks(f, 2); }
        }
        check(h, !f.isDeflecting(), "closed");
        f.press(CombatInput.UNGUARD);
        ticks(f, 16);
        f.press(CombatInput.GUARD);
        ticks(f, 1);
        check(h, f.isDeflecting(), "open again after a pause");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void goldHasToBeDodged(GameTestHelper h) {
        ServerPlayer p = player(h), q = player(h, 4.5, 6.5, 180, GameType.SURVIVAL);
        Fighter f = Fighter.of(p);
        Incoming gold = Incoming.of(q, blow(Fighter.of(q), Signal.GOLD));
        f.press(CombatInput.GUARD);
        ticks(f, 1);
        check(h, Defence.receive(f, gold) == Defence.Outcome.RECEIVED, "neither guard nor deflection");
        check(h, f.press(CombatInput.DODGE_BACK), "dodge");
        ticks(f, 3);
        check(h, Defence.receive(f, gold) == Defence.Outcome.DODGED, "dodged");
        check(h, Defence.receive(f, Incoming.of(p.damageSources().fall(), 5)) == Defence.Outcome.RECEIVED, "a fall is not");
        ticks(f, 9);
        check(h, f.press(CombatInput.DODGE_LEFT), "twice");
        ticks(f, 12);
        check(h, !f.press(CombatInput.DODGE_LEFT), "then a pause");
        ticks(f, 30);
        check(h, f.press(CombatInput.DODGE_LEFT), "and again");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void postureBreaksOnceAndComesBack(GameTestHelper h) {
        Fighter f = Fighter.of(player(h));
        check(h, !f.losePosture(60), "holds");
        check(h, f.losePosture(60) && f.isBroken(), "breaks");
        check(h, !f.losePosture(60) && !click(f) && !f.press(CombatInput.GUARD), "nothing more meanwhile");
        ticks(f, 31);
        check(h, !f.isBroken() && f.posture().value() == Posture.MAX, "stands again");
        check(h, !f.losePosture(200), "spared for a moment");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void deflectedFighterLosesPosture(GameTestHelper h) {
        ServerPlayer p = player(h), q = player(h, 4.5, 6.5, 180, GameType.SURVIVAL);
        Fighter f = Fighter.of(p), g = Fighter.of(q);
        for (int i = 0; i < 6 && !g.isBroken(); i++) {
            f.press(CombatInput.GUARD);
            ticks(f, 1);
            check(h, Defence.receive(f, Incoming.of(q, blow(g, Signal.NONE))) == Defence.Outcome.DEFLECTED, "deflected " + i);
            f.press(CombatInput.UNGUARD);
            ticks(f, 16);
        }
        check(h, g.isBroken(), "broken by deflections");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void teamIsSpared(GameTestHelper h) {
        ServerPlayer p = player(h), q = player(h, 4.5, 6.3, 180, GameType.SURVIVAL);
        var board = h.getLevel().getScoreboard();
        var team = board.addPlayerTeam("ctd_combat_test");
        team.setAllowFriendlyFire(false);
        board.addPlayerToTeam(p.getScoreboardName(), team);
        board.addPlayerToTeam(q.getScoreboardName(), team);
        Fighter f = Fighter.of(p);
        click(f);
        ticks(f, 10);
        boolean spared = q.getHealth() == q.getMaxHealth() && Fighter.of(q).posture().value() == Posture.MAX;
        board.removePlayerTeam(team);
        check(h, spared, "a friend is neither hurt nor shaken");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void deflectedArrowGoesBack(GameTestHelper h) {
        ServerPlayer p = player(h);
        Fighter f = Fighter.of(p);
        Husk archer = mob(h, EntityType.HUSK, p, 0, 3);
        Arrow arrow = new Arrow(h.getLevel(), archer, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
        arrow.setPos(p.getX(), p.getEyeY() - 0.2, p.getZ() + 1);
        arrow.setDeltaMovement(0, 0, -1.5);
        f.press(CombatInput.GUARD);
        ticks(f, 1);
        check(h, EventHooks.onProjectileImpact(arrow, new EntityHitResult(p)), "does not hit");
        check(h, arrow.getDeltaMovement().z > 1.4 && arrow.getOwner() == p, "goes back: " + arrow.getDeltaMovement());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void anotherItemEndsEverything(GameTestHelper h) {
        ServerPlayer p = player(h);
        Fighter f = Fighter.of(p);
        f.press(CombatInput.GUARD);
        ticks(f, 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        ticks(f, 1);
        check(h, f.action() == null && !f.isFree() && !click(f), "nothing left");
        f.press(CombatInput.UNGUARD);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        ticks(f, 1);
        check(h, f.action() == null && click(f), "fights again");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dummyStrikesAndHardlyHurts(GameTestHelper h) {
        BlockPos at = new BlockPos(4, 2, 6);
        h.setBlock(at, CTDBlocks.TRAINING_DUMMY.block());
        ServerPlayer p = player(h);
        TrainingDummyBlockEntity base = (TrainingDummyBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(at));
        unprotected(p);
        base.set(DummyBlows.PLAIN, DummyRhythm.FAST);
        h.setBlock(at.west(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(90, () -> {
            check(h, base.dummy() != null && base.dummy().isAlive(), "stands");
            check(h, Fighter.of(p).posture().value() < Posture.MAX, "touches");
            float lost = p.getMaxHealth() - p.getHealth();
            check(h, lost >= 1 && lost <= 6 && lost == Math.round(lost), "half a heart each time: " + lost);
            hitsAsItShould(h, p, base.dummy());
            base.dummy().hurt(p.damageSources().playerAttack(p), 7);
            check(h, base.dummy().lastDamage() > 0 && base.dummy().getHealth() == base.dummy().getMaxHealth(), "shows and forgets");
            TrainingDummy dummy = base.dummy();
            h.destroyBlock(at);
            check(h, dummy.isRemoved(), "goes with its block");
            h.succeed();
        });
    }

    /** Received, guarded, deflected, and by someone who has nothing left to lose. */
    private static void hitsAsItShould(GameTestHelper h, ServerPlayer p, TrainingDummy dummy) {
        Fighter f = Fighter.of(p);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, dummy.getEyePosition());
        StrikeAction blow = blow(Fighter.of(dummy), Signal.NONE);
        p.setHealth(20);
        f.press(CombatInput.GUARD);
        ticks(f, 1);
        dummy.hit(p, blow);
        check(h, p.getHealth() == 20, "deflected, it does nothing");
        ticks(f, 20);
        dummy.hit(p, blow);
        check(h, p.getHealth() < 20 && p.getHealth() > 19, "guarded, it hurts less: " + p.getHealth());
        f.press(CombatInput.UNGUARD);
        ticks(f, 20);
        p.setHealth(1);
        dummy.hit(p, blow);
        check(h, p.getHealth() == 1, "it never kills");
        p.setHealth(20);
        p.setGameMode(GameType.CREATIVE);
        f.posture().set(Posture.MAX);
        dummy.hit(p, blow);
        check(h, p.getHealth() == 20 && f.posture().value() < Posture.MAX, "felt in creative too");
    }

    /** What a player sees of their posture comes back when the real one does, neither before nor in jerks. */
    @GameTest(template = "empty")
    public static void postureShownFollowsTheRealOne(GameTestHelper h) {
        Posture real = new Posture();
        Posture shown = new Posture();
        for (int i = 0; i < 60; i++) {
            real.tick(1);
            shown.tick(1);
        }
        real.lose(30);
        shown.follow(real.value());
        for (int i = 0; i < 60; i++) {
            real.tick(1);
            shown.tick(1);
            check(h, real.value() == shown.value(), "at " + i + ": " + shown.value() + " for " + real.value());
        }
        shown.tick(1);
        shown.follow(real.value());
        float before = shown.value();
        shown.tick(1);
        check(h, shown.value() > before, "a tick ahead, it still comes back");
        h.succeed();
    }

    /** Without redstone it does nothing, and only someone near changes what it does. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dummySleepsWithoutRedstone(GameTestHelper h) {
        BlockPos at = new BlockPos(4, 2, 6);
        h.setBlock(at, CTDBlocks.TRAINING_DUMMY.block());
        ServerPlayer p = player(h);
        unprotected(p);
        TrainingDummyBlockEntity base = (TrainingDummyBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(at));
        var wanted = new net.ctd.ctdmod.network.DummySettingsPayload(h.absolutePos(at), DummyBlows.GOLD, DummyRhythm.FAST);
        ServerPlayer far = player(h, 4.5, 40, 0, GameType.SURVIVAL);
        wanted.handle(far);
        check(h, base.blows() == DummyBlows.PLAIN, "not from afar");
        wanted.handle(p);
        check(h, base.blows() == DummyBlows.GOLD && base.rhythm() == DummyRhythm.FAST, "set");
        h.runAfterDelay(80, () -> {
            check(h, !base.isAwake() && p.getHealth() == p.getMaxHealth() && Fighter.of(p).posture().value() == Posture.MAX, "asleep");
            h.setBlock(at.west(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
            h.runAfterDelay(70, () -> {
                check(h, base.isAwake() && p.getHealth() < p.getMaxHealth(), "awake");
                h.destroyBlock(at);
                h.succeed();
            });
        });
    }

    /** It never walks: nothing else would stop the steps that a blow gives to its legs. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void dummyStopsShaking(GameTestHelper h) {
        BlockPos at = new BlockPos(4, 2, 6);
        h.setBlock(at, CTDBlocks.TRAINING_DUMMY.block());
        TrainingDummyBlockEntity base = (TrainingDummyBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(at));
        h.runAfterDelay(5, () -> base.dummy().walkAnimation.setSpeed(1.5f));
        h.runAfterDelay(40, () -> {
            check(h, base.dummy().walkAnimation.speed() < 0.01f, "still shakes: " + base.dummy().walkAnimation.speed());
            h.destroyBlock(at);
            h.succeed();
        });
    }

    /** Even a blow that would kill ten times leaves a player alive, and only one can give it. */
    @GameTest(template = "empty")
    public static void executionBetweenPlayersSparesLife(GameTestHelper h) {
        ServerPlayer p = player(h), q = player(h, 4.5, 6.3, 180, GameType.SURVIVAL), other = player(h, 5.5, 6.3, 90, GameType.SURVIVAL);
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(500);
        Fighter f = Fighter.of(p), g = Fighter.of(q);
        click(f);
        check(h, f.action() instanceof StrikeAction, "someone who stands is only struck");
        ticks(f, 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        ticks(f, 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        ticks(f, 1);
        unprotected(q);
        g.breakFor(30);
        check(h, click(f) && f.action() instanceof ExecutionAction && g.action() instanceof ExecutedAction, "executes");
        check(h, Defence.receive(f, Incoming.of(other, blow(Fighter.of(other), Signal.GOLD))) == Defence.Outcome.DODGED, "nothing touches who executes");
        check(h, Executions.victim(Fighter.of(other)) == null, "one at a time");
        ticks(f, 8);
        check(h, q.isAlive() && q.getHealth() == 1, "half a heart is left: " + q.getHealth());
        ticks(f, 40);
        ticks(g, 40);
        check(h, f.action() == null && !g.isBroken() && g.posture().value() == Posture.MAX, "both are free again");
        check(h, !g.losePosture(200), "spared for a moment");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void friendIsNotExecuted(GameTestHelper h) {
        ServerPlayer p = player(h), q = player(h, 4.5, 6.3, 180, GameType.SURVIVAL);
        var board = h.getLevel().getScoreboard();
        var team = board.addPlayerTeam("ctd_execution_test");
        team.setAllowFriendlyFire(false);
        board.addPlayerToTeam(p.getScoreboardName(), team);
        board.addPlayerToTeam(q.getScoreboardName(), team);
        Fighter.of(q).breakFor(30);
        boolean spared = Executions.victim(Fighter.of(p)) == null;
        board.removePlayerTeam(team);
        check(h, spared, "a friend is left alone");
        check(h, Executions.victim(Fighter.of(p)) == Fighter.of(q), "an enemy is not");
        p.setYRot(180);
        check(h, Executions.victim(Fighter.of(p)) == null, "nor someone behind");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void executionIsWorthSeveralBlows(GameTestHelper h) {
        BlockPos at = new BlockPos(4, 2, 6);
        h.setBlock(at, CTDBlocks.TRAINING_DUMMY.block());
        ServerPlayer p = player(h);
        TrainingDummyBlockEntity base = (TrainingDummyBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(at));
        h.runAfterDelay(5, () -> {
            Fighter f = Fighter.of(p);
            click(f);
            ticks(f, 24);
            float blow = base.dummy().lastDamage();
            check(h, blow > 0 && f.action() == null, "a blow: " + blow);
            Fighter.of(base.dummy()).breakFor(60);
            click(f);
            ticks(f, 10);
            float worth = f.rules().execution().damage();
            check(h, Math.abs(base.dummy().lastDamage() - blow * worth) < 0.01, "worth " + worth + " blows: " + base.dummy().lastDamage() + " after " + blow);
            h.destroyBlock(at);
            h.succeed();
        });
    }

    /** The rules and the movements are two files: they must tell the same times. */
    @GameTest(template = "empty")
    public static void blowsFollowTheirMovements(GameTestHelper h) {
        var styles = h.getLevel().registryAccess().registryOrThrow(net.ctd.ctdmod.core.definition.CTDRegistries.COMBAT_STYLE);
        check(h, styles.size() >= 2, "the styles are there");
        styles.entrySet().forEach(entry -> {
            String name = entry.getKey().location().getPath();
            CombatStyle style = entry.getValue();
            List<StrikeProfile> all = new ArrayList<>(style.strikes());
            all.add(style.heavy());
            all.add(style.counter().orElseThrow());
            style.enders().forEach(ender -> all.add(ender.blow()));
            all.addAll(style.aerial().orElseThrow().strikes());
            all.add(style.aerial().orElseThrow().slam());
            List<TechniqueProfile> techniques = java.util.stream.Stream.of(style.technique(), style.secret()).flatMap(java.util.Optional::stream)
                    .flatMap(one -> one.boon().orElse(null) instanceof net.ctd.ctdmod.combat.boon.MountainProfile mountain ? java.util.stream.Stream.of(one, mountain.finale())
                            : one.boon().orElse(null) instanceof net.ctd.ctdmod.combat.boon.ReplyProfile reply ? java.util.stream.Stream.of(one, reply.finale()) : java.util.stream.Stream.of(one)).toList();
            techniques.forEach(technique -> all.add(technique.blow()));
            for (StrikeProfile blow : all) {
                JsonObject json = movement(h, name, blow.movement());
                String what = name + "/" + blow.movement();
                check(h, Math.abs(json.get("cut_from").getAsFloat() * 20 - blow.from()) <= 1, what + " starts to cut");
                check(h, Math.abs(json.get("cut_to").getAsFloat() * 20 - blow.to()) <= 1, what + " stops cutting");
                check(h, techniques.stream().anyMatch(technique -> technique.blow() == blow)
                        || Math.abs(json.get("rest").getAsFloat() * 20 - blow.next()) <= 1, what + " leaves room for the next");
            }
            techniques.stream().filter(technique -> !technique.tremors().isEmpty()).forEach(technique -> {
                List<JsonObject> quakes = new ArrayList<>();
                movement(h, name, technique.blow().movement()).getAsJsonArray("shocks").forEach(shock -> {
                    if (shock.getAsJsonObject().get("kind").getAsString().equals("quake")) quakes.add(shock.getAsJsonObject());
                });
                check(h, quakes.size() == technique.tremors().size(), name + " hurts where the ground is seen to break");
                for (int i = 0; i < quakes.size(); i++) {
                    Tremor tremor = technique.tremors().get(i);
                    JsonObject quake = quakes.get(i);
                    check(h, Math.abs(quake.get("at").getAsFloat() * 20 - tremor.at()) <= 1 && quake.get("ahead").getAsFloat() == tremor.ahead()
                            && quake.get("size").getAsFloat() == tremor.size(), name + " tremor " + i);
                }
            });
            for (String side : List.of(style.execution().movement(), style.execution().victim())) {
                JsonObject json = movement(h, name, side);
                float ticks = (json.getAsJsonArray("hips").size() - 1) / json.get("rate").getAsFloat() * 20;
                check(h, Math.abs(ticks - style.execution().length()) <= 1, side + " lasts as long as the scene: " + ticks);
            }
            for (String common : List.of("stance", "guard", "guard_hit", "deflect_1", "deflect_2", "broken", "dodge_front", "dodge_back", "dodge_left", "dodge_right", "chase", "tossed", "clash", "rouse")) movement(h, name, common);
        });
        h.succeed();
    }

    /** That of the style, or of its weapon. */
    static JsonObject movement(GameTestHelper h, String style, String name) {
        String folder = "/assets/ctdmod/combat_anim/";
        var own = CombatGameTests.class.getResourceAsStream(folder + style + "/" + name + ".json");
        var in = own != null ? own : CombatGameTests.class.getResourceAsStream(folder + CombatStyles.weapon(style) + "/" + name + ".json");
        check(h, in != null, "movement " + style + "/" + name);
        return JsonParser.parseReader(new InputStreamReader(in)).getAsJsonObject();
    }

    static final String SWALLOW = "sword/swallow";

    @GameTest(template = "empty")
    public static void aLearnedStyleIsTakenAndLeft(GameTestHelper h) {
        ServerPlayer p = player(h);
        Fighter f = Fighter.of(p);
        check(h, f.style().equals("sword"), "plain at first");
        check(h, StyleKnowledge.of(p).using(SWALLOW).equals(StyleKnowledge.of(p)), "an unknown style cannot be used");
        StyleKnowledge.set(p, PlayerStyles.NONE.with(SWALLOW));
        ticks(f, 1);
        check(h, f.style().equals(SWALLOW) && f.rules().strikes().size() == 5, "the learned style");
        click(f);
        StyleKnowledge.set(p, StyleKnowledge.of(p).using("sword"));
        ticks(f, 1);
        check(h, f.style().equals(SWALLOW), "a blow under way keeps its style");
        ticks(f, 30);
        check(h, f.style().equals("sword") && StyleKnowledge.of(p).knows(SWALLOW), "plain again, and still learned");
        StyleKnowledge.set(p, new PlayerStyles(List.of("sword/gone"), Map.of("sword", "sword/gone")));
        ticks(f, 1);
        check(h, f.style().equals("sword"), "a style that no longer exists is plain");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void stylesAreKeptOnDeath(GameTestHelper h) {
        var codec = PlayerStyles.CODEC;
        PlayerStyles styles = PlayerStyles.NONE.with(SWALLOW);
        var saved = codec.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, styles).getOrThrow();
        check(h, codec.parse(com.mojang.serialization.JsonOps.INSTANCE, saved).getOrThrow().equals(styles), "saved and read again");
        ServerPlayer p = player(h);
        StyleKnowledge.set(p, styles);
        ServerPlayer again = player(h);
        again.restoreFrom(p, false);
        net.neoforged.neoforge.event.EventHooks.onPlayerClone(again, p, true);
        check(h, StyleKnowledge.of(again).equals(styles), "kept after death");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theTechniqueCutsThoseItCrossesAfterwards(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 1.5, 0, GameType.SURVIVAL);
        StyleKnowledge.set(p, PlayerStyles.NONE.with(SWALLOW));
        Husk near = mob(h, EntityType.HUSK, p, 0, 2), far = mob(h, EntityType.HUSK, p, 0.5, 4.4), aside = mob(h, EntityType.HUSK, p, 4, 2);
        for (Husk husk : List.of(near, far)) sturdy(husk);
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        check(h, f.press(CombatInput.TECHNIQUE), "the technique");
        check(h, hits(f, near, technique.strike() - 1) == 3, "three cuts before it goes through");
        check(h, far.getHealth() == far.getMaxHealth(), "not yet");
        float before = near.getHealth();
        ticks(f, 1);
        check(h, near.getHealth() < before, "the last one");
        check(h, near.getHealth() < near.getMaxHealth() && far.getHealth() < far.getMaxHealth(), "all those on the way");
        check(h, aside.getHealth() == aside.getMaxHealth(), "not those aside");
        ticks(f, technique.blow().length());
        check(h, f.action() == null && !f.press(CombatInput.TECHNIQUE), "it needs rest");
        ticks(f, technique.rest());
        check(h, f.press(CombatInput.TECHNIQUE), "ready again");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theTechniqueStopsAtWallsAndCostsQi(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 1.5, 0, GameType.SURVIVAL);
        StyleKnowledge.set(p, PlayerStyles.NONE.with(SWALLOW));
        Husk husk = mob(h, EntityType.HUSK, p, 0, 3.5);
        for (int x = 3; x <= 5; x++) for (int y = 2; y <= 4; y++) h.setBlock(new BlockPos(x, y, 3), net.minecraft.world.level.block.Blocks.STONE);
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        check(h, f.rules().technique().isPresent() && f.press(CombatInput.TECHNIQUE), "a mortal can do it");
        ticks(f, 40);
        check(h, husk.getHealth() == husk.getMaxHealth(), "not through a wall");
        qi(p, 0, 60);
        ticks(f, 200);
        check(h, !f.press(CombatInput.TECHNIQUE), "a cultivator without Qi cannot");
        qi(p, 500, 60);
        var before = p.getData(CULTIVATION);
        check(h, f.press(CombatInput.TECHNIQUE) && qi(p) < 500, "it costs Qi");
        check(h, p.getData(CULTIVATION).equals(before), "but no cultivation");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aStepMayGoBack(GameTestHelper h) {
        Husk husk = mob(h, EntityType.HUSK, player(h), 0, 3);
        husk.setYRot(0);
        husk.setOnGround(true);
        new Fighter(husk).stepAhead(-0.4f);
        check(h, husk.getDeltaMovement().z < -0.3, "back, was " + husk.getDeltaMovement());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aManualTeachesOnceToThoseWhoCanReadIt(GameTestHelper h) {
        ServerPlayer p = player(h);
        var cultivation = net.ctd.ctdmod.data.CTDAttachments.CULTIVATION;
        ItemStack manual = StyleManualItem.of(SWALLOW);
        p.setItemInHand(InteractionHand.MAIN_HAND, manual);
        check(h, !manual.use(p.level(), p, InteractionHand.MAIN_HAND).getResult().consumesAction() && !p.isUsingItem(), "a mortal cannot read it");
        manual.finishUsingItem(p.level(), p);
        check(h, manual.getCount() == 1 && !StyleKnowledge.of(p).knows(SWALLOW), "nor learn from it");
        p.setData(cultivation, new net.ctd.ctdmod.data.CultivationData(0, 1000, 60));
        check(h, manual.use(p.level(), p, InteractionHand.MAIN_HAND).getResult().consumesAction() && p.isUsingItem(), "a cultivator reads it");
        manual.finishUsingItem(p.level(), p);
        check(h, manual.isEmpty() && StyleKnowledge.of(p).knows(SWALLOW) && StyleKnowledge.of(p).of("sword").equals(SWALLOW), "learned, taken, and used up");
        check(h, StyleManualItem.refusal(p, StyleManualItem.of(SWALLOW)).isPresent(), "once is enough");
        check(h, StyleManualItem.refusal(player(h), StyleManualItem.of("sword/gone")).isPresent(), "a style that no longer exists");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void manualsAreFoundInChests(GameTestHelper h) {
        var level = h.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/simple_dungeon")));
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        int found = 0;
        for (int i = 0; i < 600; i++) for (ItemStack stack : table.getRandomItems(params, i)) {
            if (stack.getItem() instanceof StyleManualItem) {
                check(h, CombatStyles.get(level.registryAccess(), StyleManualItem.style(stack)) != null, "of a style that exists");
                found++;
            }
        }
        check(h, found > 15 && found < 100, "rare but there: " + found + " in 600 chests");
        h.succeed();
    }

    private static void sturdy(Husk husk) {
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        husk.setHealth(500);
    }

    /** How many times someone is hurt during these ticks. */
    private static int hits(Fighter f, Husk husk, int ticks) {
        int hits = 0;
        for (int i = 0; i < ticks; i++) {
            float health = husk.getHealth();
            ticks(f, 1);
            hits += husk.getHealth() < health ? 1 : 0;
        }
        return hits;
    }

    /** A rush that does not go through stops against the first one, and the blows that follow by themselves hit them again. */
    @GameTest(template = "empty")
    public static void theDragonDivesOnWhomItPierced(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 1.5, 0, GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("ctdmod:mortal_spear"))));
        StyleKnowledge.set(p, PlayerStyles.NONE.with("spear/dragon"));
        Husk near = mob(h, EntityType.HUSK, p, 0, 2), far = mob(h, EntityType.HUSK, p, 0, 5);
        for (Husk husk : List.of(near, far)) {
            sturdy(husk);
        }
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        check(h, f.style().equals("spear/dragon"), "the dragon");
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        check(h, f.press(CombatInput.TECHNIQUE), "the technique");
        ticks(f, technique.strike());
        check(h, near.getHealth() < 500 && far.getHealth() == 500, "the first one, not one far behind");
        int hits = hits(f, near, technique.then().getLast().to() - technique.strike());
        check(h, hits == 3, "thrown up, swept, and the dive, was " + hits);
        h.succeed();
    }

    /** @param aside to the left of where they look */
    private static <T extends Mob> T ahead(GameTestHelper h, EntityType<T> type, ServerPlayer p, double far, double aside) {
        Vec3 way = Vec3.directionFromRotation(0, p.getYRot());
        return mob(h, type, p, way.x * far + way.z * aside, way.z * far - way.x * aside);
    }

    /** The ground that breaks behind the one it struck hurts those who stand on it, when it reaches them, once each. */
    @GameTest(template = "empty")
    public static void theGroundOfTheDragonHurts(GameTestHelper h) {
        ServerPlayer p = player(h, 1, 1, -45, GameType.SURVIVAL);      // from corner to corner: straight on, the test is too short
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("ctdmod:mortal_spear"))));
        StyleKnowledge.set(p, PlayerStyles.NONE.with("spear/dragon"));
        Husk near = ahead(h, EntityType.HUSK, p, 2, 0), middle = ahead(h, EntityType.HUSK, p, 6.6, 0), last = ahead(h, EntityType.HUSK, p, 8.4, 0),
                beyond = ahead(h, EntityType.HUSK, p, 10, 0), aside = ahead(h, EntityType.HUSK, p, 5.2, 3.5), above = ahead(h, EntityType.HUSK, p, 5.5, 0.8);
        above.moveTo(above.getX(), above.getY() + 2.5, above.getZ());
        for (Husk husk : List.of(near, middle, last, beyond, aside, above)) sturdy(husk);
        var cow = ahead(h, EntityType.COW, p, 5.5, -1);
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        List<Tremor> tremors = f.rules().technique().orElseThrow().tremors();
        check(h, f.press(CombatInput.TECHNIQUE), "the technique");
        ticks(f, tremors.get(0).at() - 3);
        float before = near.getHealth();
        int nearHits = hits(f, near, 3);
        check(h, nearHits == 1 && near.getHealth() < before, "the dive or the ground, not both: " + nearHits);
        check(h, middle.getHealth() == 500, "it has not reached the second one");
        ticks(f, tremors.get(1).at() - tremors.get(0).at());
        float once = middle.getHealth();
        check(h, once < 500 && last.getHealth() == 500, "the second one, not yet the third");
        check(h, hits(f, near, tremors.get(2).at() - tremors.get(1).at()) == 0, "the first one no more");
        check(h, last.getHealth() < 500 && middle.getHealth() == once, "the third one; the second one only once");
        ticks(f, 20);
        check(h, beyond.getHealth() == 500 && aside.getHealth() == 500 && above.getHealth() == 500, "nobody who is not on it");
        check(h, cow.getHealth() == cow.getMaxHealth(), "nor the cattle");
        h.succeed();
    }

    /** Every gauntlet fights with the fists, and the quake strikes four times whoever stays near. */
    @GameTest(template = "empty")
    public static void theQuakeStrikesFourTimes(GameTestHelper h) {
        ItemStack gloves = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("ctdmod:mortal_gauntlets")));
        check(h, CombatStyles.of(gloves).equals(java.util.Optional.of("gauntlets")), "gauntlets");
        ServerPlayer p = player(h, 4.5, 1.5, 0, GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, gloves);
        StyleKnowledge.set(p, PlayerStyles.NONE.with("gauntlets/extremes"));
        Husk near = mob(h, EntityType.HUSK, p, 0, 1.6);
        near.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
        near.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        near.setHealth(500);
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        check(h, f.style().equals("gauntlets/extremes"), "the eight extremes");
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        check(h, f.press(CombatInput.TECHNIQUE), "the technique");
        int hits = 0;
        float health = near.getHealth();
        for (int i = 0; i <= technique.then().getLast().to(); i++) {
            ticks(f, 1);
            if (near.getHealth() < health) {
                hits++;
                health = near.getHealth();
            }
        }
        check(h, hits == 4, "four blows, was " + hits);
        h.succeed();
    }

    static final java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType<net.ctd.ctdmod.data.CultivationData>> CULTIVATION = net.ctd.ctdmod.data.CTDAttachments.CULTIVATION;

    /** What is left in the reserve, out of 1000: their Qi of cultivation has nothing to do with it. */
    static void qi(ServerPlayer p, float left, int level) {
        p.setData(net.ctd.ctdmod.data.CTDAttachments.CULTIVATION, new net.ctd.ctdmod.data.CultivationData(500, 1000, level));
        p.setData(net.ctd.ctdmod.data.CTDAttachments.RESERVE_MANQUANTE, net.ctd.ctdmod.data.ReserveQi.max(p) * (1 - left / 1000));
    }

    static float qi(ServerPlayer p) {
        float missing = p.getData(net.ctd.ctdmod.data.CTDAttachments.RESERVE_MANQUANTE);
        return missing == 0 ? 1000 : 1000 * (1 - missing / net.ctd.ctdmod.data.ReserveQi.max(p));
    }

    /** The most a heavy blow, held to its end, takes from a posture. */
    static float charged(Fighter f) {
        f.press(CombatInput.HEAVY);
        StrikeAction blow = (StrikeAction) f.action();
        ticks(f, 40);
        f.press(CombatInput.RELEASE);
        ticks(f, 40);
        return blow.posture();
    }

    @GameTest(template = "empty")
    public static void aChargedBlowDrawsOnQi(GameTestHelper h) {
        ServerPlayer p = player(h);
        Fighter f = Fighter.of(p);
        float plain = f.rules().heavy().posture();
        check(h, charged(f) > plain, "a Mortal gathers for free");
        qi(p, 500, 60);
        float full = charged(f);
        check(h, full > plain && qi(p) < 500, "it costs Qi");
        qi(p, 0, 60);
        check(h, charged(f) == plain, "nothing to gather with");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aDeflectionGivesQiButNoCultivation(GameTestHelper h) {
        ServerPlayer p = player(h), q = player(h, 4.5, 6.5, 180, GameType.SURVIVAL);
        Fighter f = Fighter.of(p);
        qi(p, 500, 60);
        f.press(CombatInput.GUARD);
        ticks(f, 1);
        check(h, Defence.receive(f, Incoming.of(q, blow(Fighter.of(q), Signal.NONE))) == Defence.Outcome.DEFLECTED, "deflected");
        check(h, qi(p) > 500, "some Qi comes back");
        qi(p, 999, 60);
        var before = p.getData(CULTIVATION);
        f.press(CombatInput.UNGUARD);
        ticks(f, 60);
        f.press(CombatInput.GUARD);
        ticks(f, 1);
        Defence.receive(f, Incoming.of(q, blow(Fighter.of(q), Signal.NONE)));
        check(h, p.getData(CULTIVATION).equals(before) && qi(p) == 1000, "full, and nobody rises in realm that way");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void whoOverheatsHardlyStands(GameTestHelper h) {
        ServerPlayer p = player(h), q = player(h, 4.5, 6.5, 180, GameType.SURVIVAL);
        Fighter f = Fighter.of(p);
        Incoming blow = Incoming.of(q, blow(Fighter.of(q), Signal.NONE));
        Defence.receive(f, blow);
        float mortal = Posture.MAX - f.posture().value();
        f.posture().set(Posture.MAX);
        qi(p, 500, 60);
        Defence.receive(f, blow);
        check(h, Posture.MAX - f.posture().value() == mortal && !CombatQi.isOverheated(p), "enough Qi");
        f.posture().set(Posture.MAX);
        qi(p, 50, 60);
        Defence.receive(f, blow);
        check(h, CombatQi.isOverheated(p) && Posture.MAX - f.posture().value() > mortal * 1.4f, "too little");
        p.setGameMode(GameType.CREATIVE);
        check(h, !CombatQi.isOverheated(p), "not in creative");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void aTemperedWeaponWeighsMore(GameTestHelper h) {
        ServerPlayer p = player(h);
        Fighter f = Fighter.of(p);
        CombatEvents.onInput(p, CombatInput.TEMPER);
        check(h, WeaponTemper.on(p) == null, "a Mortal has no flame");
        var flames = h.getLevel().registryAccess().registryOrThrow(net.ctd.ctdmod.alchemy.flame.PlayerFlame.QI.registryKey());
        qi(p, 800, 60);
        var chill = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ctdmod", "bone_chill");
        check(h, flames.containsKey(chill), "the flame");
        net.ctd.ctdmod.alchemy.flame.PlayerFlame.set(p, net.ctd.ctdmod.alchemy.flame.PlayerFlame.all(p).with(chill));
        float before = Incoming.of(p, blow(f, Signal.NONE)).posture();
        CombatEvents.onInput(p, CombatInput.TEMPER);
        check(h, WeaponTemper.on(p) != null && qi(p) < 800, "it burns, for some Qi");
        check(h, Incoming.of(p, blow(f, Signal.NONE)).posture() > before, "it weighs more");
        float left = qi(p);
        CombatEvents.onInput(p, CombatInput.TEMPER);
        check(h, qi(p) == left, "not twice");
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        click(f);
        ticks(f, 12);
        check(h, husk.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "the cold goes with the wound");
        ItemStack sword = p.getMainHandItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        check(h, WeaponTemper.on(p) == null, "only that weapon");
        p.setItemInHand(InteractionHand.MAIN_HAND, sword);
        h.runAfterDelay(WeaponTemper.TICKS + 1, () -> {
            check(h, WeaponTemper.on(p) == null, "it goes out");
            h.succeed();
        });
    }

    static WanderingCultivator cultivator(GameTestHelper h, double x, double z, DuelSkill skill, String style) {
        for (int i = 0; i < 9; i++) for (int j = 0; j < 9; j++) h.setBlock(new BlockPos(i, 1, j), net.minecraft.world.level.block.Blocks.STONE);
        WanderingCultivator foe = FixedDraws.inStep(h, net.ctd.ctdmod.core.definition.CTDEntities.WANDERING_CULTIVATOR.get());
        Vec3 at = h.absoluteVec(new Vec3(x, 2, z));
        foe.moveTo(at.x, at.y, at.z, 180, 0);
        foe.become(skill, style);
        h.getLevel().addFreshEntity(foe);
        FixedDraws.fix(foe, x, z, skill.getSerializedName(), style);
        return foe;
    }

    @GameTest(template = "empty")
    public static void aCultivatorIsWhoTheySay(GameTestHelper h) {
        for (String style : List.of("sword", "sword/swallow", "spear/dragon", "gauntlets/extremes")) {
            WanderingCultivator foe = cultivator(h, 4.5, 4.5, DuelSkill.MASTER, style);
            foe.setNoAi(true);
            Fighter.of(foe).tick(true);
            check(h, Fighter.of(foe).style().equals(style), style + " is not " + Fighter.of(foe).style());
            var tag = new net.minecraft.nbt.CompoundTag();
            foe.addAdditionalSaveData(tag);
            WanderingCultivator again = net.ctd.ctdmod.core.definition.CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
            again.readAdditionalSaveData(tag);
            check(h, again.skill() == DuelSkill.MASTER && again.style(CombatStyles.weapon(style)).equals(style), "kept with the world");
            check(h, again.getMainHandItem().is(foe.getMainHandItem().getItem()) && foe.getMaxHealth() == again.getMaxHealth(), "and their weapon");
            foe.discard();
        }
        FixedDraws.fix(h);
        for (int i = 0; i < 30; i++) {
            WanderingCultivator foe = net.ctd.ctdmod.core.definition.CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
            foe.finalizeSpawn(h.getLevel(), h.getLevel().getCurrentDifficultyAt(h.absolutePos(BlockPos.ZERO)), MobSpawnType.SPAWN_EGG, null);
            String weapon = CombatStyles.of(foe.getMainHandItem()).orElseThrow();
            check(h, foe.style(weapon).equals(weapon) == (foe.skill() == DuelSkill.DISCIPLE), foe.skill() + " fights in " + foe.style(weapon));
        }
        h.succeed();
    }

    /** They come, strike as a player would and are told apart from the beasts: whoever stands still is hurt. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aCultivatorComesAndStrikes(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 1.5, 0, GameType.SURVIVAL);
        unprotected(p);
        WanderingCultivator foe = cultivator(h, 4.5, 7.5, DuelSkill.EXPERT, "sword");
        Set<String> blows = new HashSet<>();
        h.onEachTick(() -> {
            if (foe.isAlive()) foe.setTarget(p);
            p.invulnerableTime = 0;
            if (Fighter.of(foe).action() instanceof StrikeAction strike) blows.add(strike.profile().movement());
        });
        h.succeedWhen(() -> {
            check(h, p.getHealth() < p.getMaxHealth(), "hurt");
            check(h, blows.contains("strike_1"), "with their blows: " + blows);
            foe.discard();
        });
    }

    /** A master who sees blow after blow come deflects some, guards some, and avoids others. */
    @GameTest(template = "empty", timeoutTicks = 6000)
    public static void aMasterMeetsBlows(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 3.5, 0, GameType.SURVIVAL);
        WanderingCultivator foe = cultivator(h, 4.5, 6, DuelSkill.MASTER, "sword/swallow");
        Fighter f = Fighter.of(p);
        Set<String> met = new HashSet<>();
        h.onEachTick(() -> {
            if (!foe.isAlive()) return;
            foe.setTarget(p);
            foe.setHealth(foe.getMaxHealth());
            p.setHealth(p.getMaxHealth());
            f.posture().set(Posture.MAX);
            Fighter.of(foe).posture().set(Posture.MAX);
            Vec3 way = foe.position().subtract(p.position());
            p.setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
            f.tick(true);
            if (f.action() == null) click(f);
            Fighter him = Fighter.of(foe);
            if (him.action() instanceof GuardAction) met.add(him.isDeflecting() ? "deflects" : "guards");
            if (him.action() instanceof DodgeAction) met.add("dodges");
            if (him.action() instanceof StrikeAction strike) met.add("strikes");
        });
        h.succeedWhen(() -> {
            check(h, met.containsAll(List.of("deflects", "guards", "dodges", "strikes")), "only " + met);
            foe.discard();
        });
    }

    /** Even against someone who never stops striking, a master gives more blows than an expert: they strike back. */
    @GameTest(template = "empty", batch = "duels", timeoutTicks = 1400)
    public static void aMasterStrikesMoreThanAnExpert(GameTestHelper h) {
        int[] blows = new int[2];
        for (int i = 0; i < 2; i++) {
            int who = i;
            ServerPlayer p = player(h, 1 + 7 * i, 2.5, 0, GameType.SURVIVAL);
            WanderingCultivator foe = cultivator(h, 1 + 7 * i, 6, i == 0 ? DuelSkill.EXPERT : DuelSkill.MASTER, "sword/swallow");
            Fighter f = Fighter.of(p), him = Fighter.of(foe);
            CombatAction[] last = new CombatAction[1];
            h.onEachTick(() -> {
                if (!foe.isAlive()) return;
                foe.setTarget(p);
                foe.setHealth(foe.getMaxHealth());
                p.setHealth(p.getMaxHealth());
                f.posture().set(Posture.MAX);
                Vec3 way = foe.position().subtract(p.position());
                p.setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
                f.tick(true);
                if (f.action() == null && way.length() < 4 && foe.tickCount % 8 == 0) click(f);
                if (him.action() != last[0] && (last[0] = him.action()) instanceof StrikeAction) blows[who]++;
            });
            h.runAfterDelay(1200, foe::discard);
        }
        h.runAfterDelay(1201, () -> {
            check(h, blows[1] > blows[0] * 1.2, "master " + blows[1] + ", expert " + blows[0]);
            h.succeed();
        });
    }

    /** Their technique is announced longer than that of a player, and golden. */
    @GameTest(template = "empty")
    public static void anAnnouncedTechniqueWaits(GameTestHelper h) {
        ServerPlayer p = player(h);
        net.ctd.ctdmod.combat.style.StyleKnowledge.set(p, StyleKnowledge.of(p).with("sword/swallow"));
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        while (f.nextShown() != null) { }
        f.beginTechnique(f.rules().technique().orElseThrow(), 13);
        Fighter.Shown first = f.nextShown();
        check(h, first.cue().signal() == Signal.GOLD, "golden");
        TechniqueAction action = (TechniqueAction) f.action();
        ticks(f, 13);
        check(h, action.age() < action.first(), "it still waits");
        ticks(f, action.first());
        check(h, action.age() >= action.first(), "it goes");
        h.succeed();
    }

    /** The whole of a duel between two players: blows, a deflection, a broken posture and its execution. */
    @GameTest(template = "empty")
    public static void twoPlayersDuel(GameTestHelper h) {
        ServerPlayer p = player(h), q = player(h, 4.5, 6.5, 180, GameType.SURVIVAL);
        unprotected(p);
        unprotected(q);
        Fighter f = Fighter.of(p), g = Fighter.of(q);
        click(f);
        ticks(f, 6);
        check(h, q.getHealth() < q.getMaxHealth() && g.posture().value() < Posture.MAX, "touched, and shaken");
        ticks(f, 30);
        float health = q.getHealth();
        click(f);
        ticks(f, f.rules().strikes().get(0).from() - 1);
        g.press(CombatInput.GUARD);
        ticks(g, 1);
        float stood = f.posture().value();
        q.invulnerableTime = 0;
        ticks(f, 3);
        check(h, q.getHealth() == health && f.posture().value() < stood, "deflected: the one who strikes is shaken");
        g.press(CombatInput.UNGUARD);
        ticks(f, 30);
        ticks(g, 10);
        g.posture().set(1);
        q.invulnerableTime = 0;
        click(f);
        ticks(f, 6);
        check(h, g.isBroken(), "broken");
        ticks(f, 20);
        click(f);
        check(h, f.action() instanceof ExecutionAction, "executed");
        ticks(f, 40);
        check(h, q.isAlive(), "and alive");
        h.getLevel().getServer().setPvpAllowed(false);
        ticks(g, 40);
        health = q.getHealth();
        q.invulnerableTime = 0;
        click(f);
        ticks(f, 20);
        h.getLevel().getServer().setPvpAllowed(true);
        check(h, q.getHealth() == health, "not where players may not fight");
        h.succeed();
    }
}
