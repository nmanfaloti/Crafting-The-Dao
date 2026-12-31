package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;

import java.util.List;
import java.util.stream.Stream;

import net.ctd.ctdmod.combat.foe.boss.Leadership;
import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.score.Beat;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.shape.BandsShape;
import net.ctd.ctdmod.skill.art.shape.CoilShape;
import net.ctd.ctdmod.skill.art.shape.PalmsShape;
import net.ctd.ctdmod.skill.art.shape.PlantedShape;
import net.ctd.ctdmod.skill.art.shape.RankShape;
import net.ctd.ctdmod.skill.art.shape.StationsShape;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The arts of the Yang and of their general: see docs/specs/sects-v2.md. Whoever stands still is struck, and there is always a way out near enough. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class YangLeaderGameTests {
    /** What a player runs in a tick, in blocks. */
    private static final double RUNS = 0.28;
    private static final int SEEDS = 24;
    private static final double AWAY = 8;
    private static final Vec3 AHEAD = new Vec3(0, 0, 1);
    private static final Vec3 ASIDE = new Vec3(1, 0, 0);

    private static Leadership rules(GameTestHelper h) {
        return h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SECT).get(ResourceLocation.parse("ctdmod:yang")).members().get("leader").leader().orElseThrow();
    }

    private static ScoreShape shape(GameTestHelper h, String name) {
        return (ScoreShape) ((QiArt) Skills.get(h.getLevel().registryAccess(), ResourceLocation.parse("ctdmod:" + name)).orElseThrow().effect()).shape();
    }

    private static Vec3 prey(GameTestHelper h) {
        return h.absoluteVec(new Vec3(4.5, 2, 4.5));
    }

    /** From a place eight blocks before them. */
    private static Score written(GameTestHelper h, ScoreShape shape) {
        Vec3 prey = prey(h);
        Score score = new Score(h.getLevel(), prey.subtract(0, 0, AWAY), AHEAD, prey, 1);
        shape.write(score);
        return score;
    }

    private static boolean strikes(Beat beat, Vec3 feet) {
        return beat.share() > 0 && beat.zone().touches(AABB.ofSize(feet.add(0, 0.9, 0), 0.6, 1.8, 0.6));
    }

    private static boolean strikes(Stream<Beat> beats, Vec3 feet) {
        return beats.anyMatch(beat -> strikes(beat, feet));
    }

    private static List<Beat> ofGroup(Score score, int group) {
        return score.beats().stream().filter(beat -> beat.group() == group).toList();
    }

    @GameTest(template = "empty")
    public static void oneLeavesTheSpearThatIsPlanted(GameTestHelper h) {
        PlantedShape shape = (PlantedShape) shape(h, "pear_blossoms");
        Score score = written(h, shape);
        Vec3 prey = prey(h);
        check(h, strikes(ofGroup(score, 0).stream(), prey) && strikes(ofGroup(score, 1).stream(), prey), "the spear, then the one who joins it");
        check(h, shape.radius() + 0.3 < RUNS * shape.bursts(), "nobody can leave it");
        check(h, !strikes(score.beats().stream(), prey.add(shape.radius() + 0.4, 0, 0)), "nothing happens farther");
        h.succeed();
    }

    /** One stroke that goes to the seven of them, and always leaves somewhere to stand. */
    @GameTest(template = "empty")
    public static void sevenWaysJoinTheSevenBanners(GameTestHelper h) {
        StationsShape shape = (StationsShape) shape(h, "seven_banners");
        Score score = written(h, shape);
        Vec3 prey = prey(h);
        check(h, strikes(score.beats().stream(), prey), "whoever stays in the middle is struck");
        List<Mark> ways = score.marks().subList(0, shape.count());
        check(h, ways.stream().map(way -> way.place().add(way.way().scale(way.length()))).filter(end -> ways.stream().filter(other -> flat(other.place(), end) < 0.1).count() <= 1).count() == shape.count(), "each banner once");
        for (int i = 0; i < shape.count(); i++) {
            check(h, flat(ways.get(i).place().add(ways.get(i).way().scale(ways.get(i).length())), prey) - shape.radius() < 0.1, "around them");
            check(h, i == 0 || flat(ways.get(i).place(), ways.get(i - 1).place().add(ways.get(i - 1).way().scale(ways.get(i - 1).length()))) < 0.1, "from where he was");
        }
        check(h, shape.width() / 2 + 0.3 < RUNS * shape.timing().warn(), "no time to leave a way");
        check(h, shape.takes() < shape.timing().gap(), "he is there before he leaves again");
        h.succeed();
    }

    private static double flat(Vec3 a, Vec3 b) {
        return a.subtract(b).horizontalDistance();
    }

    @GameTest(template = "empty")
    public static void theIronRankComesBack(GameTestHelper h) {
        RankShape shape = (RankShape) shape(h, "iron_rank");
        Score score = written(h, shape);
        Vec3 prey = prey(h), aside = prey.add(ASIDE.scale(shape.width() / 2 + 0.4));
        check(h, score.beats().size() == 2 * shape.count(), "twelve, twice");
        List<Beat> out = ofGroup(score, 0), back = ofGroup(score, 1);
        check(h, strikes(out.stream(), prey) && strikes(back.stream(), prey), "both strike whoever stays");
        check(h, out.getFirst().at() < out.getLast().at() && back.getFirst().at() > back.getLast().at(), "and the second goes the other way");
        check(h, !strikes(score.beats().stream(), aside), "one step aside is enough");
        check(h, shape.width() / 2 + 0.3 < RUNS * shape.timing().warn(), "and there is time for it");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theDragonSparesWhoIsAgainstHim(GameTestHelper h) {
        CoilShape shape = (CoilShape) shape(h, "dragon_spear");
        Score score = written(h, shape);
        Vec3 prey = prey(h), him = prey.subtract(0, 0, AWAY);
        List<Beat> ahead = ofGroup(score, 0), around = ofGroup(score, 1);
        check(h, strikes(around.stream(), prey) && strikes(ahead.stream(), prey), "whoever stays is struck by both");
        check(h, !strikes(around.stream(), him.add(0, 0, shape.inner() - 0.6)), "nothing right against him");
        check(h, AWAY - shape.inner() + 0.6 < RUNS * shape.coils(), "one has the time to come to him");
        check(h, !strikes(ahead.stream(), him.add(shape.width() / 2 + 0.4, 0, 1.5)), "then beside him");
        check(h, shape.width() / 2 + 0.3 < RUNS * shape.warn() && shape.after() >= shape.warn(), "and to go there once the first blow is over");
        check(h, strikes(ahead.stream(), him.add(0, 0, shape.length() - 1)), "it goes very far");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void oneLivesBetweenTheBandsOfTheSky(GameTestHelper h) {
        BandsShape shape = (BandsShape) shape(h, "thousand_spears");
        Score score = written(h, shape);
        Vec3 prey = prey(h);
        check(h, shape.timing().delay() >= 60, "told three seconds before");
        check(h, shape.width() / 2 + 0.3 < RUNS * shape.timing().warn() && shape.timing().gap() >= shape.timing().warn(), "time to reach the shade each time");
        for (int salvo = 0; salvo < shape.salvos(); salvo++) {
            List<Beat> beats = ofGroup(score, salvo);
            Vec3 aside = score.heading(shape.turn() * salvo + 90);
            check(h, beats.size() == shape.bands() && strikes(beats.stream(), prey), "a band is always on them");
            check(h, !strikes(beats.stream(), prey.add(aside.scale(shape.width()))) && !strikes(beats.stream(), prey.subtract(aside.scale(shape.width()))), "and shade on both sides");
        }
        h.succeed();
    }

    /** A place is always missing in the ranks that cross the field. */
    @GameTest(template = "empty")
    public static void thereIsAHoleInEachRankOfTheCharge(GameTestHelper h) {
        Vec3 prey = prey(h);
        int[] charges = {0};
        rules(h).phases().forEach(phase -> phase.trial().ifPresent(trial -> trial.waves().forEach(wave -> {
            PalmsShape charge = (PalmsShape) wave.art().shape();
            charges[0]++;
            for (int seed = 0; seed < SEEDS; seed++) {
                Score score = new Score(h.getLevel(), prey.subtract(0, 0, AWAY), AHEAD, prey, seed);
                charge.write(score);
                for (int row = 0; row < charge.rows(); row++) {
                    List<Beat> beats = ofGroup(score, row);
                    Vec3 aside = score.heading(charge.turn() * row + 90);
                    check(h, strikes(beats.stream(), prey), "whoever does not move is struck");
                    long ways = Stream.of(-2, -1, 1, 2).filter(slot -> !strikes(beats.stream(), prey.add(aside.scale(slot * charge.width())))).count();
                    check(h, ways == 1, "one way out, not " + ways);
                }
            }
        })));
        check(h, charges[0] == 4, "two in each trial: " + charges[0]);
        h.succeed();
    }

    /** The field is flat, and closed all around. */
    static void theFieldIsClosed(GameTestHelper h, ServerLevel there, BlockPos middle) {
        check(h, BossWorld.is(there) && there.dimension().location().getPath().equals("sunset_field"), "in his own world: " + there.dimension().location());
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
