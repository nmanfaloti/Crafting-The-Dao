package net.ctd.ctdmod.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import net.ctd.ctdmod.combat.foe.boss.Leadership;
import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.score.Beat;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.shape.PalmsShape;
import net.ctd.ctdmod.skill.art.shape.PrintShape;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;

/** The hands of the head of Shaolin: see docs/specs/sects-v2.md. Whoever stands still is struck, and there is always a way out near enough. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class ShaolinLeaderGameTests {
    /** What a player runs in a tick, in blocks. */
    private static final double RUNS = 0.28;
    private static final int SEEDS = 24;
    private static final Vec3 AHEAD = new Vec3(0, 0, 1);

    private static Leadership rules(GameTestHelper h) {
        return h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SECT).get(ResourceLocation.parse("ctdmod:shaolin")).members().get("leader").leader().orElseThrow();
    }

    private static AABB body(Vec3 feet) {
        return AABB.ofSize(feet.add(0, 0.9, 0), 0.6, 1.8, 0.6);
    }

    private static boolean strikes(List<Beat> beats, Vec3 feet) {
        return beats.stream().anyMatch(beat -> beat.share() > 0 && beat.zone().touches(body(feet)));
    }

    private static List<Beat> ofGroup(Score score, int group) {
        return score.beats().stream().filter(beat -> beat.group() == group).toList();
    }

    @GameTest(template = "empty")
    public static void aHandIsAlwaysMissingNearEnough(GameTestHelper h) {
        Vec3 prey = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        List<PalmsShape> walls = new ArrayList<>();
        rules(h).phases().forEach(phase -> phase.trial().ifPresent(trial -> trial.waves().forEach(wave -> {
            check(h, wave.art().shape() instanceof PalmsShape, "hands");
            walls.add((PalmsShape) wave.art().shape());
        })));
        check(h, walls.size() == 4, "two in each trial: " + walls.size());
        for (PalmsShape wall : walls) {
            check(h, 1.5 * wall.width() + 0.3 < RUNS * (wall.timing().warn() + wall.from() / wall.speed()), "too far to run: " + wall);
            for (int seed = 0; seed < SEEDS; seed++) {
                Score score = new Score(h.getLevel(), prey.subtract(0, 0, 8), AHEAD, prey, seed);
                wall.write(score);
                for (int row = 0; row < wall.rows(); row++) {
                    List<Beat> beats = ofGroup(score, row);
                    Vec3 aside = score.heading(wall.turn() * row + 90);
                    check(h, strikes(beats, prey), "whoever does not move is struck");
                    long ways = Stream.of(-2, -1, 1, 2).filter(slot -> !strikes(beats, prey.add(aside.scale(slot * wall.width())))).count();
                    check(h, ways == 1, "one way out, not " + ways);
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void twoHandsMeetOnWhoeverStays(GameTestHelper h) {
        Vec3 prey = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        PalmsShape shape = (PalmsShape) art(h, "joining_hands").shape();
        Score score = new Score(h.getLevel(), prey.subtract(0, 0, 8), AHEAD, prey, 1);
        shape.write(score);
        List<Beat> first = ofGroup(score, 0);
        check(h, strikes(first, prey), "they meet on them");
        check(h, !strikes(first, prey.add(shape.width() / 2 + 0.8, 0, 0)) && !strikes(first, prey.subtract(shape.width() / 2 + 0.8, 0, 0)), "nobody is touched beside them");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void oneStandsBetweenTheFingersOfTheSky(GameTestHelper h) {
        Vec3 palm = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        PrintShape shape = (PrintShape) art(h, "sky_covering_hand").shape();
        check(h, PrintShape.PALM * shape.size() + 0.3 < RUNS * shape.timing().warn(), "its palm is too wide to run from");
        Score score = new Score(h.getLevel(), palm.subtract(0, 0, 8), AHEAD, palm, 1);
        shape.write(score);
        for (int i = 0; i < shape.count(); i++) {
            List<Beat> beats = ofGroup(score, i);
            Vec3 way = score.marks().get(i).way();
            check(h, strikes(beats, palm), "the palm strikes");
            Vec3 before = null;
            for (PrintShape.Finger finger : PrintShape.FINGERS) {
                Vec3 on = finger.from(palm, way, shape.size()).add(Score.turned(way, finger.degrees()).scale(0.85 * finger.length() * shape.size()));
                check(h, strikes(beats, on), "each finger strikes");
                check(h, before == null || !strikes(beats, before.lerp(on, 0.5)), "and nothing between them");
                before = on;
            }
        }
        h.succeed();
    }

    private static QiArt art(GameTestHelper h, String name) {
        return (QiArt) Skills.get(h.getLevel().registryAccess(), ResourceLocation.parse("ctdmod:" + name)).orElseThrow().effect();
    }

    /** The court is flat, and closed all around. */
    static void theCourtIsClosed(GameTestHelper h, ServerLevel there, BlockPos middle) {
        check(h, BossWorld.is(there) && there.dimension().location().getPath().equals("golden_temple"), "in his own world: " + there.dimension().location());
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
