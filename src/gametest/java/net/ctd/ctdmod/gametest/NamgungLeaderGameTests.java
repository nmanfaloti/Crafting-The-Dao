package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;

import java.util.List;

import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.score.Beat;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.shape.AvenueShape;
import net.ctd.ctdmod.skill.art.shape.EdictShape;
import net.ctd.ctdmod.skill.art.shape.SwordsShape;
import net.ctd.ctdmod.skill.art.shape.WeightShape;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The great swords of the head of the Namgung: see docs/specs/sects-v2.md. Whoever stands still is struck, and there is always a way out near enough. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class NamgungLeaderGameTests {
    /** What a player runs in a tick, in blocks. */
    private static final double RUNS = 0.28;
    private static final int SEEDS = 24;
    private static final Vec3 AHEAD = new Vec3(0, 0, 1);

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

    @GameTest(template = "empty")
    public static void theSwordsToppleTowardsWhomTheyAreFor(GameTestHelper h) {
        SwordsShape shape = (SwordsShape) shape(h, "sky_divided");
        Vec3 prey = prey(h);
        check(h, shape.half() + 0.3 <= RUNS * shape.timing().warn(), "nobody can leave the way of one");
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey.subtract(0, 0, 8), prey, seed);
            int before = -1;
            for (int i = 0; i < shape.count(); i++) {
                Mark falls = mark(score, i), topples = mark(score, SwordsShape.TOPPLES + i);
                check(h, falls.until() == topples.at() && topples.at() > before && topples.at() > mark(score, shape.count() - 1).at(), "one after the other, once all of them stand");
                check(h, topples.place().equals(falls.place()) && strikes(at(score, topples.at()), prey), "on whoever does not move: " + i);
                before = topples.at();
            }
        }
        h.succeed();
    }

    /** They stay planted where they fell, without hurting anyone any more. */
    @GameTest(template = "empty")
    public static void anAzureColumnStaysPlanted(GameTestHelper h) {
        SwordsShape shape = (SwordsShape) shape(h, "azure_columns");
        Vec3 prey = prey(h);
        check(h, shape.radius() + 0.3 <= RUNS * shape.timing().warn(), "nobody can leave their shadow");
        Score score = written(h, shape, prey.subtract(0, 0, 8), prey, 1);
        for (int i = 0; i < shape.count(); i++) {
            Mark falls = mark(score, i);
            check(h, strikes(at(score, falls.at()), prey) && falls.until() >= falls.at() + shape.stays(), "it falls on them, and stays");
        }
        check(h, score.beats().size() == shape.count(), "one blow each");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theSkyHoldsThemDownThenItsSwordFalls(GameTestHelper h) {
        WeightShape shape = (WeightShape) shape(h, "azure_decree");
        Vec3 prey = prey(h);
        check(h, shape.radius() + 0.3 <= RUNS * shape.timing().warn(), "nobody can leave it");
        Score score = written(h, shape, prey.subtract(0, 0, 8), prey, 1);
        int starts = mark(score, 0).at();
        for (int tick = starts; tick < starts + shape.lasts(); tick++) {
            check(h, at(score, tick).stream().anyMatch(beat -> beat.force() != null && beat.force().on(prey).y < 0), "one could jump at " + tick);
        }
        check(h, at(score, starts + shape.lasts()).stream().anyMatch(beat -> beat.share() == shape.burst()), "its sword falls in the end");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void oneIsOnlySparedBehindASword(GameTestHelper h) {
        Vec3 middle = prey(h);
        for (String name : List.of("kneel", "emperors_sky")) {
            EdictShape shape = (EdictShape) shape(h, name);
            for (int seed = 0; seed < SEEDS; seed++) {
                Score score = written(h, shape, middle, middle.add(3, 0, 0), seed);
                for (int wave = 0; wave < shape.waves(); wave++) {
                    Mark blast = mark(score, wave);
                    List<Mark> standing = score.marks().stream().filter(mark -> mark.index() >= EdictShape.SWORDS && mark.until() > blast.at()).toList();
                    check(h, standing.size() == shape.swords() - wave * shape.breaks(), name + ": " + standing.size() + " stand at the wave " + wave);
                    check(h, strikes(at(score, blast.at()), middle), name + " spares the middle");
                    for (Mark sword : standing) {
                        Vec3 away = sword.place().subtract(blast.place()).multiply(1, 0, 1).normalize();
                        check(h, !strikes(at(score, blast.at()), sword.place().add(away.scale(shape.lee() / 2))), name + " reaches behind a sword");
                        check(h, strikes(at(score, blast.at()), sword.place().subtract(away.scale(2))), name + " spares whoever is before one");
                    }
                    // from any sword that stood before this wave, one that still stands is near enough
                    int since = wave == 0 ? blast.at() - blast.from() : blast.at() - mark(score, wave - 1).at();
                    score.marks().stream().filter(mark -> mark.index() >= EdictShape.SWORDS).forEach(from -> check(h,
                            standing.stream().anyMatch(to -> to.place().distanceTo(from.place()) + shape.lee() / 2 <= RUNS * since), name + ": no time to reach the next one"));
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theAvenueIsLeftBetweenTwoSwords(GameTestHelper h) {
        AvenueShape shape = (AvenueShape) shape(h, "imperial_avenue");
        Vec3 prey = prey(h);
        check(h, shape.half() + 0.3 <= RUNS * shape.waits(), "no time to leave it once the last ones stand");
        check(h, shape.step() > 2 * 0.6, "no room between two of them");
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey.subtract(0, 0, 8), prey, seed);
            Mark cut = mark(score, AvenueShape.CUT);
            check(h, score.marks().size() == 2 * shape.pairs() + 1, "two ranks and a cut");
            check(h, strikes(at(score, cut.at()), prey) && !strikes(at(score, cut.at()), prey.add(shape.half() + 0.6, 0, 0)), "it takes whoever stays in it, and nobody else");
            check(h, score.tracks().getFirst().from() < cut.at() && score.tracks().getFirst().until() >= cut.at(), "they go through it as it strikes");
        }
        h.succeed();
    }

    /** The court is flat, and closed all around. */
    static void theCourtIsClosed(GameTestHelper h, ServerLevel there, BlockPos middle) {
        check(h, BossWorld.is(there) && there.dimension().location().getPath().equals("azure_palace"), "in their own world: " + there.dimension().location());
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
