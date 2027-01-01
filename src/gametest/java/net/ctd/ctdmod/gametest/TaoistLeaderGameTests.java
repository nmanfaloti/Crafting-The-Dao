package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.Ward;
import net.ctd.ctdmod.skill.art.score.Beat;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.shape.Blow;
import net.ctd.ctdmod.skill.art.shape.ConstellationShape;
import net.ctd.ctdmod.skill.art.shape.FivePhasesShape;
import net.ctd.ctdmod.skill.art.shape.HuntingThunderShape;
import net.ctd.ctdmod.skill.art.shape.NorthStarShape;
import net.ctd.ctdmod.skill.art.shape.RelayShape;
import net.ctd.ctdmod.skill.art.shape.SealShape;
import net.ctd.ctdmod.skill.art.shape.Talismans;
import net.ctd.ctdmod.skill.art.shape.Timing;
import net.ctd.ctdmod.skill.art.shape.YuStepsShape;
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

/** Talismans, constellations and the North Star of the head of the Taoists: see docs/specs/sects-v2.md. Whoever stands still is struck, and there is always a way out near enough. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class TaoistLeaderGameTests {
    /** What a player runs in a tick, in blocks. */
    private static final double RUNS = 0.28;
    private static final int SEEDS = 24;
    private static final Vec3 AHEAD = new Vec3(0, 0, 1);
    private static final float DAMAGE = 2;
    private static final Blow NONE = new Blow(0, 0, 0);

    private static ScoreShape shape(GameTestHelper h, String name) {
        return (ScoreShape) ((QiArt) Skills.get(h.getLevel().registryAccess(), ResourceLocation.parse("ctdmod:" + name)).orElseThrow().effect()).shape();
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

    private static Mark mark(Score score, int index) {
        return score.marks().stream().filter(mark -> mark.index() == index).findFirst().orElseThrow();
    }

    private static boolean has(Score score, int index) {
        return score.marks().stream().anyMatch(mark -> mark.index() == index);
    }

    // ------------------------------------------------------------------ the five thunders

    @GameTest(template = "empty")
    public static void lightningGoesFromOneTalismanToAnother(GameTestHelper h) {
        RelayShape shape = (RelayShape) shape(h, "five_thunders");
        Vec3 prey = prey(h);
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey, seed);
            for (int i = 0; i < shape.count(); i++) {
                Mark way = mark(score, i);
                Vec3 on = way.place().add(way.way().scale(way.length() / 2));
                check(h, score.beats().stream().anyMatch(beat -> beat.at() == way.at() && beat.zone().touches(body(on))), "nothing on the way " + i);
                if (i > 0) {
                    Mark before = mark(score, i - 1);
                    check(h, before.place().add(before.way().scale(before.length())).subtract(way.place()).horizontalDistance() < 0.1, "it goes on from where it was");
                }
            }
            check(h, strikes(from(score, mark(score, RelayShape.MIDDLE).at()), prey), "the middle is struck in the end");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aTornTalismanBreaksTheRelay(GameTestHelper h) {
        RelayShape shape = (RelayShape) shape(h, "five_thunders");
        Score score = written(h, shape, prey(h), 1);
        score.lose(0, 1);
        Score torn = score.again(shape);
        check(h, torn.calls().equals(score.calls()), "nobody is aimed at another time");
        check(h, java.util.stream.IntStream.range(0, shape.count()).filter(i -> has(torn, i)).count() == shape.count() - 2, "neither what came to it nor what left it");
        check(h, has(torn, RelayShape.MIDDLE), "four of them still strike the middle");
        torn.lose(1, 2);
        torn.lose(2, 2);
        check(h, !has(torn.again(shape), RelayShape.MIDDLE), "two do not");
        h.succeed();
    }

    /** The blow of someone who stands by it is enough. */
    @GameTest(template = "empty")
    public static void aBlowTearsATalisman(GameTestHelper h) {
        ServerPlayer author = SectArtScoreGameTests.author(h, 1.5);
        Husk husk = h.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 5));
        RelayShape relay = new RelayShape(12, 3, 1.2f, 0.2f, 3, 2, 12, new Timing(20, 2, 4), NONE);
        new QiArt(Ward.GUARD, DAMAGE, 0, 0, 1, new ArtColor(0, 0), "", Optional.empty(), relay).unleash(author, 1, () -> { });
        int[] turned = {0};
        h.onEachTick(() -> {
            husk.setYRot(turned[0]++ * 40 % 360);
            husk.swing(InteractionHand.MAIN_HAND);
        });
        h.runAfterDelay(50, () -> {
            check(h, husk.getHealth() == husk.getMaxHealth(), "nothing is left to strike them: " + husk.getHealth());
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ the constellations

    @GameTest(template = "empty")
    public static void theWallsOfTheDipperLeaveRoomBetweenThem(GameTestHelper h) {
        ConstellationShape shape = (ConstellationShape) shape(h, "dipper_altar");
        Vec3 prey = prey(h);
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey, seed);
            check(h, strikes(score.beats(), prey), "one of its lines is under whoever does not move");
            check(h, nearest(score.beats(), prey) <= RUNS * shape.timing().warn(), "too far to run");
            check(h, strikes(score.beats(), prey.add(0, 1.2, 0)), "nobody jumps over a wall");
        }
        h.succeed();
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

    // ------------------------------------------------------------------ the seal

    @GameTest(template = "empty")
    public static void theSealFollowsThenStays(GameTestHelper h) {
        SealShape shape = (SealShape) shape(h, "heaven_seal");
        check(h, shape.timing().delay() >= 60, "three seconds to think");
        check(h, shape.radius() + 0.3 <= RUNS * shape.timing().warn(), "nobody can leave it");
        check(h, strikes(written(h, shape, prey(h), 1).beats(), prey(h)), "whoever stays is struck");
        h.succeed();
    }

    /** Its author is not hurt by it, but loses their stance. */
    @GameTest(template = "empty")
    public static void theSealTurnsAgainstItsAuthor(GameTestHelper h) {
        ServerPlayer author = SectArtScoreGameTests.author(h, 4);
        Fighter fighter = Fighter.of(author);
        author.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
        h.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 5.5));
        float before = fighter.posture().value();
        new QiArt(Ward.GUARD, DAMAGE, 0, 0, 1, new ArtColor(0, 0), "", Optional.empty(), new SealShape(12, 3, 3, 30, new Timing(6, 0, 4), NONE)).unleash(author, 1, () -> { });
        h.runAfterDelay(8, () -> {
            check(h, fighter.posture().value() != before, "their posture suffers: " + before + " then " + fighter.posture().value());
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ the steps of Yu

    @GameTest(template = "empty")
    public static void theLastStepIsOnWhomTheyAreAfter(GameTestHelper h) {
        YuStepsShape shape = (YuStepsShape) shape(h, "yu_steps");
        Vec3 prey = prey(h);
        check(h, shape.steps() == 7 && shape.takes() < shape.timing().gap(), "seven steps, one after the other");
        check(h, shape.finale() + 0.3 <= RUNS * shape.timing().warn(), "nobody can leave the last one");
        check(h, shape.half() + 0.3 <= RUNS * shape.lights(), "nor the walk");
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey, seed);
            check(h, mark(score, shape.steps() - 1).place().distanceTo(prey) < 0.1, "it is right on them");
            check(h, strikes(score.beats(), prey), "whoever does not move is struck");
            for (int i = 0; i < shape.steps(); i++) {
                int walk = YuStepsShape.WALK + i;
                check(h, score.tracks().get(i).until() == mark(score, i).at() && has(score, walk), "they are there when it strikes");
                check(h, mark(score, walk).at() == mark(score, YuStepsShape.WALK).at(), "all the walk burns at once");
            }
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ lightning that goes ahead

    /** Someone who goes on the same way from the start. */
    private static Score running(GameTestHelper h, ScoreShape shape, Vec3 prey, Vec3 each) {
        Score score = new Score(h.getLevel(), prey.subtract(0, 0, 8), AHEAD, prey, 1);
        shape.write(score);
        score.calls().forEach(call -> score.find(call.which(), prey.add(each.scale(call.at()))));
        return score.again(shape);
    }

    private static boolean strikesAt(Score score, int tick, Vec3 feet) {
        return strikes(score.beats().stream().filter(beat -> beat.at() == tick).toList(), feet);
    }

    @GameTest(template = "empty")
    public static void lightningWaitsForWhoeverGoesStraightOn(GameTestHelper h) {
        HuntingThunderShape shape = (HuntingThunderShape) shape(h, "hunting_thunder");
        Vec3 prey = prey(h);
        Vec3 each = new Vec3(RUNS, 0, 0);
        Score score = running(h, shape, prey, each);
        for (int i = 0; i < shape.times(); i++) {
            int warns = shape.timing().delay() + shape.timing().gap() * i - shape.timing().warn();
            int strikes = warns + shape.timing().warn();
            Vec3 on = score.ground(prey.add(each.scale(strikes)));
            check(h, strikesAt(score, strikes, on), "it does not go ahead of them, time " + i);
            Vec3 back = score.ground(prey.add(each.scale(warns - shape.timing().warn())));
            check(h, !strikesAt(score, strikes, back), "whoever turns back is struck, time " + i);
        }
        check(h, strikes(written(h, shape, prey, 1).beats(), prey), "whoever stays is struck");
        check(h, shape.finale() + 0.3 <= RUNS * shape.timing().warn(), "nobody can leave the last one");
        h.succeed();
    }

    // ------------------------------------------------------------------ the five phases

    /** Each has one answer, and doing the same as for another is not it. */
    @GameTest(template = "empty")
    public static void eachPhaseHasItsOwnAnswer(GameTestHelper h) {
        FivePhasesShape shape = (FivePhasesShape) shape(h, "five_phases");
        Vec3 prey = prey(h);
        double runs = RUNS * shape.timing().warn();
        java.util.Set<List<FivePhasesShape.Phase>> orders = new java.util.HashSet<>();
        for (int seed = 0; seed < SEEDS; seed++) {
            Score score = written(h, shape, prey, seed);
            List<FivePhasesShape.Phase> order = new java.util.ArrayList<>();
            for (int i = 0; i < 5; i++) {
                int strikes = shape.timing().delay() + shape.timing().gap() * i;
                int which = i;
                Mark mark = score.marks().stream().filter(one -> one.index() / FivePhasesShape.EACH == which).findFirst().orElseThrow();
                FivePhasesShape.Phase phase = FivePhasesShape.phase(mark.index());
                order.add(phase);
                switch (phase) {
                    case WOOD -> check(h, strikesAt(score, strikes, prey) && !strikesAt(score, strikes, prey.add(0, 0, -2.5)) && 2.5 < runs, "between the roots");
                    case FIRE -> check(h, strikesAt(score, strikes, prey) && !strikesAt(score, strikes, prey.add(shape.fire() + 0.4, 0, 0)) && shape.fire() + 0.4 <= runs, "away from the fire");
                    case EARTH -> check(h, !strikesAt(score, strikes, prey) && strikesAt(score, strikes, prey.add(shape.calm() + 1, 0, 0)), "still on the earth");
                    case METAL -> check(h, strikesAt(score, strikes, prey) && !strikesAt(score, strikes, prey.add(0, shape.low() + 0.1, 0)), "over the metal");
                    case WATER -> check(h, strikesAt(score, strikes, mark.place().add(2, 0, 0)) && !strikesAt(score, strikes, prey) && shape.draw() < RUNS, "far from the water");
                }
            }
            check(h, java.util.EnumSet.copyOf(order).size() == 5, "all five of them: " + order);
            orders.add(order);
        }
        check(h, orders.size() > SEEDS / 2, "always the same order");
        h.succeed();
    }

    // ------------------------------------------------------------------ the North Star

    @GameTest(template = "empty")
    public static void eachTornTalismanMakesTheStarSmaller(GameTestHelper h) {
        NorthStarShape shape = (NorthStarShape) shape(h, "north_star");
        Vec3 middle = prey(h);
        Score score = new Score(h.getLevel(), middle, AHEAD, middle, 1);
        shape.write(score);
        float whole = mark(score, NorthStarShape.STAR).size();
        check(h, whole < 24 && whole > 20, "one is only spared by the wall: " + whole);
        check(h, whole + 0.3 <= RUNS * (shape.falls() - mark(score, NorthStarShape.STAR).from()), "too far to run");
        for (int torn = 0; torn < shape.count(); torn++) {
            score.lose(torn, 60 + torn);
            Score next = score.again(shape);
            float size = mark(next, NorthStarShape.STAR).size();
            check(h, Math.abs(whole - (torn + 1) * shape.each() - size) < 0.01, "it does not lose its share: " + size);
            check(h, mark(next, Talismans.FIRST + torn).until() == 60 + torn, "the paper is gone");
            check(h, strikes(from(next, shape.falls()), middle) && !strikes(from(next, shape.falls()), middle.add(size + 1, 0, 0)), "it does not crush what it tells");
        }
        h.succeed();
    }

    /** The terrace is flat, and closed all around. */
    static void theTerraceIsClosed(GameTestHelper h, ServerLevel there, BlockPos middle) {
        check(h, BossWorld.is(there) && there.dimension().location().getPath().equals("star_terrace"), "in their own world: " + there.dimension().location());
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
