package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;
import static net.ctd.ctdmod.gametest.LightningStepGameTests.*;
import static net.ctd.ctdmod.gametest.SkillGameTests.near;
import static net.ctd.ctdmod.gametest.SkillGameTests.qi;

import java.util.*;

import net.ctd.ctdmod.alchemy.flame.Stuns;
import net.ctd.ctdmod.skill.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.*;

/** The palm that swallows what flies at its caster and gives it back. The projectiles fly by hand: nothing is drawn at random. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class InsideOutsideGameTests {
    static final ResourceLocation PALM = ResourceLocation.fromNamespaceAndPath("ctdmod", "inside_outside_palm");
    /** Of its JSON, in ticks. */
    static final int OPENS = 2, MOMENT = 5, LIMIT = 30, RELEASE = 2, REST = 9;

    static ServerPlayer palm(GameTestHelper h, int lane, int uses) {
        ServerPlayer p = onLane(h, 8 + lane, 0);
        SkillKnowledge.set(p, new PlayerSkills(Map.of(PALM, uses), List.of(Optional.of(PALM))));
        return p;
    }

    static void open(GameTestHelper h, ServerPlayer p, int since) {
        check(h, SkillCaster.of(p).cast(0, 0), "cast: " + SkillCaster.of(p).refusal(0));
        LightningStepGameTests.ticks(p, OPENS + since);
    }

    static void letGo(ServerPlayer p) {
        SkillCaster.of(p).letGo();
        LightningStepGameTests.ticks(p, RELEASE);
    }

    /** Sends something at the chest of the caster from this place, and lets it fly until it is there. */
    static <T extends Projectile> T fly(GameTestHelper h, ServerPlayer p, T thrown, Entity owner, double x, double z) {
        Vec3 chest = p.position().add(0, 1.2, 0);
        thrown.setPos(chest.add(x, 0, z));
        if (owner != null) thrown.setOwner(owner);
        thrown.setDeltaMovement(new Vec3(-x, 0, -z).normalize().scale(2));
        h.getLevel().addFreshEntity(thrown);
        p.invulnerableTime = 0;
        for (int i = 0; i < 2 && !thrown.isRemoved() && !still(thrown); i++) thrown.tick();
        return thrown;
    }

    static Arrow arrow(GameTestHelper h) { return new Arrow(EntityType.ARROW, h.getLevel()); }

    static Arrow shoot(GameTestHelper h, ServerPlayer p, Entity owner) { return fly(h, p, arrow(h), owner, 0, 3); }

    /** But for the fall of its last tick. */
    static boolean still(Entity e) { return !e.isRemoved() && e.getDeltaMovement().length() < 0.1; }

    @GameTest(template = "empty")
    public static void whatComesGoesBackAsFast(GameTestHelper h) {
        ServerPlayer p = palm(h, 0, 0);
        Skeleton skeleton = mob(h, EntityType.SKELETON, p, 0, 8);
        float whole = p.getHealth();
        open(h, p, MOMENT + 1);
        check(h, near(qi(p), ALL * 0.95f), "five hundredths to open: " + qi(p));
        Arrow a = shoot(h, p, skeleton);
        check(h, still(a) && p.getHealth() == whole, "swallowed");
        check(h, near(qi(p), ALL * 0.92f), "three more for it: " + qi(p));
        check(h, a.position().distanceTo(p.getEyePosition()) < 1.5, "before them");
        h.runAfterDelay(3, () -> {
            check(h, still(a), "time does not pass for it");
            letGo(p);
            check(h, Math.abs(a.getDeltaMovement().length() - 2) < 0.05 && a.getDeltaMovement().z > 1.9, "as fast, where they look: " + a.getDeltaMovement());
            check(h, a.getOwner() == p && a.pickup == AbstractArrow.Pickup.DISALLOWED, "theirs, but not to keep");
            check(h, SkillKnowledge.of(p).uses(PALM) == 1, "it served");
            float before = skeleton.getHealth();
            for (int i = 0; i < 5 && !a.isRemoved(); i++) a.tick();
            check(h, skeleton.getHealth() < before && skeleton.getLastHurtByMob() == p, "it strikes for them");
            LightningStepGameTests.ticks(p, REST);
            check(h, !SkillCaster.of(p).isCasting(), "then it is over");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theRightMomentIsFreeAndStronger(GameTestHelper h) {
        ServerPlayer p = palm(h, 1, 0);
        float[] hurt = new float[2];
        for (int i = 0; i < 2; i++) {
            Zombie zombie = mob(h, EntityType.ZOMBIE, p, 0, 5);
            float qi = qi(p);
            open(h, p, i == 0 ? MOMENT : MOMENT + 1);
            Snare a = fly(h, p, new Snare(h), null, 0, 3);
            check(h, still(a), "swallowed");
            check(h, near(qi - qi(p), ALL * (i == 0 ? 0.05f : 0.08f)), "Qi " + i + ": " + (qi - qi(p)));
            letGo(p);
            float before = zombie.getHealth();
            for (int t = 0; t < 4 && !a.isRemoved(); t++) a.tick();
            hurt[i] = before - zombie.getHealth();
            LightningStepGameTests.ticks(p, REST);
            zombie.discard();
        }
        check(h, hurt[1] > 0 && Math.abs(hurt[0] - 1.5f * hurt[1]) < 0.3f, "half as much again: " + hurt[0] + " " + hurt[1]);
        h.succeed();
    }

    /** An arrow whose damage is not drawn. */
    static final class Snare extends Arrow {
        Snare(GameTestHelper h) { super(EntityType.ARROW, h.getLevel()); setCritArrow(false); }
    }

    @GameTest(template = "empty")
    public static void onlyWhatComesFromAhead(GameTestHelper h) {
        ServerPlayer p = palm(h, 2, 0);
        open(h, p, 1);
        check(h, still(fly(h, p, arrow(h), null, 2.4, 1.6)), "56 degrees aside");
        float before = p.getHealth();
        Arrow aside = fly(h, p, arrow(h), null, 2.8, 1.2);
        check(h, aside.isRemoved() && p.getHealth() < before, "67 degrees aside");
        before = p.getHealth();
        Arrow behind = fly(h, p, arrow(h), null, 0, -3);
        check(h, behind.isRemoved() && p.getHealth() < before, "from behind");
        before = p.getHealth();
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().mobAttack(mob(h, EntityType.ZOMBIE, p, 0, 1.5)), 2);
        check(h, p.getHealth() < before, "it does not stop a blow");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fullItGivesAllBackAtOnce(GameTestHelper h) {
        ServerPlayer p = palm(h, 3, 0);
        open(h, p, 1);
        List<Projectile> all = new ArrayList<>();
        for (int i = 0; i < 5; i++) all.add(i == 1 ? fly(h, p, new SmallFireball(EntityType.SMALL_FIREBALL, h.getLevel()), null, 0, 3)
                : i == 2 ? fly(h, p, new ThrownPotion(EntityType.POTION, h.getLevel()), null, 0, 3) : shoot(h, p, null));
        check(h, all.stream().allMatch(InsideOutsideGameTests::still), "five of them");
        float before = p.getHealth();
        check(h, shoot(h, p, null).isRemoved() && p.getHealth() < before, "not a sixth");
        LightningStepGameTests.ticks(p, 1 + RELEASE);
        check(h, all.stream().allMatch(a -> a.getDeltaMovement().z > 1 && a.getOwner() == p), "all of them, without letting go");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void itHoldsMoreAndCostsLess(GameTestHelper h) {
        ServerPlayer p = palm(h, 4, 350);
        open(h, p, MOMENT + 1);
        float open = qi(p);
        for (int i = 0; i < 7; i++) check(h, still(shoot(h, p, null)), "number " + i);
        check(h, near(open - qi(p), ALL * 7 * 0.03f * 0.68f), "a third cheaper: " + (open - qi(p)));
        check(h, shoot(h, p, null).isRemoved(), "not an eighth");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void withoutQiItGoesThrough(GameTestHelper h) {
        ServerPlayer p = palm(h, 5, 0);
        p.setData(net.ctd.ctdmod.data.CTDAttachments.CULTIVATION, new net.ctd.ctdmod.data.CultivationData(600, ALL, FOUNDATION));
        open(h, p, MOMENT + 1);
        check(h, shoot(h, p, null).isRemoved() && near(qi(p), 100), "nothing left to pay: " + qi(p));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void itLastsAsLongAsTheKeyAndNoLonger(GameTestHelper h) {
        ServerPlayer p = palm(h, 6, 0);
        SkillCaster c = SkillCaster.of(p);
        open(h, p, LIMIT - 1);
        check(h, c.isHeld(), "still held");
        LightningStepGameTests.ticks(p, 1);
        check(h, !c.isHeld() && c.isCasting(), "a second and a half");
        LightningStepGameTests.ticks(p, REST);
        check(h, !c.isCasting() && SkillKnowledge.of(p).uses(PALM) == 0, "empty, it did not serve");
        c.cast(0, 0);
        c.letGo();
        LightningStepGameTests.ticks(p, OPENS + REST);
        check(h, !c.isCasting(), "a short press opens and closes it");
        c.cast(0, 0);
        c.letGo();
        LightningStepGameTests.ticks(p, OPENS + REST - 2);
        c.ask(0, 0);
        c.letGo();
        LightningStepGameTests.ticks(p, 3);
        check(h, c.isCasting() && !c.isHeld(), "an early press remembers that its key was let go");
        LightningStepGameTests.ticks(p, OPENS + REST);
        open(h, p, 1);
        c.ask(0, 0);
        c.letGo();
        check(h, !c.isHeld(), "letting go counts for the one under way, whatever waits");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aTridentComesBackToItsThrower(GameTestHelper h) {
        ServerPlayer p = palm(h, 7, 0);
        ServerPlayer thrower = player(h);
        thrower.moveTo(p.getX() + 2, p.getY(), p.getZ() + 9, 180, 0);
        open(h, p, 1);
        ThrownTrident trident = fly(h, p, new ThrownTridentOf(h, thrower), thrower, 0, 3);
        check(h, still(trident), "swallowed");
        Zombie zombie = mob(h, EntityType.ZOMBIE, p, 0, 5);
        letGo(p);
        check(h, trident.getOwner() == p, "lent");
        float before = zombie.getHealth();
        for (int t = 0; t < 4; t++) trident.tick();
        check(h, zombie.getHealth() < before, "it strikes");
        h.runAfterDelay(2, () -> {
            check(h, !trident.isRemoved() && trident.getOwner() == thrower, "theirs again: " + trident.getOwner());
            h.succeed();
        });
    }

    /** Only what the skills do then: the other listeners write to the client, and this player has none. */
    static void leave(ServerPlayer p) {
        try {
            var time = Class.forName(SkillCaster.class.getName() + "$Time").getDeclaredMethod("onLeave", PlayerEvent.PlayerLoggedOutEvent.class);
            time.setAccessible(true);
            time.invoke(null, new PlayerEvent.PlayerLoggedOutEvent(p));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static final class ThrownTridentOf extends ThrownTrident {
        ThrownTridentOf(GameTestHelper h, LivingEntity owner) { super(h.getLevel(), owner, new ItemStack(Items.TRIDENT)); }
    }

    @GameTest(template = "empty")
    public static void whateverEndsItNothingIsLost(GameTestHelper h) {
        ServerPlayer p = palm(h, 8, 0);
        ServerPlayer thrower = player(h);
        for (int way = 0; way < 2; way++) {
            open(h, p, 1);
            ThrownTrident trident = fly(h, p, new ThrownTridentOf(h, thrower), thrower, 0, 3);
            check(h, still(trident), "swallowed");
            if (way == 0) { Stuns.stun(p, 10); LightningStepGameTests.ticks(p, 1); p.removeAllEffects(); }
            else leave(p);
            check(h, !SkillCaster.of(p).isCasting() && !trident.isRemoved() && trident.getOwner() == thrower, "it stays there, theirs");
            double y = trident.getY();
            trident.tick();
            trident.tick();
            check(h, trident.getY() < y, "and falls");
            trident.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void oneSavedInFlightIsGivenBack(GameTestHelper h) {
        ServerPlayer p = palm(h, 9, 0);
        ServerPlayer thrower = player(h);
        open(h, p, 1);
        ThrownTrident trident = fly(h, p, new ThrownTridentOf(h, thrower), thrower, 0, 3);
        letGo(p);
        CompoundTag saved = new CompoundTag();
        check(h, trident.save(saved), "saved");
        trident.discard();
        ThrownTrident again = (ThrownTrident) EntityType.create(saved, h.getLevel()).orElseThrow();
        check(h, saved.getUUID("Owner").equals(p.getUUID()), "lent when it was saved");
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.EntityJoinLevelEvent(again, h.getLevel(), true));
        check(h, again.getOwner() == thrower, "theirs once it is back");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void allThatComesBackCounts(GameTestHelper h) {
        ServerPlayer p = palm(h, 11, 0);
        Zombie zombie = mob(h, EntityType.ZOMBIE, p, 0, 5);
        open(h, p, MOMENT + 1);
        List<Arrow> arrows = List.of(shoot(h, p, null), shoot(h, p, null));
        letGo(p);
        float whole = zombie.getHealth();
        for (int t = 0; t < 4; t++) arrows.get(0).tick();
        float once = zombie.getHealth();
        for (int t = 0; t < 4; t++) arrows.get(1).tick();
        check(h, once < whole && zombie.getHealth() < once, "both of them: " + whole + " " + once + " " + zombie.getHealth());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void twoPalmsDoNotPlayForever(GameTestHelper h) {
        ServerPlayer p = palm(h, 10, 0);
        Arrow a = shoot(h, p, null);
        a = arrow(h);
        for (int i = 0; i < 4; i++) {
            open(h, p, 1);
            a.setPos(p.getX(), p.getY() + 1.2, p.getZ() + 3);
            a.setOwner(null);
            a.setDeltaMovement(0, 0, -2);
            if (i == 0) h.getLevel().addFreshEntity(a);
            float before = p.getHealth();
            a.tick();
            a.tick();
            check(h, !a.isRemoved() && p.getHealth() == before, "stopped " + i);
            letGo(p);
            check(h, (a.getDeltaMovement().z > 1) == (i < 3), "sent back three times, then it falls: " + i + " " + a.getDeltaMovement());
            LightningStepGameTests.ticks(p, REST);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void handsPushWhenTheCodeGivesBack(GameTestHelper h) {
        SkillGesture gesture = Skills.get(h.getLevel().registryAccess(), PALM).orElseThrow().gesture();
        var json = movement(h, SkillGesture.STYLE, gesture.movement());
        float hold = json.get("hold").getAsFloat() * 20;
        check(h, Math.abs(hold - gesture.strike()) < 0.5f, "it waits when the code does: " + hold);
        check(h, Math.abs(json.getAsJsonArray("stomps").get(0).getAsFloat() * 20 - hold - gesture.hold().orElseThrow().release()) < 0.5f, "the foot falls with it");
        movement(h, SkillGesture.STYLE, gesture.movement() + "_held");
        h.succeed();
    }
}
