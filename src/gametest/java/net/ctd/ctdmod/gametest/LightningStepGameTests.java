package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;
import static net.ctd.ctdmod.gametest.SkillGameTests.caster;
import static net.ctd.ctdmod.gametest.SkillGameTests.qi;

import java.util.*;

import net.ctd.ctdmod.alchemy.flame.Grip;
import net.ctd.ctdmod.alchemy.flame.Stuns;
import net.ctd.ctdmod.data.*;
import net.ctd.ctdmod.skill.*;
import net.ctd.ctdmod.skill.effect.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

/** The step of lightning: where it goes, what stops it, who touches it, and the images it leaves. Each test has a lane of its own, high above all the others. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class LightningStepGameTests {
    static final ResourceLocation STEP = ResourceLocation.fromNamespaceAndPath("ctdmod", "lightning_step");
    /** First level of the fourth realm. */
    static final int FOUNDATION = 13;
    /** Of its JSON: when it strikes, when each leap begins and when all is over, in ticks from the press. */
    static final int STRIKE = 2, SECOND = STRIKE + 3, THIRD = STRIKE + 6, ARRIVED = STRIKE + 8, LIFE = 40;
    static final float ALL = SkillGameTests.ALL;

    /** Someone on a floor of stone 7 wide and 18 long, who looks along it. */
    static ServerPlayer onLane(GameTestHelper h, int lane, int uses) {
        ServerPlayer p = caster(h);
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(ALL, ALL, FOUNDATION));
        SkillKnowledge.set(p, new PlayerSkills(Map.of(STEP, uses), List.of(Optional.of(STEP))));
        BlockPos start = h.absolutePos(new BlockPos(4, 20 + 12 * lane, 4));
        for (int x = -3; x <= 3; x++) for (int z = -2; z <= 15; z++) set(h, start.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        p.moveTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0, 0);
        p.setYHeadRot(0);
        p.setOnGround(true);
        unprotected(p);
        return p;
    }

    static void set(GameTestHelper h, BlockPos at, BlockState state) { h.getLevel().setBlockAndUpdate(at, state); }

    static void ticks(ServerPlayer p, int n) { for (int i = 0; i < n; i++) SkillCaster.of(p).tick(); }

    static boolean at(Entity e, Vec3 start, double x, double y, double z) { return e.position().distanceTo(start.add(x, y, z)) < 0.05; }

    static List<LightningImage> images(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(LightningImage.class, p.getBoundingBox().inflate(30, 4, 30), i -> i.owner() == p.getId());
    }

    /** The images as they are at this age, whatever the game has loaded around them. */
    static void live(List<LightningImage> images, int age) { for (LightningImage i : images) { i.tickCount = age; if (!i.isRemoved()) i.tick(); } }

    static Zombie zombie(GameTestHelper h, ServerPlayer p, double x, double z) { return mob(h, EntityType.ZOMBIE, p, x, z); }

    @GameTest(template = "empty")
    public static void threeLeapsFromSideToSide(GameTestHelper h) {
        ServerPlayer p = onLane(h, 0, 0);
        Vec3 start = p.position();
        zombie(h, p, -0.6, 1.5);
        check(h, SkillCaster.of(p).cast(0, 0) && Math.abs(qi(p) - ALL * 0.95f) < 1, "five hundredths: " + qi(p));
        ticks(p, STRIKE - 1);
        check(h, at(p, start, 0, 0, 0), "gathered first");
        ticks(p, 1);
        check(h, at(p, start, -1.3, 0, 3), "to the right, through a zombie: " + p.position().subtract(start));
        ticks(p, SECOND - STRIKE);
        check(h, at(p, start, 1.3, 0, 6), "to the left: " + p.position().subtract(start));
        ticks(p, ARRIVED - SECOND);
        check(h, at(p, start, 0, 0, 9), "nine blocks: " + p.position().subtract(start));
        List<LightningImage> images = images(p);
        check(h, images.size() == 3 && images.stream().anyMatch(i -> at(i, start, 0, 0, 0)) && images.stream().anyMatch(i -> at(i, start, -1.3, 0, 3))
                && images.stream().anyMatch(i -> at(i, start, 1.3, 0, 6)), "one where each leap began: " + images.size());
        check(h, SkillKnowledge.of(p).uses(STEP) == 1, "it served");
        live(images, LIFE - 1);
        check(h, images(p).size() == 3, "they stay");
        live(images, LIFE);
        check(h, images(p).isEmpty(), "two seconds");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nothingTouchesALeap(GameTestHelper h) {
        ServerPlayer p = onLane(h, 1, 0);
        Zombie zombie = zombie(h, p, 2, 2);
        SkillCaster.of(p).cast(0, 0);
        var blow = p.damageSources().mobAttack(zombie);
        for (int i = 1; i <= ARRIVED + 1; i++) {
            ticks(p, 1);
            p.invulnerableTime = 0;
            float before = p.getHealth();
            p.hurt(blow, 1);
            boolean leaps = i == STRIKE || i == SECOND || i == THIRD || i == THIRD + 1;
            check(h, (p.getHealth() == before) == leaps, "tick " + i + (leaps ? ": in a leap" : ": between them"));
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void wallsAndHolesStopIt(GameTestHelper h) {
        ServerPlayer p = onLane(h, 2, 0);
        Vec3 start = p.position();
        BlockPos feet = p.blockPosition();
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 3; y++) set(h, feet.offset(x, y, 5), Blocks.STONE.defaultBlockState());
        // a closed door is a wall: the only way through
        set(h, feet.offset(0, 0, 5), Blocks.OAK_DOOR.defaultBlockState());
        set(h, feet.offset(0, 1, 5), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        run(p);
        double far = p.getZ() - start.z;
        check(h, far > 3.8 && far <= 4.71, "before the wall: " + far);

        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 3; y++) set(h, feet.offset(x, y, 5), (y == 0 ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        back(p, start);
        run(p);
        check(h, at(p, start, 0, 0, 9), "over a step, and down again: " + p.position().subtract(start));

        for (int x = -3; x <= 3; x++) { set(h, feet.offset(x, 0, 5), Blocks.AIR.defaultBlockState()); for (int z = 5; z <= 6; z++) set(h, feet.offset(x, -1, z), Blocks.AIR.defaultBlockState()); }
        back(p, start);
        run(p);
        check(h, p.getY() == start.y && p.getZ() - start.z < 5, "before a hole: " + p.position().subtract(start));

        back(p, start);
        p.setOnGround(false);
        run(p);
        check(h, at(p, start, 0, 0, 9), "over it for who has jumped: " + p.position().subtract(start));

        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 2; y++) set(h, feet.offset(x, y, 1), Blocks.STONE.defaultBlockState());
        back(p, start);
        int uses = SkillKnowledge.of(p).uses(STEP);
        run(p);
        check(h, p.getZ() - start.z < 0.3 && SkillKnowledge.of(p).uses(STEP) == uses, "against a wall it does not serve");
        h.succeed();
    }

    static void run(ServerPlayer p) {
        SkillCaster.of(p).cast(0, 0);
        ticks(p, 16);
    }

    static void back(ServerPlayer p, Vec3 start) {
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(ALL, ALL, FOUNDATION));
        p.moveTo(start.x, start.y, start.z, 0, 0);
        p.setOnGround(true);
    }

    @GameTest(template = "empty")
    public static void theKeysTellTheWay(GameTestHelper h) {
        ServerPlayer p = onLane(h, 3, 0);
        Vec3 start = p.position();
        p.moveTo(start.x, start.y, start.z + 9, 0, 0);
        SkillCaster.of(p).cast(0, 180);
        ticks(p, ARRIVED);
        check(h, at(p, start, 0, 0, 0) && p.getYRot() == 0, "backwards, still looking ahead: " + p.position().subtract(start));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theLastRankGoesFartherWithOneMore(GameTestHelper h) {
        ServerPlayer p = onLane(h, 4, 350);
        Vec3 start = p.position();
        SkillCaster.of(p).cast(0, 0);
        ticks(p, ARRIVED);
        check(h, at(p, start, 0, 0, 13), "a block for each rank: " + p.position().subtract(start));
        check(h, images(p).size() == 4, "four images: " + images(p).size());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void monstersWantTheNearestImage(GameTestHelper h) {
        ServerPlayer p = onLane(h, 5, 0);
        Vec3 start = p.position();
        Zombie near = zombie(h, p, 2, 0);
        Zombie far = zombie(h, p, 2, 6);
        Zombie calm = zombie(h, p, -2, 0);
        near.setTarget(p);
        far.setTarget(p);
        SkillCaster.of(p).cast(0, 0);
        ticks(p, ARRIVED);
        check(h, near.getTarget() instanceof LightningImage first && at(first, start, 0, 0, 0), "the one at the start");
        check(h, far.getTarget() instanceof LightningImage last && at(last, start, 1.3, 0, 6), "the last one");
        check(h, calm.getTarget() == null, "only those who wanted them");
        Entity first = near.getTarget();
        near.doHurtTarget(first);
        check(h, first.isRemoved() && near.getTarget() instanceof LightningImage next && next != first, "then the next one");
        live(images(p), LIFE);
        check(h, near.getTarget() == p && far.getTarget() == p, "then their enemy again");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void whoStrikesAnImageIsStunned(GameTestHelper h) {
        ServerPlayer p = onLane(h, 6, 0);
        SkillCaster.of(p).cast(0, 0);
        ticks(p, ARRIVED);
        List<LightningImage> images = images(p);
        check(h, !images.get(0).hurt(p.damageSources().playerAttack(p), 5) && !images.get(0).isRemoved(), "not by its own caster");
        ServerPlayer other = player(h, 4.5, 6.5, 180, GameType.SURVIVAL);
        other.attack(images.get(0));
        check(h, images.get(0).isRemoved() && Grip.isStunned(other), "it bursts");
        check(h, !images.get(1).isRemoved(), "that one only");
        // a player of the tests does not live on by themself: a zombie does
        Zombie zombie = zombie(h, p, 2, -9);
        zombie.doHurtTarget(images.get(2));
        check(h, images.get(2).isRemoved() && Grip.isStunned(zombie), "a monster too");
        h.runAfterDelay(13, () -> {
            check(h, !Grip.isStunned(zombie), "half a second");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aStunEndsIt(GameTestHelper h) {
        ServerPlayer p = onLane(h, 7, 0);
        Vec3 start = p.position();
        SkillCaster.of(p).cast(0, 0);
        ticks(p, STRIKE + 1);
        Stuns.stun(p, 10);
        ticks(p, ARRIVED);
        check(h, at(p, start, -1.3, 0, 3) && !LightningStep.isLeaping(p) && !SkillCaster.of(p).isCasting(), "it goes no farther: " + p.position().subtract(start));
        h.succeed();
    }

    /** A foot falls when the code lands. */
    @GameTest(template = "empty")
    public static void theFeetFallWhenTheLeapsEnd(GameTestHelper h) {
        Skill skill = Skills.get(h.getLevel().registryAccess(), STEP).orElseThrow();
        var stomps = movement(h, SkillGesture.STYLE, skill.gesture().movement()).getAsJsonArray("stomps");
        List<LightningStep.Leap> leaps = ((LightningStep) skill.effect()).leaps();
        check(h, stomps.size() == leaps.size(), "as many");
        for (int i = 0; i < leaps.size(); i++) {
            check(h, Math.abs(stomps.get(i).getAsFloat() * 20 - skill.gesture().strike() - leaps.get(i).at() - leaps.get(i).ticks()) < 0.1f, "leap " + i);
        }
        h.succeed();
    }
}
