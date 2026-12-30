package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.FreeSkillGameTests.*;
import static net.ctd.ctdmod.gametest.LightningStepGameTests.*;
import static net.ctd.ctdmod.gametest.SkillGameTests.qi;

import java.util.List;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.skill.Seal;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.effect.EmptySkin;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

/** The blow that only finds an empty skin. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class CicadaMoultGameTests {
    static final ResourceLocation MOULT = id("cicada_moult");
    /** They have the lanes for themselves. */
    private static final String BATCH = "cicada_moult";
    /** Ticks they wait for a blow, and those a skin stays. */
    private static final int WINDOW = 8, LIFE = 40;
    /** Ticks before the palm, and what it does. */
    private static final int DELAY = 5;
    private static final float DAMAGE = 5;

    private static ServerPlayer waiting(GameTestHelper h, int lane) {
        ServerPlayer p = who(h, lane, MOULT);
        check(h, SkillCaster.of(p).cast(0, 0), "cast: " + SkillCaster.of(p).refusal(0));
        ticks(p, 2);
        return p;
    }

    /** One that looks at them, and wants them. */
    private static Zombie facing(GameTestHelper h, ServerPlayer p, double far) {
        Zombie zombie = zombie(h, p, 0, far);
        // the sun burns whoever has nothing on their head, and not at the same time in each run
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_BUTTON));
        zombie.setYRot(180);
        zombie.setYHeadRot(180);
        zombie.setTarget(p);
        return zombie;
    }

    private static List<EmptySkin> skins(GameTestHelper h, Vec3 at) {
        return h.getLevel().getEntitiesOfClass(EmptySkin.class, EntityType.PLAYER.getDimensions().makeBoundingBox(at));
    }

    private static boolean struck(ServerPlayer p, DamageSource source) {
        float before = p.getHealth();
        p.invulnerableTime = 0;
        p.hurt(source, 4);
        return p.getHealth() < before;
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theBlowFindsAnEmptySkin(GameTestHelper h) {
        ServerPlayer p = waiting(h, 0);
        Zombie zombie = facing(h, p, 2);
        Vec3 start = p.position();
        check(h, !struck(p, p.damageSources().mobAttack(zombie)), "it touches nothing");
        check(h, at(p, start, 0, 0, 3.5), "behind them: " + p.position().subtract(start));
        check(h, Math.abs(Math.abs(p.getYRot()) - 180) < 1, "and looking at their back: " + p.getYRot());
        check(h, uses(p, MOULT) == 1 && !SkillCaster.of(p).isCasting(), "it served, they are free at once");
        List<EmptySkin> skins = skins(h, start);
        check(h, skins.size() == 1 && zombie.getTarget() == skins.getFirst(), "the skin stays, and it wants it: " + zombie.getTarget());
        check(h, struck(p, p.damageSources().mobAttack(zombie)), "only one blow");
        EmptySkin skin = skins.getFirst();
        skin.tickCount = LIFE - 1;
        skin.tick();
        check(h, !skin.isRemoved(), "still there");
        skin.tickCount = LIFE;
        skin.tick();
        check(h, skin.isRemoved() && zombie.getTarget() == p, "dust: it wants them again");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aFighterLosesPosture(GameTestHelper h) {
        ServerPlayer p = waiting(h, 5);
        ServerPlayer other = SealingFingerGameTests.facing(h, p, 2);
        float posture = Fighter.of(other).posture().value();
        check(h, !struck(p, p.damageSources().playerAttack(other)), "it touches nothing");
        check(h, Fighter.of(other).posture().value() == posture, "not yet");
        float health = other.getHealth();
        // no other tick of theirs meanwhile: posture comes back by itself
        h.runAfterDelay(DELAY + 1, () -> {
            check(h, posture - Fighter.of(other).posture().value() > 13, "less posture: " + Fighter.of(other).posture().value());
            check(h, Math.abs(health - other.getHealth() - DAMAGE / 2) < 0.05, "half as much for a player: " + other.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void thePalmComesByItself(GameTestHelper h) {
        ServerPlayer p = waiting(h, 6);
        Zombie zombie = facing(h, p, 2);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        float before = zombie.getHealth();
        struck(p, p.damageSources().mobAttack(zombie));
        check(h, zombie.getHealth() == before, "not at once");
        h.runAfterDelay(DELAY + 1, () -> {
            check(h, Math.abs(before - zombie.getHealth() - DAMAGE) < 0.05, "one palm: " + zombie.getHealth());
        });
        h.runAfterDelay(3 * DELAY, () -> {
            check(h, Math.abs(before - zombie.getHealth() - DAMAGE) < 0.05, "and only one: " + zombie.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void sealedOrTooFarThereIsNoPalm(GameTestHelper h) {
        ServerPlayer p = waiting(h, 7);
        Zombie zombie = facing(h, p, 2);
        float before = zombie.getHealth();
        struck(p, p.damageSources().mobAttack(zombie));
        Seal.put(p, 20);
        ServerPlayer other = waiting(h, 8);
        Zombie gone = facing(h, other, 2);
        struck(other, other.damageSources().mobAttack(gone));
        gone.setPos(gone.position().add(0, 0, -5));
        h.runAfterDelay(2 * DELAY, () -> {
            check(h, zombie.getHealth() == before, "sealed: " + zombie.getHealth());
            check(h, gone.getHealth() == before, "too far: " + gone.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void fromFarTheyOnlyStepBack(GameTestHelper h) {
        ServerPlayer p = waiting(h, 1);
        // their floor goes no farther than two blocks behind them
        p.setPos(p.position().add(0, 0, 1.5));
        Zombie archer = facing(h, p, 13);
        Vec3 start = p.position();
        Arrow arrow = EntityType.ARROW.create(h.getLevel());
        arrow.setPos(p.position().add(0, 1, 1));
        check(h, !struck(p, p.damageSources().arrow(arrow, archer)), "it touches nothing");
        check(h, at(p, start, 0, 0, -3), "three blocks back: " + p.position().subtract(start));
        check(h, skins(h, start).size() == 1, "the skin stays");
        float before = archer.getHealth();
        h.runAfterDelay(2 * DELAY, () -> {
            check(h, archer.getHealth() == before, "no palm: " + archer.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void withoutABlowItIsLost(GameTestHelper h) {
        ServerPlayer p = who(h, 2, MOULT);
        float before = qi(p);
        Vec3 start = p.position();
        Zombie zombie = facing(h, p, 2);
        check(h, SkillCaster.of(p).cast(0, 0), "cast");
        ticks(p, 1 + WINDOW);
        check(h, struck(p, p.damageSources().mobAttack(zombie)), "too late");
        check(h, qi(p) < before && uses(p, MOULT) == 0, "the Qi is lost");
        check(h, p.position().equals(start) && skins(h, start).isEmpty(), "nothing happened");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void whatStrikesAllAroundPasses(GameTestHelper h) {
        ServerPlayer p = waiting(h, 3);
        Zombie zombie = facing(h, p, 2);
        check(h, struck(p, p.damageSources().explosion(zombie, zombie)), "an explosion");
        check(h, struck(p, p.damageSources().fall()), "a fall");
        check(h, uses(p, MOULT) == 0, "it still waits");
        check(h, !struck(p, p.damageSources().mobAttack(zombie)), "for this one");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void withoutAPlaceTheyStay(GameTestHelper h) {
        ServerPlayer p = waiting(h, 4);
        Zombie zombie = facing(h, p, 2);
        Vec3 start = p.position();
        BlockPos feet = zombie.blockPosition();
        List<BlockPos> walls = List.of(feet.offset(1, 0, 0), feet.offset(-1, 0, 0), feet.offset(0, 0, 1));
        for (BlockPos wall : walls) for (int y = 0; y <= 2; y++) set(h, wall.above(y), Blocks.STONE.defaultBlockState());
        boolean struck = struck(p, p.damageSources().mobAttack(zombie));
        for (BlockPos wall : walls) for (int y = 0; y <= 2; y++) set(h, wall.above(y), Blocks.AIR.defaultBlockState());
        check(h, !struck && p.position().equals(start), "avoided all the same, where they were: " + p.position().subtract(start));
        check(h, uses(p, MOULT) == 1, "it served");
        h.succeed();
    }
}
