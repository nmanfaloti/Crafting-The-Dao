package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;
import static net.ctd.ctdmod.gametest.FreeSkillGameTests.*;
import static net.ctd.ctdmod.gametest.LightningStepGameTests.*;
import static net.ctd.ctdmod.gametest.SealingFingerGameTests.facing;
import static net.ctd.ctdmod.gametest.SkillGameTests.qi;

import java.util.Optional;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.skill.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

/** Two who change places. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class StarSwapGameTests {
    static final ResourceLocation SWAP = id("star_swap");
    /** They have the lanes for themselves. */
    private static final String BATCH = "star_swap";
    private static final int STRIKE = 6;

    private static ServerPlayer swapper(GameTestHelper h, int lane) { return who(h, lane, SWAP); }

    private static void refused(GameTestHelper h, ServerPlayer p, String why) {
        float before = qi(p);
        check(h, SkillCaster.of(p).refusal(0).equals(Optional.of(SkillCaster.Refusal.OBSTACLE)), why + ": " + SkillCaster.of(p).refusal(0));
        check(h, SkillCaster.of(p).obstacle(0).isPresent() && !SkillCaster.of(p).cast(0, 0) && qi(p) == before, why + ", for nothing");
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theyChangePlaces(GameTestHelper h) {
        ServerPlayer p = swapper(h, 0);
        Zombie zombie = zombie(h, p, 0, 8);
        zombie.setTarget(p);
        zombie.setYRot(90);
        Vec3 mine = p.position();
        Vec3 theirs = zombie.position();
        cast(h, p, SWAP);
        check(h, p.position().distanceTo(theirs) < 0.05 && zombie.position().distanceTo(mine) < 0.05, "each at the place of the other: " + p.position().subtract(mine));
        check(h, p.getYRot() == 0 && zombie.getYRot() == 90 && zombie.getTarget() == p, "they look where they did, and it still wants them");
        check(h, uses(p, SWAP) == 1, "it served");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anArmorStandWillDo(GameTestHelper h) {
        ServerPlayer p = swapper(h, 1);
        ArmorStand stand = EntityType.ARMOR_STAND.create(h.getLevel());
        stand.setPos(p.position().add(0, 0, 8));
        h.getLevel().addFreshEntity(stand);
        Vec3 theirs = stand.position();
        cast(h, p, SWAP);
        check(h, p.position().distanceTo(theirs) < 0.05, "swapped with it");
        stand.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void nothingIsPaidWithoutAPlace(GameTestHelper h) {
        ServerPlayer p = swapper(h, 2);
        refused(h, p, "nobody");
        WitherBoss boss = mob(h, EntityType.WITHER, p, 0, 8);
        refused(h, p, "a boss");
        boss.discard();
        // a ravager does not fit between two walls
        Ravager ravager = mob(h, EntityType.RAVAGER, p, 0, 8);
        BlockPos feet = p.blockPosition();
        for (int y = 0; y <= 2; y++) for (int side = -1; side <= 1; side += 2) set(h, feet.offset(side, y, 0), Blocks.STONE.defaultBlockState());
        refused(h, p, "no room");
        for (int y = 0; y <= 2; y++) for (int side = -1; side <= 1; side += 2) set(h, feet.offset(side, y, 0), Blocks.AIR.defaultBlockState());
        ravager.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void whatCannotBeDoneAnyMoreIsGivenBack(GameTestHelper h) {
        ServerPlayer p = swapper(h, 3);
        Zombie zombie = zombie(h, p, 0, 8);
        Vec3 mine = p.position();
        float before = qi(p);
        check(h, SkillCaster.of(p).cast(0, 0) && qi(p) < before, "paid");
        ticks(p, STRIKE - 1);
        zombie.discard();
        ticks(p, 8);
        check(h, p.position().equals(mine) && Math.abs(qi(p) - before) < 1 && uses(p, SWAP) == 0, "given back: " + qi(p));
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPlayerFallsSoftlyAndResists(GameTestHelper h) {
        ServerPlayer p = swapper(h, 4);
        ServerPlayer other = facing(h, p, 8);
        cast(h, p, SWAP);
        check(h, other.hasEffect(MobEffects.SLOW_FALLING) && p.hasEffect(MobEffects.SLOW_FALLING), "both fall slowly");
        p.setYRot(180);
        p.setYHeadRot(180);
        refused(h, p, "they resist");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "formations", timeoutTicks = 400)
    public static void noOneLeavesAPrisonSo(GameTestHelper h) {
        FormationScene.play(h, "swap_prison", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, new BlockPos(0, 0, 1));
            s.run(owner, FormationScene.formation("five_elements_prison"), BlockPos.ZERO, 3);
            ServerPlayer captive = s.player("captive", FormationLevel.NOVICE, new BlockPos(0, 0, 2));
            qi(captive, SkillGameTests.ALL, levelOf(5));
            SkillKnowledge.set(captive, PlayerSkills.NONE.with(SWAP));
            captive.moveTo(captive.getX(), captive.getY(), captive.getZ(), 0, 0);
            captive.setYHeadRot(0);
            captive.setOnGround(true);
            s.ticks(40);
            check(h, captive.hasData(CTDAttachments.CONFINEMENT), "held by the prison");
            s.mob(EntityType.ZOMBIE, new BlockPos(0, 0, 10));
            refused(h, captive, "the prison holds them");
        });
    }
}
