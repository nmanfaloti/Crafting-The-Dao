package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.FreeSkillGameTests.*;
import static net.ctd.ctdmod.gametest.LightningStepGameTests.*;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.ward.Wards;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

/** The bell that takes the blows, then rings. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class GuardianBellGameTests {
    static final ResourceLocation BELL = id("guardian_bell");
    /** They have the lanes for themselves. */
    private static final String BATCH = "guardian_bell";
    /** Ticks before it is around them, and those it takes to be let go. */
    private static final int STRIKE = 6, GOES = 14;

    private static ServerPlayer inside(GameTestHelper h, int lane) {
        ServerPlayer p = who(h, lane, BELL);
        check(h, SkillCaster.of(p).cast(0, 0), "cast: " + SkillCaster.of(p).refusal(0));
        ticks(p, STRIKE + 2);
        return p;
    }

    private static void ring(ServerPlayer p) {
        SkillCaster.of(p).letGo();
        ticks(p, GOES);
    }

    /** What a blow takes from their health. */
    private static float lost(ServerPlayer p, DamageSource source, float amount) {
        float before = p.getHealth();
        p.invulnerableTime = 0;
        p.hurt(source, amount);
        return before - p.getHealth();
    }

    private static boolean about(float a, float b) { return Math.abs(a - b) < 0.05f; }

    @GameTest(template = "empty", batch = BATCH)
    public static void itTakesFourFifths(GameTestHelper h) {
        ServerPlayer p = who(h, 0, BELL);
        float bare = lost(p, p.damageSources().magic(), 10);
        p.setHealth(p.getMaxHealth());
        check(h, SkillCaster.of(p).cast(0, 0), "cast");
        ticks(p, STRIKE + 2);
        float in = lost(p, p.damageSources().magic(), 10);
        check(h, bare > 0 && about(in, bare * 0.2f), "a fifth of " + bare + ": " + in);
        check(h, about(lost(p, p.damageSources().drown(), 2), bare * 0.2f), "it does not breathe for them");
        check(h, Wards.keepsOut(p), "no fist leaves anything in them");
        ring(p);
        check(h, !Wards.keepsOut(p) && about(lost(p, p.damageSources().magic(), 1), bare * 0.1f), "it is gone");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theirPostureHolds(GameTestHelper h) {
        ServerPlayer p = who(h, 1, BELL);
        Zombie zombie = zombie(h, p, 0, 2);
        float whole = Fighter.of(p).posture().value();
        lost(p, p.damageSources().mobAttack(zombie), 4);
        check(h, Fighter.of(p).posture().value() < whole, "without it they lose some");
        p.setHealth(p.getMaxHealth());
        Fighter.of(p).posture().set(whole);
        check(h, SkillCaster.of(p).cast(0, 0), "cast: " + SkillCaster.of(p).refusal(0));
        ticks(p, STRIKE + 2);
        lost(p, p.damageSources().mobAttack(zombie), 4);
        check(h, about(Fighter.of(p).posture().value(), whole), "with it, none: " + Fighter.of(p).posture().value());
        ring(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void tooMuchCracksIt(GameTestHelper h) {
        ServerPlayer p = inside(h, 2);
        Zombie zombie = zombie(h, p, 0, 3);
        float posture = Fighter.of(p).posture().value();
        p.setHealth(p.getMaxHealth());
        // it stops 24 half hearts of 30, and has room for 20
        lost(p, p.damageSources().magic(), 30);
        check(h, p.isAlive() && !Wards.keepsOut(p), "it cracked");
        check(h, about(Fighter.of(p).posture().value(), posture - 40), "it costs them: " + Fighter.of(p).posture().value());
        ticks(p, 1);
        check(h, !SkillCaster.of(p).isHeld(), "the hands let go");
        ring(p);
        check(h, zombie.getHealth() == zombie.getMaxHealth() && uses(p, BELL) == 0, "it does not ring");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void itGivesBackHalfOfWhatItTook(GameTestHelper h) {
        ServerPlayer p = inside(h, 3);
        Zombie near = zombie(h, p, 0, 3);
        Zombie far = zombie(h, p, 0, 8);
        Zombie sheltered = zombie(h, p, 0, -3);
        BlockPos wall = p.blockPosition().offset(0, 0, -2);
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 3; y++) set(h, wall.offset(x, y, 0), Blocks.STONE.defaultBlockState());
        // only those who fight have a posture
        ServerPlayer other = SealingFingerGameTests.facing(h, p, 4);
        float posture = Fighter.of(other).posture().value();
        lost(p, p.damageSources().magic(), 10);
        ring(p);
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 3; y++) set(h, wall.offset(x, y, 0), Blocks.AIR.defaultBlockState());
        check(h, about(near.getMaxHealth() - near.getHealth(), 4), "half of 8: " + near.getHealth());
        // it was filled to 8 of 20
        check(h, about(posture - Fighter.of(other).posture().value(), 22), "their posture: " + Fighter.of(other).posture().value());
        check(h, near.getDeltaMovement().z > 0.1, "thrown back: " + near.getDeltaMovement());
        check(h, far.getHealth() == far.getMaxHealth() && sheltered.getHealth() == sheltered.getMaxHealth(), "neither who is far nor who is behind a wall");
        check(h, uses(p, BELL) == 1, "it served");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anEmptyBellHurtsNobody(GameTestHelper h) {
        ServerPlayer p = inside(h, 4);
        Zombie zombie = zombie(h, p, 0, 3);
        ring(p);
        check(h, zombie.getHealth() == zombie.getMaxHealth() && uses(p, BELL) == 0, "it only sounds");
        check(h, !SkillCaster.of(p).isCasting(), "they are free");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void nobodyHoldsItForEver(GameTestHelper h) {
        ServerPlayer p = inside(h, 5);
        ticks(p, 60 + GOES);
        check(h, !Wards.keepsOut(p) && !SkillCaster.of(p).isCasting(), "three seconds at most");
        h.succeed();
    }
}
