package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;
import static net.ctd.ctdmod.gametest.FlyingSwordGameTests.*;
import static net.ctd.ctdmod.gametest.LightningStepGameTests.set;

import net.ctd.ctdmod.skill.SkillKnowledge;
import net.ctd.ctdmod.skill.effect.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

/** Whom the flying sword is after, and whom it spares. Time is counted by hand. In a batch of its own: it looks for enemies far ahead. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class FlyingSwordAimGameTests {
    /** Below those of the other tests of the sword. */
    static final int LANE = -20;
    /** Of its JSON. */
    static final int AWAY = 10, HIDDEN = 40, PASSER = 5, SEARCH = 2, SIGHT = 5;

    static ServerPlayer thrower(GameTestHelper h, int lane) { return holder(h, LANE + lane, 0, iron()); }

    static LivingEntity target(ServerPlayer p) { return swords(p).getFirst().target(); }

    /** From the middle of the view to the edge of something 0.6 wide, 10 blocks ahead. */
    static float beside(double degrees) { return (float) (degrees + Math.toDegrees(Math.atan2(0.3, 9.7))); }

    static void still(LivingEntity mob) { mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); }

    @GameTest(template = "empty", batch = "aim")
    public static void anEnemyBesideTheViewIsChosen(GameTestHelper h) {
        ServerPlayer p = thrower(h, 0);
        Husk husk = husk(h, p, 0, 10);
        look(p, beside(8), 0);
        press(h, p, THROWN);
        fly(p, 2 * SEARCH);
        check(h, target(p) == null, "8 degrees is too far");
        look(p, beside(5), 0);
        fly(p, SEARCH);
        check(h, target(p) == husk, "5 is near enough: " + target(p));
        check(h, untilHurt(p, husk, 40) > 0, "it goes there");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "aim")
    public static void anEnemyBeforeAPeacefulOne(GameTestHelper h) {
        ServerPlayer p = thrower(h, 1);
        // the cow is the nearest to the view, on the other side
        Cow cow = mob(h, EntityType.COW, p, -1.1, 10);
        Husk husk = husk(h, p, 1.1, 10);
        press(h, p, THROWN);
        fly(p, SEARCH);
        check(h, target(p) == husk, "the enemy: " + target(p));
        husk.discard();
        fly(p, SEARCH + 1);
        check(h, target(p) == null, "a peaceful one has to be looked at: " + target(p));
        look(p, 6.3f, 0);
        cow.setPos(p.getX() - 1.1, p.getY() + 0.8, p.getZ() + 10);
        fly(p, 1);
        check(h, target(p) == cow, "then at once: " + target(p));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "aim")
    public static void itFollowsWhoMoves(GameTestHelper h) {
        ServerPlayer p = thrower(h, 2);
        Husk husk = husk(h, p, -1.4, 10);
        look(p, 8, 0);
        press(h, p, THROWN);
        fly(p, 2);
        check(h, target(p) == husk, "chosen");
        look(p, 0, 0);
        int hurt = 0;
        float before = husk.getHealth();
        for (int i = 0; i < 60; i++) {
            // it walks from side to side, never under the eyes for long
            husk.setPos(husk.getX() + (i / 14 % 2 == 0 ? 0.2 : -0.2), husk.getY(), husk.getZ());
            fly(p, 1);
            check(h, target(p) == husk, "kept, tick " + i);
            if (husk.getHealth() < before) { hurt++; before = husk.getHealth(); }
        }
        check(h, hurt >= 2, "touched on the way, several times: " + hurt);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "aim")
    public static void whatMakesItLetGo(GameTestHelper h) {
        ServerPlayer p = thrower(h, 4);
        Husk first = husk(h, p, 0, 10), second = husk(h, p, -3, 10);
        press(h, p, THROWN);
        fly(p, 1);
        check(h, target(p) == first, "the first");
        look(p, 16.7f, 0);
        fly(p, 1);
        check(h, target(p) == second, "another enemy under the eyes takes its place at once");
        // a cow that passes by, then one that stays
        Cow cow = mob(h, EntityType.COW, p, -1.8, 6);
        cow.setPos(cow.getX(), cow.getY() + 0.8, cow.getZ());
        fly(p, PASSER - 1);
        check(h, target(p) == second, "a cow that passes does not");
        fly(p, 1);
        check(h, target(p) == cow, "a cow that is looked at does");
        cow.discard();
        fly(p, 1);
        check(h, target(p) == second, "the one behind");
        // eyes elsewhere, up where nobody is
        look(p, 16.7f, -40);
        fly(p, AWAY - 1);
        check(h, target(p) == second, "half a second of patience");
        fly(p, 1);
        check(h, target(p) == null, "not looked at any more");
        look(p, 0, 0);
        fly(p, 1);
        check(h, target(p) == first, "the first again");
        first.setPos(first.getX(), first.getY(), p.getZ() + 26);
        fly(p, 1);
        check(h, target(p) != first, "out of range");
        first.setPos(first.getX(), first.getY(), p.getZ() + 10);
        fly(p, 1);
        check(h, target(p) == first, "back");
        first.kill();
        fly(p, 1);
        check(h, target(p) != first, "dead");
        h.succeed();
    }

    static void wall(GameTestHelper h, ServerPlayer p, int z, net.minecraft.world.level.block.Block block) {
        for (int x = -5; x <= 5; x++) for (int y = 0; y <= 5; y++) set(h, p.blockPosition().offset(x, y, z), block.defaultBlockState());
    }

    @GameTest(template = "empty", batch = "aim")
    public static void wallsHide(GameTestHelper h) {
        ServerPlayer p = thrower(h, 5);
        Husk husk = husk(h, p, 0, 10);
        wall(h, p, 7, Blocks.STONE);
        press(h, p, THROWN);
        fly(p, 2 * SEARCH);
        check(h, target(p) == null, "never chosen through a wall");
        wall(h, p, 7, Blocks.AIR);
        fly(p, 1);
        check(h, target(p) == husk, "seen");
        wall(h, p, 7, Blocks.STONE);
        fly(p, HIDDEN - SIGHT - 1);
        check(h, target(p) == husk, "still remembered");
        fly(p, 2 * SIGHT);
        check(h, target(p) == null, "then forgotten");
        h.succeed();
    }

    /** What stands beside the way of the sword to a husk farther. Tells what it lost. */
    static <T extends Mob> float crossed(GameTestHelper h, ServerPlayer p, EntityType<T> type) {
        Husk husk = husk(h, p, 0, 13);
        T beside = mob(h, type, p, -0.72, 6);
        still(beside);
        press(h, p, THROWN);
        fly(p, 1);
        check(h, target(p) == husk, "after the one behind: " + target(p));
        check(h, untilHurt(p, husk, 30) > 0, "reached");
        float lost = beside.getMaxHealth() - beside.getHealth();
        beside.discard();
        husk.discard();
        press(h, p, CALLED);
        fly(p, 40);
        return lost;
    }

    @GameTest(template = "empty", batch = "aim")
    public static void onlyEnemiesAreTouchedOnTheWay(GameTestHelper h) {
        ServerPlayer p = thrower(h, 6);
        check(h, crossed(h, p, EntityType.HUSK) > 0, "an enemy is");
        check(h, crossed(h, p, EntityType.COW) == 0, "a cow is not");
        check(h, crossed(h, p, EntityType.VILLAGER) == 0, "nor a villager");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "aim")
    public static void aPeacefulOneIsTouchedWhenAimedAt(GameTestHelper h) {
        ServerPlayer p = thrower(h, 7);
        IronGolem golem = mob(h, EntityType.IRON_GOLEM, p, 0, 8);
        still(golem);
        press(h, p, THROWN);
        fly(p, 1);
        check(h, target(p) == golem, "chosen: " + target(p));
        check(h, untilHurt(p, golem, 20) > 0, "touched");
        check(h, golem.getLastHurtByMob() == p, "a blow of its owner");
        check(h, SkillKnowledge.of(p).uses(SWORD) == 1, "it served");
        fly(p, AGAIN);
        press(h, p, CALLED);
        check(h, swords(p).getFirst().target() == golem, "still its target on the way back");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "aim")
    public static void friendsAreAlwaysSpared(GameTestHelper h) {
        ServerPlayer p = thrower(h, 8);
        Wolf wolf = mob(h, EntityType.WOLF, p, 0, 6);
        wolf.setPos(wolf.getX(), wolf.getY() + 1.2, wolf.getZ());
        wolf.tame(p);
        // even one its owner has just struck
        p.setLastHurtMob(wolf);
        press(h, p, THROWN);
        fly(p, 30);
        check(h, target(p) == null && wolf.getHealth() == wolf.getMaxHealth(), "their wolf");
        wolf.setOwnerUUID(java.util.UUID.nameUUIDFromBytes(new byte[] {1}));
        fly(p, 1);
        check(h, target(p) == wolf, "not the one of someone else");
        wolf.discard();
        ArmorStand stand = new ArmorStand(h.getLevel(), p.getX(), p.getY(), p.getZ() + 6);
        h.getLevel().addFreshEntity(stand);
        fly(p, SEARCH);
        check(h, target(p) == null, "no armor stand");
        stand.discard();
        IronGolem golem = mob(h, EntityType.IRON_GOLEM, p, 0, 8);
        var board = h.getLevel().getScoreboard();
        var team = board.addPlayerTeam("ctd_aim");
        board.addPlayerToTeam(p.getScoreboardName(), team);
        board.addPlayerToTeam(golem.getScoreboardName(), team);
        fly(p, 30);
        check(h, target(p) == null && golem.getHealth() == golem.getMaxHealth(), "one of their team");
        board.removePlayerTeam(team);
        fly(p, 1);
        check(h, target(p) == golem, "without a team it can be aimed at");
        golem.discard();
        Horse horse = mob(h, EntityType.HORSE, p, 0, 0);
        p.startRiding(horse, true);
        look(p, 0, 80);
        fly(p, 10);
        check(h, target(p) == null && horse.getHealth() == horse.getMaxHealth(), "what they ride");
        h.succeed();
    }
}
