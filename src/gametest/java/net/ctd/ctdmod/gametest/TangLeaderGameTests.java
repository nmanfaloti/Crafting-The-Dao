package net.ctd.ctdmod.gametest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.combat.foe.boss.Leadership;
import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.Ward;
import net.ctd.ctdmod.skill.art.score.Beat;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.shape.HailShape;
import net.ctd.ctdmod.skill.art.shape.LanternsShape;
import net.ctd.ctdmod.skill.art.shape.NeedleRingShape;
import net.ctd.ctdmod.skill.art.shape.NestShape;
import net.ctd.ctdmod.skill.art.shape.Timing;
import net.ctd.ctdmod.skill.art.shape.WebShape;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;

/** Threads, needles and lanterns of the head of the Tang: see docs/specs/sects-v2.md. Whoever stands still is struck, and there is always a way out near enough. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class TangLeaderGameTests {
    /** What a player runs in a tick, in blocks. */
    private static final double RUNS = 0.28;
    private static final int SEEDS = 24;
    private static final Vec3 AHEAD = new Vec3(0, 0, 1);
    private static final float DAMAGE = 2;

    private static QiArt art(GameTestHelper h, String name) {
        return (QiArt) Skills.get(h.getLevel().registryAccess(), ResourceLocation.parse("ctdmod:" + name)).orElseThrow().effect();
    }

    private static Leadership rules(GameTestHelper h) {
        return h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SECT).get(ResourceLocation.parse("ctdmod:tang")).members().get("leader").leader().orElseThrow();
    }

    private static AABB body(Vec3 feet) {
        return AABB.ofSize(feet.add(0, 0.9, 0), 0.6, 1.8, 0.6);
    }

    private static boolean strikes(List<Beat> beats, Vec3 feet) {
        return beats.stream().anyMatch(beat -> beat.share() > 0 && beat.zone().touches(body(feet)));
    }

    private static List<Beat> from(Score score, int at) {
        return score.beats().stream().filter(beat -> beat.at() >= at).toList();
    }

    private static Score written(GameTestHelper h, ScoreShape shape, Vec3 prey, long seed) {
        Score score = new Score(h.getLevel(), prey.subtract(0, 0, 8), AHEAD, prey, seed);
        shape.write(score);
        score.calls().forEach(call -> score.find(call.which(), prey));
        return score.again(shape);
    }

    private static Vec3 prey(GameTestHelper h) {
        Vec3 at = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        return new Score(h.getLevel(), at, AHEAD, at, 0).ground(at);
    }

    @GameTest(template = "empty")
    public static void theRingLeavesOneWayOut(GameTestHelper h) {
        NeedleRingShape shape = (NeedleRingShape) art(h, "flower_rain").shape();
        Vec3 prey = prey(h);
        double out = shape.heart() + 1;
        check(h, out <= RUNS * shape.timing().warn(), "too far to run");
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey, seed);
            check(h, strikes(score.beats(), prey), "whoever does not move is struck");
            Vec3 way = score.marks().getFirst().way();
            check(h, !strikes(score.beats(), prey.add(way.scale(out))), "one is spared in the way out");
            for (int turn = 60; turn <= 300; turn += 30) {
                check(h, strikes(score.beats(), prey.add(Score.turned(way, turn).scale(out))), "but nowhere else: " + turn);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aThreadThatIsCutTouchesNobody(GameTestHelper h) {
        NestShape shape = (NestShape) art(h, "nest_wakes").shape();
        Vec3 prey = prey(h);
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey, seed);
            int tense = shape.timing().delay();
            check(h, strikes(from(score, tense + 1), prey), "the first thread is through them");
            check(h, !strikes(score.beats(), prey.add(0, shape.high() + 0.1, 0)), "one jumps over it");
            score.lose(0, tense + 1);
            Score cut = score.again(shape);
            check(h, !strikes(from(cut, tense + 1), prey), "it is cut");
            check(h, cut.calls().equals(score.calls()) && cut.marks().size() == score.marks().size(), "and nothing else changes");
            check(h, cut.beats().stream().anyMatch(beat -> beat.at() > tense + 1), "the others are still tense");
        }
        h.succeed();
    }

    private static Husk caught(GameTestHelper h) {
        ServerPlayer author = SectArtScoreGameTests.author(h, 1.5);
        Husk husk = h.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 5));
        NestShape nest = new NestShape(12, 3, 0.15f, 0.9f, 60, 12, 0, new Timing(4, 2, 4));
        new QiArt(Ward.GUARD, DAMAGE, 0, 0, 1, new ArtColor(0, 0), "", Optional.empty(), nest).unleash(author, 1, () -> { });
        return husk;
    }

    private static float lost(Husk husk) {
        return husk.getMaxHealth() - husk.getHealth();
    }

    @GameTest(template = "empty")
    public static void whoeverStaysOnAThreadIsHurtAgain(GameTestHelper h) {
        Husk husk = caught(h);
        h.runAfterDelay(60, () -> {
            check(h, lost(husk) > 1.5 * DAMAGE, "several times: " + lost(husk));
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aBlowCutsTheThread(GameTestHelper h) {
        Husk husk = caught(h);
        h.onEachTick(() -> husk.swing(InteractionHand.MAIN_HAND));
        h.runAfterDelay(60, () -> {
            check(h, lost(husk) <= DAMAGE + 0.01, "once at most: " + lost(husk));
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void oneStandsInTheMeshesOfTheWeb(GameTestHelper h) {
        WebShape shape = (WebShape) art(h, "great_web").shape();
        Vec3 prey = prey(h);
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey, seed);
            check(h, strikes(score.beats(), prey), "its middle strikes");
            Vec3 ray = score.marks().stream().filter(mark -> mark.index() == 0).findFirst().orElseThrow().way();
            double mesh = shape.radius() * (shape.rings() - 0.5) / shape.rings();
            for (int i = 0; i < shape.rays(); i++) {
                double turn = 360.0 * i / shape.rays();
                Vec3 on = prey.add(Score.turned(ray, turn).scale(mesh));
                check(h, strikes(score.beats(), on), "each ray strikes");
                check(h, score.beats().stream().filter(beat -> beat.zone().touches(body(on))).allMatch(beat -> beat.force() != null), "and draws them");
                check(h, !strikes(score.beats(), prey.add(Score.turned(ray, turn + 180.0 / shape.rays()).scale(mesh * 0.96))), "nobody is touched in a mesh");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theStakesStopTheNeedles(GameTestHelper h) {
        HailShape shape = (HailShape) art(h, "thousand_hidden_hands").shape();
        Vec3 prey = prey(h);
        double time = shape.timing().gap() - shape.passes();
        check(h, shape.waves() == 3 && shape.timing().delay() >= 60, "three waves, told three seconds before");
        check(h, shape.apart() * 1.1 <= RUNS * shape.timing().delay(), "too far to run");
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey, seed);
            List<Mark> stakes = score.marks().stream().filter(mark -> mark.index() >= HailShape.STAKES).toList();
            for (Mark wave : score.marks().stream().filter(mark -> mark.index() < HailShape.STAKES).toList()) {
                List<Beat> beats = score.beats().stream().filter(beat -> beat.at() >= wave.at() && beat.at() < wave.until()).toList();
                check(h, strikes(beats, prey), "whoever does not move is struck");
                for (Mark stake : stakes) {
                    check(h, !strikes(beats, stake.place().add(wave.way().scale(1.6))), "one is spared behind each stake");
                }
            }
            check(h, 2 * 1.6 * Math.PI / 2 <= RUNS * time, "no time to go around a stake");
        }
        h.succeed();
    }

    private static List<LanternsShape> trials(GameTestHelper h) {
        List<LanternsShape> trials = new ArrayList<>();
        rules(h).phases().forEach(phase -> phase.trial().ifPresent(trial -> trial.waves().forEach(wave -> trials.add((LanternsShape) wave.art().shape()))));
        check(h, trials.size() == 2, "one in each of the last two phases: " + trials.size());
        return trials;
    }

    /** Someone who goes, at each moment, to the nearest lantern that does not flicker. */
    @GameTest(template = "empty")
    public static void whoeverRunsFromLanternToLanternIsSpared(GameTestHelper h) {
        Vec3 middle = prey(h);
        for (LanternsShape shape : trials(h)) {
            for (int start = 0; start < 360; start += 15) {
                Vec3 at = middle.add(Score.turned(AHEAD, start).scale(start % 2 == 0 ? 3 : 14));
                Score score = new Score(h.getLevel(), middle, AHEAD, at, start);
                shape.write(score);
                int touched = 0;
                for (int tick = 0; tick < score.length(); tick++) {
                    for (Score.Call call : score.calls()) {
                        if (call.at() == tick) {
                            score.find(call.which(), at);
                        }
                    }
                    score = score.again(shape);
                    int now = tick;
                    Vec3 here = at;
                    if (score.beats().stream().anyMatch(beat -> beat.at() == now && beat.zone().touches(body(here)))) {
                        touched++;
                    }
                    Vec3 lit = score.marks().stream().filter(mark -> mark.index() != LanternsShape.DARK && (mark.length() == 0 || now < mark.from())).map(Mark::place)
                            .min(Comparator.comparingDouble(here::distanceToSqr)).orElseThrow();
                    Vec3 way = lit.subtract(here).multiply(1, 0, 1);
                    at = here.add(way.length() <= 1 ? Vec3.ZERO : way.normalize().scale(RUNS));
                }
                check(h, touched == 0, shape + " from " + start + ": " + touched);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theDarkHurtsWhoeverStaysUnderALanternThatGoesOut(GameTestHelper h) {
        Vec3 middle = prey(h);
        for (LanternsShape shape : trials(h)) {
            Vec3 under = middle.add(0, 0, shape.radius());
            Score score = new Score(h.getLevel(), middle, AHEAD, under, 1);
            shape.write(score);
            score.calls().forEach(call -> score.find(call.which(), under));
            Score known = score.again(shape);
            check(h, strikes(known.beats(), under), "it goes out over them");
            check(h, strikes(known.beats(), middle), "the middle is dark");
            check(h, known.marks().stream().filter(mark -> mark.length() > 0).count() == shape.out(), "as many go out as told");
        }
        h.succeed();
    }

    /** The garden is flat, and closed all around. */
    static void theGardenIsClosed(GameTestHelper h, ServerLevel there, BlockPos middle) {
        check(h, BossWorld.is(there) && there.dimension().location().getPath().equals("poison_garden"), "in her own world: " + there.dimension().location());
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
