package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;

import java.util.List;

import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.score.Beat;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.shape.HighTideShape;
import net.ctd.ctdmod.skill.art.shape.MoonCutShape;
import net.ctd.ctdmod.skill.art.shape.PartedSeaShape;
import net.ctd.ctdmod.skill.art.shape.RainCutsShape;
import net.ctd.ctdmod.skill.art.shape.ReflectionShape;
import net.ctd.ctdmod.skill.art.shape.SheatheShape;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The cuts that open later, the sea and the moon of the head of Dongying: see docs/specs/sects-v2.md. Whoever stands still is struck, and there is always a way out near enough. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class DongyingLeaderGameTests {
    /** What a player runs in a tick, in blocks. */
    private static final double RUNS = 0.28;
    private static final int SEEDS = 24;
    private static final Vec3 AHEAD = new Vec3(0, 0, 1);

    /** From their author to them, in blocks: both on this side of the wall of the test, that stops whoever runs. */
    private static final double INSIDE = 3;

    private static ScoreShape shape(GameTestHelper h, String name) {
        return (ScoreShape) ((QiArt) Skills.get(h.getLevel().registryAccess(), ResourceLocation.parse("ctdmod:" + name)).orElseThrow().effect()).shape();
    }

    private static AABB body(Vec3 feet) {
        return AABB.ofSize(feet.add(0, 0.9, 0), 0.6, 1.8, 0.6);
    }

    private static boolean strikes(List<Beat> beats, Vec3 feet) {
        return beats.stream().anyMatch(beat -> beat.share() > 0 && beat.zone().touches(body(feet)));
    }

    private static List<Beat> at(Score score, int tick) {
        return score.beats().stream().filter(beat -> beat.at() == tick).toList();
    }

    private static Score written(GameTestHelper h, ScoreShape shape, Vec3 origin, Vec3 prey, long seed) {
        Score score = new Score(h.getLevel(), origin, AHEAD, prey, seed);
        shape.write(score);
        score.calls().forEach(call -> score.find(call.which(), prey));
        return score.again(shape);
    }

    private static Vec3 prey(GameTestHelper h) {
        Vec3 at = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        return new Score(h.getLevel(), at, AHEAD, at, 0).ground(at);
    }

    private static Mark mark(Score score, int index) {
        return score.marks().stream().filter(mark -> mark.index() == index).findFirst().orElseThrow();
    }

    /** How far the nearest place is where nothing strikes. */
    private static double nearest(List<Beat> beats, Vec3 prey) {
        for (double far = 0.25; far < 20; far += 0.25) {
            for (int turn = 0; turn < 360; turn += 15) {
                if (!strikes(beats, prey.add(Score.turned(AHEAD, turn).scale(far)))) {
                    return far;
                }
            }
        }
        return 20;
    }

    @GameTest(template = "empty")
    public static void nothingHappensUntilTheBladeIsHome(GameTestHelper h) {
        SheatheShape shape = (SheatheShape) shape(h, "back_in_sheath");
        Vec3 prey = prey(h);
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey.subtract(0, 0, INSIDE), prey, seed);
            check(h, score.marks().size() == shape.passes() && score.beats().stream().allMatch(beat -> beat.at() == shape.opens()), "all of them open together");
            check(h, strikes(score.beats(), prey), "whoever does not move is struck");
            check(h, score.beats().stream().map(Beat::group).distinct().count() == 1, "only once");
            check(h, nearest(score.beats(), prey) <= RUNS * shape.waits(), "no time to leave the last way: " + nearest(score.beats(), prey));
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void oneCanStandBetweenTheCutsOfTheRain(GameTestHelper h) {
        RainCutsShape shape = (RainCutsShape) shape(h, "hundred_cuts");
        Vec3 prey = prey(h);
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey.subtract(0, 0, 8), prey, seed);
            check(h, strikes(score.beats(), prey), "one of them is through whoever does not move");
            check(h, nearest(score.beats(), prey) <= RUNS * (shape.waits() - 4), "too far to go: " + nearest(score.beats(), prey));
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theSeaLeavesALane(GameTestHelper h) {
        PartedSeaShape shape = (PartedSeaShape) shape(h, "parted_sea");
        Vec3 prey = prey(h);
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey.subtract(0, 0, 8), prey, seed);
            Mark lane = mark(score, 0);
            Vec3 on = lane.place().add(lane.way().scale(prey.subtract(lane.place()).dot(lane.way())));
            check(h, strikes(score.beats(), prey), "it takes whoever does not move");
            check(h, !strikes(score.beats(), on), "nothing goes through the lane");
            check(h, on.distanceTo(prey) <= RUNS * shape.timing().warn(), "too far to go: " + on.distanceTo(prey));
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theReflectionCutsFromTheOtherSide(GameTestHelper h) {
        ReflectionShape shape = (ReflectionShape) shape(h, "reflection");
        Vec3 prey = prey(h), author = prey.subtract(0, 0, 8);
        check(h, shape.half() + 0.3 <= RUNS * shape.timing().warn(), "no time to leave one");
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, author, prey, seed);
            for (int i = 0; i < shape.count(); i++) {
                Mark cut = mark(score, i);
                check(h, cut.place().subtract(prey).dot(author.subtract(prey)) < 0, "it stands across from its author");
                check(h, strikes(at(score, cut.at()), prey), "and cuts them");
            }
        }
        h.succeed();
    }

    /** The water never closes over the last rock. */
    @GameTest(template = "empty")
    public static void aRockIsLeftUntilTheTideGoes(GameTestHelper h) {
        HighTideShape shape = (HighTideShape) trial(h, 1);
        Vec3 middle = prey(h);
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, middle, middle, seed);
            for (int i = 0; i < shape.cuts(); i++) {
                Mark cut = mark(score, i);
                List<Mark> standing = score.marks().stream().filter(mark -> mark.index() >= HighTideShape.ROCKS && mark.until() > cut.at()).toList();
                check(h, standing.size() == shape.rocks() - i, standing.size() + " rocks at the cut " + i);
                check(h, strikes(at(score, cut.at()), middle) && !strikes(at(score, cut.at()), middle.add(0, shape.low() + 0.05, 0)), "one jumps over it");
                check(h, standing.stream().noneMatch(rock -> strikes(at(score, cut.at()), rock.place())), "a rock spares whoever is on it");
            }
        }
        h.succeed();
    }

    /** One jumps over a low one, and crouches under a high one. */
    @GameTest(template = "empty")
    public static void theMoonIsCutHighOrLow(GameTestHelper h) {
        MoonCutShape shape = (MoonCutShape) shape(h, "moon_in_two");
        Vec3 middle = prey(h);
        check(h, shape.timing().warn() >= 20, "no time to see which it is");
        boolean[] seen = new boolean[2];
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, middle, middle, seed);
            Mark cut = mark(score, 0);
            boolean high = shape.isHigh(cut.length());
            seen[high ? 1 : 0] = true;
            Vec3 there = middle.add(9, 0, 4);
            AABB crouched = AABB.ofSize(there.add(0, 0.75, 0), 0.6, 1.5, 0.6);
            check(h, strikes(at(score, cut.at()), there), "it takes whoever stands");
            check(h, strikes(at(score, cut.at()), there.add(0, 1, 0)) == high, "whoever jumps is spared by a low one only");
            check(h, at(score, cut.at()).stream().anyMatch(beat -> beat.zone().touches(crouched)) != high, "whoever crouches is spared by a high one only");
        }
        check(h, seen[0] && seen[1], "it is always the same");
        h.succeed();
    }

    private static ScoreShape trial(GameTestHelper h, int phase) {
        return (ScoreShape) h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SECT).get(ResourceLocation.parse("ctdmod:dongying")).members().get("leader").leader().orElseThrow()
                .phases().get(phase).trial().orElseThrow().waves().getFirst().art().shape();
    }

    /** The shoal is flat, and closed all around. */
    static void theShoalIsClosed(GameTestHelper h, ServerLevel there, BlockPos middle) {
        check(h, BossWorld.is(there) && there.dimension().location().getPath().equals("moon_tide"), "in their own world: " + there.dimension().location());
        for (int x = -24; x <= 24; x++) {
            for (int z = -24; z <= 24; z++) {
                if (x * x + z * z < 24 * 24) {
                    BlockPos feet = middle.offset(x, 0, z);
                    check(h, there.getBlockState(feet.below()).isCollisionShapeFullBlock(there, feet.below()) && there.getBlockState(feet).isAir() && there.getBlockState(feet.above()).isAir(), "one stands everywhere, but at " + x + " " + z);
                }
            }
        }
        for (int degrees = 0; degrees < 360; degrees++) {
            boolean closed = false;
            for (double far = 24; far < 29 && !closed; far += 0.25) {
                BlockPos at = middle.offset((int) Math.floor(Math.cos(Math.toRadians(degrees)) * far), 1, (int) Math.floor(Math.sin(Math.toRadians(degrees)) * far));
                closed = !there.getBlockState(at).getCollisionShape(there, at).isEmpty();
            }
            check(h, closed, "open at " + degrees + " degrees");
        }
    }
}
