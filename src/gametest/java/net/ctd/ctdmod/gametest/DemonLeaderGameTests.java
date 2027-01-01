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
import net.ctd.ctdmod.skill.art.shape.BlackHeartShape;
import net.ctd.ctdmod.skill.art.shape.BlackSunShape;
import net.ctd.ctdmod.skill.art.shape.BlackTrailShape;
import net.ctd.ctdmod.skill.art.shape.DemonStepsShape;
import net.ctd.ctdmod.skill.art.shape.EclipseShape;
import net.ctd.ctdmod.skill.art.shape.LastLightShape;
import net.ctd.ctdmod.skill.art.shape.NineHellsShape;
import net.ctd.ctdmod.skill.art.shape.SootShape;
import net.ctd.ctdmod.skill.art.shape.ThroneShape;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The black fire and the light that the head of the Heavenly Demon takes away: see docs/specs/sects-v2.md. Whoever stands still is struck, and there is always a way out near enough. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class DemonLeaderGameTests {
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
    public static void sootBurnsForAWhile(GameTestHelper h) {
        SootShape shape = (SootShape) shape(h, "soot_arc");
        Vec3 prey = prey(h);
        Score score = written(h, shape, prey.subtract(0, 0, 8), prey, 1);
        int lights = shape.timing().delay();
        check(h, strikes(at(score, lights), prey), "it takes fire under them");
        check(h, strikes(at(score, lights + shape.burns()), prey), "and still burns later");
        check(h, nearest(score.beats(), prey) <= RUNS * shape.timing().warn(), "no time to leave it");
        h.succeed();
    }

    /** At any moment of the black sun, the shadow is a short walk from where it was. */
    @GameTest(template = "empty")
    public static void theShadowsTurnSlowlyEnough(GameTestHelper h) {
        BlackSunShape[] shapes = {(BlackSunShape) shape(h, "black_sunrise"), (BlackSunShape) trial(h, 2)};
        Vec3 middle = prey(h);
        for (BlackSunShape shape : shapes) {
            for (int seed = 0; seed < SEEDS; seed++) {
                Score score = written(h, shape, middle, middle, seed);
                Vec3 pillar = mark(score, BlackSunShape.PILLARS).place();
                int first = shape.timing().delay();
                Vec3 before = null;
                for (int tick = first; tick <= first + shape.lasts(); tick += shape.every()) {
                    Vec3 sun = score.tracks().getFirst().at(tick);
                    Vec3 shade = pillar.add(pillar.subtract(sun).multiply(1, 0, 1).normalize().scale(2));
                    check(h, !strikes(at(score, tick), shade), "the shadow does not protect at " + tick);
                    check(h, strikes(at(score, tick), pillar.add(sun.subtract(pillar).multiply(1, 0, 1).normalize().scale(2))), "the lit side does");
                    check(h, before == null || before.distanceTo(shade) < RUNS * shape.every(), "it turns too fast");
                    before = shade;
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theFiresComeBackThroughThem(GameTestHelper h) {
        ThroneShape shape = (ThroneShape) shape(h, "throne_claims");
        Vec3 prey = prey(h);
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey.subtract(0, 0, INSIDE), prey, seed);
            int claimed = shape.timing().delay() + shape.burns();
            check(h, strikes(at(score, claimed), prey), "one of them is behind whoever does not move");
            check(h, nearest(at(score, claimed), prey) <= RUNS * shape.burns(), "no way out between them");
        }
        h.succeed();
    }

    /** Even if a fire is laid under each of their steps, there is a clean corner. */
    @GameTest(template = "empty")
    public static void aCleanCornerIsLeftInTheLight(GameTestHelper h) {
        LastLightShape shape = (LastLightShape) trial(h, 1);
        Vec3 middle = prey(h);
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, middle, middle.add(2, 0, 1), seed);
            int last = score.beats().stream().mapToInt(Beat::at).max().orElseThrow();
            check(h, nearest(at(score, last), middle) <= shape.to(), "none of the light is clean");
            check(h, strikes(at(score, last), middle.add(shape.to() + 2, 0, 0)), "the dark burns");
        }
        check(h, shape.fires() * shape.radius() * shape.radius() < 0.5 * shape.to() * shape.to(), "the fires fill the light");
        check(h, (shape.from() - shape.to()) / shape.closes() < RUNS / 2, "it closes too fast");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void eachStepIsWiderButOneCanFallBack(GameTestHelper h) {
        DemonStepsShape shape = (DemonStepsShape) shape(h, "demon_steps");
        check(h, shape.wide(0) + 0.3 <= RUNS * shape.timing().warn() + 1, "no time to leave the first one");
        check(h, shape.stride() + shape.wider() <= RUNS * shape.timing().gap(), "one cannot fall back as fast");
        Vec3 prey = prey(h);
        Score score = written(h, shape, prey.subtract(0, 0, 8), prey, 1);
        for (int i = 1; i < shape.steps(); i++) {
            check(h, mark(score, i).size() > mark(score, i - 1).size(), "the step " + i + " is not wider");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theirStepsBurnBehindThem(GameTestHelper h) {
        BlackTrailShape shape = (BlackTrailShape) shape(h, "black_trail");
        Vec3 prey = prey(h);
        Score score = new Score(h.getLevel(), prey.subtract(0, 0, INSIDE), AHEAD, prey, 1);
        shape.write(score);
        // they run to the east from the start
        score.calls().forEach(call -> score.find(call.which(), prey.add(RUNS * call.at(), 0, 0)));
        Score run = score.again(shape);
        for (int i = 0; i < shape.fires(); i++) {
            int lights = shape.timing().delay() + shape.timing().gap() * i;
            check(h, !strikes(at(run, lights), run.ground(prey.add(RUNS * lights, 0, 0))), "whoever runs on is burnt by the fire " + i);
            check(h, strikes(at(run, lights + shape.again()), mark(run, i).place()), "whoever turns back is not, by the fire " + i);
        }
        check(h, strikes(at(written(h, shape, prey, prey, 1), shape.timing().delay()), prey), "whoever stays is burnt");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void oneCanRunFromTheBlackHeart(GameTestHelper h) {
        BlackHeartShape shape = (BlackHeartShape) shape(h, "black_heart");
        Vec3 prey = prey(h);
        Score score = written(h, shape, prey, prey, 1);
        check(h, strikes(at(score, shape.bursts()), prey.add(shape.radius() - 1, 0, 0)) && !strikes(at(score, shape.bursts()), prey.add(shape.radius() + 1, 0, 0)), "it bursts as far as its edge");
        check(h, shape.draw() < RUNS, "nobody gets away");
        check(h, (RUNS - shape.draw()) * shape.lasts() > shape.radius() + 1, "no time to leave it, even from its middle");
        check(h, 1.5 * shape.draw() * shape.lasts() > shape.field() - shape.radius(), "it draws nobody in");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theRingTheyStandInOpens(GameTestHelper h) {
        NineHellsShape shape = (NineHellsShape) shape(h, "nine_hells");
        Vec3 middle = prey(h);
        for (double far : new double[] {0.5, 3, 4.4, 4.6, 7.5, 10.4, 10.6, 16, 25}) {
            Vec3 prey = middle.add(far, 0, 0);
            Score score = written(h, shape, middle, prey, 1);
            int opens = shape.timing().delay();
            check(h, strikes(at(score, opens), prey), "not theirs, at " + far);
            check(h, score.beats().stream().filter(beat -> beat.at() == opens).count() == 1, "one ring at a time");
        }
        check(h, shape.first() + 0.3 <= RUNS * shape.timing().warn(), "no time to leave the middle");
        check(h, shape.wide() / 2 + 0.3 <= RUNS * (shape.timing().gap() - shape.burns()), "no time to come back once it is out");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyTheLastPillarProtects(GameTestHelper h) {
        EclipseShape shape = (EclipseShape) shape(h, "total_eclipse");
        int blazes = shape.timing().delay();
        check(h, 2 * shape.apart() + shape.lee() <= RUNS * (blazes - shape.told()), "too far from the other side");
        Vec3 middle = prey(h);
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, middle, middle, seed);
            int spared = 0;
            for (int i = 0; i < shape.pillars(); i++) {
                Mark pillar = mark(score, EclipseShape.PILLARS + i);
                boolean stands = pillar.until() > blazes;
                check(h, strikes(at(score, blazes), pillar.place().add(pillar.way().scale(2.5))) != stands, "a pillar that " + (stands ? "stands" : "fell"));
                spared += stands ? 1 : 0;
            }
            check(h, spared == 1, spared + " of them stand");
        }
        h.succeed();
    }

    private static ScoreShape trial(GameTestHelper h, int phase) {
        return (ScoreShape) h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SECT).get(ResourceLocation.parse("ctdmod:demon_celeste")).members().get("leader").leader().orElseThrow()
                .phases().get(phase).trial().orElseThrow().waves().getFirst().art().shape();
    }

    /** The court is flat, and closed all around. */
    static void theBlackCourtIsClosed(GameTestHelper h, ServerLevel there, BlockPos middle) {
        check(h, BossWorld.is(there) && there.dimension().location().getPath().equals("black_throne"), "in their own world: " + there.dimension().location());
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
