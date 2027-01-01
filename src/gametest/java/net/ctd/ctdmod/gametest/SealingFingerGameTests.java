package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;
import static net.ctd.ctdmod.gametest.FreeSkillGameTests.*;
import static net.ctd.ctdmod.gametest.LightningStepGameTests.*;

import net.ctd.ctdmod.combat.*;
import net.ctd.ctdmod.skill.*;
import net.ctd.ctdmod.skill.effect.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.*;

/** Three points of light, then a seal. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class SealingFingerGameTests {
    static final ResourceLocation FINGER = id("sealing_finger");
    /** They have the lanes for themselves. */
    private static final String BATCH = "sealing_finger";
    static final int SEALED = 60, AGAINST_PLAYERS = 30, FADES = 200, RESISTED = 100;

    static ServerPlayer finger(GameTestHelper h, int lane) { return who(h, lane, FINGER); }

    /** Another player before someone, who looks at them. */
    static ServerPlayer facing(GameTestHelper h, ServerPlayer p, double far) {
        ServerPlayer other = player(h, 4.5, 4.5, 180, GameType.SURVIVAL);
        other.moveTo(p.getX(), p.getY(), p.getZ() + far, 180, 0);
        other.setYHeadRot(180);
        unprotected(other);
        return other;
    }

    /** As many times as it takes, whatever still protects them from the last blow. */
    private static void touch(GameTestHelper h, ServerPlayer p, LivingEntity target, int times) {
        for (int i = 0; i < times; i++) {
            touch(h, p, target);
        }
    }

    private static void touch(GameTestHelper h, ServerPlayer p, LivingEntity target) {
        target.invulnerableTime = 0;
        p.setDeltaMovement(0, 0, 0);
        cast(h, p, FINGER);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anyTouchLightsAPoint(GameTestHelper h) {
        ServerPlayer p = finger(h, 7);
        Zombie zombie = zombie(h, p, 0, 2);
        for (int i = 0; i < 3; i++) {
            // the feet, then the air above the head
            p.setXRot(i % 2 == 0 ? 45 : -45);
            touch(h, p, zombie);
        }
        check(h, Seal.isSealed(zombie), "wherever they look on it: " + Seals.points(zombie));
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aBackIsSealedToo(GameTestHelper h) {
        ServerPlayer p = finger(h, 8);
        Zombie zombie = zombie(h, p, 0, 2);
        zombie.setYRot(0);
        zombie.setYBodyRot(0);
        zombie.setYHeadRot(0);
        touch(h, p, zombie, 3);
        check(h, Seal.isSealed(zombie), "from behind: " + Seals.points(zombie));
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theThirdPointSeals(GameTestHelper h) {
        ServerPlayer p = finger(h, 0);
        Zombie zombie = zombie(h, p, 0, 2);
        float before = zombie.getHealth();
        touch(h, p, zombie, 2);
        check(h, Seals.points(zombie) == 2 && !Seal.isSealed(zombie), "two points: " + Seals.points(zombie));
        check(h, zombie.getHealth() < before && uses(p, FINGER) == 2, "they hurt a little, and serve");
        touch(h, p, zombie, 1);
        check(h, Seal.isSealed(zombie), "the third one seals");
        h.runAfterDelay(SEALED - 2, () -> check(h, Seal.isSealed(zombie), "still"));
        h.runAfterDelay(SEALED + 2, () -> {
            check(h, !Seal.isSealed(zombie) && Seals.points(zombie) == 0, "three seconds, and nothing is left");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 260)
    public static void pointsFade(GameTestHelper h) {
        ServerPlayer p = finger(h, 1);
        Zombie zombie = zombie(h, p, 0, 2);
        touch(h, p, zombie, 2);
        h.runAfterDelay(FADES - 2, () -> check(h, Seals.points(zombie) == 2, "they last"));
        h.runAfterDelay(FADES + 2, () -> {
            check(h, Seals.points(zombie) == 0, "ten seconds after the last one");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aSealedPlayerOnlyHasTheirHands(GameTestHelper h) {
        ServerPlayer p = finger(h, 2);
        ServerPlayer other = facing(h, p, 2);
        SkillKnowledge.set(other, PlayerSkills.NONE.with(FINGER));
        SkillGameTests.qi(other, SkillGameTests.ALL, levelOf(9));
        other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        check(h, SkillCaster.of(other).refusal(0).isEmpty(), "they can cast: " + SkillCaster.of(other).refusal(0));
        touch(h, p, other, 3);
        check(h, Seal.isSealed(other), "sealed");
        check(h, SkillCaster.of(other).refusal(0).filter(SkillCaster.Refusal.SEALED::equals).isPresent(), "no skill: " + SkillCaster.of(other).refusal(0));
        check(h, !SealedInputs.allows(other, CombatInput.TECHNIQUE) && !SealedInputs.allowsFlame(other, true), "neither technique nor flame");
        check(h, SealedInputs.allows(other, CombatInput.GUARD), "but a guard");
        h.runAfterDelay(AGAINST_PLAYERS + 2, () -> {
            check(h, !Seal.isSealed(other), "half as long for a player");
            touch(h, p, other, 3);
            check(h, !Seal.isSealed(other) && Seals.points(other) == 0, "they resist the next one");
        });
        h.runAfterDelay(AGAINST_PLAYERS + RESISTED + 2, () -> {
            touch(h, p, other, 3);
            check(h, Seal.isSealed(other), "five seconds later they do not");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aGuardAddsNoPoint(GameTestHelper h) {
        ServerPlayer p = finger(h, 3);
        ServerPlayer other = facing(h, p, 2);
        touch(h, p, other);
        check(h, Seals.points(other) == 1 && uses(p, FINGER) == 1, "one point: " + Seals.points(other));
        Fighter f = Fighter.of(other);
        f.press(CombatInput.GUARD);
        CombatGameTests.ticks(f, 20);
        touch(h, p, other);
        check(h, f.holdsGuard() && Seals.points(other) == 1 && uses(p, FINGER) == 1, "none more through a guard: " + Seals.points(other));
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aBossKeepsNoPoint(GameTestHelper h) {
        ServerPlayer p = finger(h, 4);
        WitherBoss boss = mob(h, EntityType.WITHER, p, 0, 2);
        float before = boss.getHealth();
        cast(h, p, FINGER);
        check(h, boss.getHealth() < before && Seals.points(boss) == 0, "hurt, and that is all");
        boss.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aSealedCreatureNeitherShootsNorBlowsUp(GameTestHelper h) {
        ServerPlayer p = finger(h, 5);
        Skeleton skeleton = mob(h, EntityType.SKELETON, p, 0, 2);
        Arrow first = arrow(h, skeleton);
        check(h, h.getLevel().addFreshEntity(first), "it shoots");
        first.discard();
        touch(h, p, skeleton, 3);
        check(h, !h.getLevel().addFreshEntity(arrow(h, skeleton)), "no longer");
        skeleton.discard();
        Creeper creeper = mob(h, EntityType.CREEPER, p, 0, 2);
        touch(h, p, creeper, 3);
        creeper.ignite();
        h.runAfterDelay(SEALED - 5, () -> {
            check(h, creeper.isAlive() && creeper.getSwelling(1) < 0.1f, "it waits: " + creeper.getSwelling(1));
            creeper.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theMindOfACreatureComesBack(GameTestHelper h) {
        ServerPlayer p = finger(h, 6);
        Evoker evoker = mob(h, EntityType.EVOKER, p, 0, 2);
        int goals = evoker.goalSelector.getAvailableGoals().size();
        touch(h, p, evoker, 3);
        check(h, evoker.goalSelector.getAvailableGoals().size() < goals, "without its spells");
        h.runAfterDelay(SEALED + 2, () -> {
            check(h, evoker.goalSelector.getAvailableGoals().size() == goals, "all of it: " + evoker.goalSelector.getAvailableGoals().size());
            h.succeed();
        });
    }

    private static Arrow arrow(GameTestHelper h, LivingEntity from) {
        return new Arrow(h.getLevel(), from, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
    }
}
