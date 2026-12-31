package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.combat.foe.boss.Leadership;
import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.score.Beat;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.shape.BoardShape;
import net.ctd.ctdmod.skill.art.shape.ChainShape;
import net.ctd.ctdmod.skill.art.shape.EddyShape;
import net.ctd.ctdmod.skill.art.shape.SparedShape;
import net.ctd.ctdmod.skill.art.shape.WheelShape;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;

/** The two inks of the head of Wudang: see docs/specs/sects-v2.md. Whoever stands still is struck, and there is always a way out near enough. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class WudangLeaderGameTests {
    /** What a player runs in a tick, in blocks. */
    private static final double RUNS = 0.28;
    private static final Vec3 AHEAD = new Vec3(0, 0, 1);

    private static Leadership rules(GameTestHelper h) {
        return h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SECT).get(ResourceLocation.parse("ctdmod:wudang")).members().get("leader").leader().orElseThrow();
    }

    private static QiArt art(GameTestHelper h, String name) {
        return (QiArt) Skills.get(h.getLevel().registryAccess(), ResourceLocation.parse("ctdmod:" + name)).orElseThrow().effect();
    }

    private static AABB body(Vec3 feet) {
        return AABB.ofSize(feet.add(0, 0.9, 0), 0.6, 1.8, 0.6);
    }

    /** All that it does to someone who stands ahead of its author. */
    private static Score written(GameTestHelper h, ScoreShape shape, Vec3 from, Vec3 prey) {
        Score score = new Score(h.getLevel(), from, AHEAD, prey, 1);
        shape.write(score);
        score.calls().forEach(call -> score.find(call.which(), prey));
        return score.again(shape);
    }

    /** At any place, one time out of two, and the first time where whom it is for stands. */
    static void takesTurns(GameTestHelper h, ScoreShape shape, int turns, float radius) {
        Vec3 from = h.absoluteVec(new Vec3(4.5, 0, 4.5));
        Vec3 prey = from.add(1.3, 0, 3.1);
        List<Beat> beats = written(h, shape, from, prey).beats().stream().filter(beat -> beat.share() > 0).toList();
        check(h, beats.size() == turns, "as many times as it says: " + beats.size());
        check(h, beats.getFirst().zone().touches(body(prey)), "the first one is where they stand");
        for (double x = -radius; x <= radius; x += 0.7) {
            for (double z = -radius; z <= radius; z += 0.7) {
                Vec3 at = from.add(x, 0, z);
                double far = Math.hypot(x, z);
                if (Math.abs(far - radius) < 0.1) {                      // right on the edge: either is fair
                    continue;
                }
                boolean inside = far < radius;
                for (int i = 0; i < turns; i++) {
                    boolean struck = beats.get(i).zone().touches(body(at));
                    check(h, inside || !struck, "it goes over its edge");
                    check(h, !inside || struck != beats.get((i + 1) % 2).zone().touches(body(at)), "both or none at " + x + " " + z);
                }
            }
        }
    }

    @GameTest(template = "empty")
    public static void theLakeTurnsOverSoonerAndSooner(GameTestHelper h) {
        int[] trials = {0};
        rules(h).phases().forEach(phase -> phase.trial().ifPresent(trial -> trial.waves().forEach(wave -> {
            trials[0]++;
            BoardShape board = (BoardShape) wave.art().shape();
            check(h, wave.at() + written(h, board, h.absoluteVec(new Vec3(4.5, 0, 4.5)), h.absoluteVec(new Vec3(4.5, 0, 6.5))).beats().getLast().at() < trial.lasts(), "it ends with the trial");
            check(h, board.last() < board.gap(), "sooner and sooner");
            // from the middle of a square to the next one of the other ink
            check(h, board.radius() / board.many() / 2 < RUNS * board.last(), "nobody could go from one square to the next: " + board);
            takesTurns(h, board, board.turns(), board.radius());
        })));
        check(h, trials[0] == 2, "one in each of the last two phases: " + trials[0]);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyTheWhiteRoundIsSpared(GameTestHelper h) {
        SparedShape shape = (SparedShape) art(h, "return_to_summit").shape();
        check(h, shape.speed() < RUNS && shape.timing().warn() == 60, "slower than who runs, told three seconds before");
        Vec3 from = h.absoluteVec(new Vec3(4.5, 0, 4.5));
        Vec3 prey = from.add(0, 0, 3);
        Score score = written(h, shape, from, prey);
        List<Vec3> path = score.tracks().getFirst().points();
        check(h, path.getFirst().distanceTo(prey) < 1.5, "it opens where they are: " + path.getFirst().subtract(prey));
        List<Beat> beats = score.beats();
        for (int i = 0; i < beats.size(); i++) {
            Vec3 round = path.get(i);
            check(h, !beats.get(i).zone().touches(body(round)), "nothing in the round");
            check(h, beats.get(i).zone().touches(body(round.add(shape.hole() + 0.5, 0, 0))), "everything out of it");
            check(h, i == 0 || round.distanceTo(path.get(i - 1)) <= shape.speed() + 1e-3, "it does not jump");
        }
        check(h, beats.stream().anyMatch(beat -> beat.zone().touches(body(prey))), "whoever does not follow it is struck");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theRollsOfTheWhirlpoolCanBeJumped(GameTestHelper h) {
        ChainShape whirlpool = (ChainShape) art(h, "whirlpool").shape();
        EddyShape eddy = (EddyShape) whirlpool.steps().get(0).shape();
        WheelShape rolls = (WheelShape) whirlpool.steps().get(1).shape();
        // what is added at each tick, over what the ground takes back
        double pulls = Math.hypot(eddy.draw(), eddy.turn()) / (1 - 0.546);
        check(h, pulls > 0.1 && pulls < RUNS, "one can still walk against it: " + pulls);
        check(h, rolls.high() < 1 && rolls.speed() < 0, "low, and they go with the water");
        Vec3 from = h.absoluteVec(new Vec3(4.5, 0, 4.5));
        Vec3 there = from.add(3, 0, 3);
        List<Beat> beats = written(h, rolls, from, there).beats();
        check(h, beats.stream().anyMatch(beat -> beat.zone().touches(body(there))), "whoever stays is struck");
        check(h, beats.stream().noneMatch(beat -> beat.zone().touches(body(there.add(0, 1.1, 0)))), "and not who jumps");
        h.succeed();
    }

    /** The lake is flat, and closed all around. */
    static void theLakeIsClosed(GameTestHelper h, ServerLevel there, BlockPos middle) {
        check(h, BossWorld.is(there) && there.dimension().location().getPath().equals("ink_lake"), "in his own world: " + there.dimension().location());
        for (int degrees = 0; degrees < 360; degrees++) {
            double x = Math.cos(Math.toRadians(degrees)), z = Math.sin(Math.toRadians(degrees));
            boolean closed = false;
            for (double far = 24; far < 29 && !closed; far += 0.25) {
                BlockPos at = middle.offset((int) Math.floor(x * far), 1, (int) Math.floor(z * far));
                closed = !there.getBlockState(at).getCollisionShape(there, at).isEmpty();
            }
            check(h, closed, "open at " + degrees + " degrees");
            for (int far = 0; far < 24; far++) {
                BlockPos at = middle.offset((int) (x * far), 0, (int) (z * far));
                check(h, there.getBlockState(at).isAir() && there.getBlockState(at.below()).isCollisionShapeFullBlock(there, at.below()), "not flat at " + at.subtract(middle));
            }
        }
    }
}
