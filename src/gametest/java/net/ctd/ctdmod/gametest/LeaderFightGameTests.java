package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.SectArtScoreGameTests.author;
import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.SectArtScoreGameTests.head;
import static net.ctd.ctdmod.gametest.SectArtScoreGameTests.here;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.action.VanishAction;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.foe.boss.LeaderFight;
import net.ctd.ctdmod.combat.foe.boss.Leadership;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.score.Beat;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.shape.BlackSunShape;
import net.ctd.ctdmod.skill.art.shape.BlastShape;
import net.ctd.ctdmod.skill.art.shape.BoardShape;
import net.ctd.ctdmod.skill.art.shape.ClosingShape;
import net.ctd.ctdmod.skill.art.shape.ConstellationShape;
import net.ctd.ctdmod.skill.art.shape.DemonStepsShape;
import net.ctd.ctdmod.skill.art.shape.EdictShape;
import net.ctd.ctdmod.skill.art.shape.FieldShape;
import net.ctd.ctdmod.skill.art.shape.GrateShape;
import net.ctd.ctdmod.skill.art.shape.HighTideShape;
import net.ctd.ctdmod.skill.art.shape.LanternsShape;
import net.ctd.ctdmod.skill.art.shape.LastLightShape;
import net.ctd.ctdmod.skill.art.shape.LineShape;
import net.ctd.ctdmod.skill.art.shape.MoonCutShape;
import net.ctd.ctdmod.skill.art.shape.PalmsShape;
import net.ctd.ctdmod.skill.art.shape.RainCutsShape;
import net.ctd.ctdmod.skill.art.shape.RelayShape;
import net.ctd.ctdmod.skill.art.shape.RollerShape;
import net.ctd.ctdmod.skill.art.shape.SheatheShape;
import net.ctd.ctdmod.skill.art.shape.SkySpearShape;
import net.ctd.ctdmod.skill.art.shape.SootShape;
import net.ctd.ctdmod.skill.art.shape.SpiderShape;
import net.ctd.ctdmod.skill.art.shape.SwoopShape;
import net.ctd.ctdmod.skill.art.shape.SwordsShape;
import net.ctd.ctdmod.skill.art.shape.ThroneShape;
import net.ctd.ctdmod.skill.art.shape.TideShape;
import net.ctd.ctdmod.skill.art.shape.WheelShape;
import net.ctd.ctdmod.skill.art.shape.WhirlShape;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the heads of the sects do besides their arts: all of it can be avoided, and none of it by standing still. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class LeaderFightGameTests {
    /** Blocks per tick of someone who runs, and what they do when they jump. */
    private static final double RUN = 0.28;
    private static final double LEAP = 0.42;
    private static final double FALLS = 0.08;
    private static final double DRAG = 0.98;

    private static void eachPhase(GameTestHelper h, BiConsumer<Leadership, Leadership.Phase> doing) {
        h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SECT).forEach(sect -> sect.members().values().forEach(member ->
                member.leader().ifPresent(rules -> rules.phases().forEach(phase -> doing.accept(rules, phase)))));
    }

    private static List<QiArt> ownArts(Leadership.Phase phase) {
        return java.util.stream.Stream.concat(phase.trial().stream().flatMap(trial -> trial.waves().stream()).map(Leadership.Wave::art), phase.grounds().stream().map(Leadership.Ground::art)).toList();
    }

    private static AABB body(Vec3 feet) {
        return AABB.ofSize(feet.add(0, 0.9, 0), 0.6, 1.8, 0.6);
    }

    private static Score written(GameTestHelper h, ScoreShape shape, Vec3 middle, Vec3 prey) {
        Score score = new Score(h.getLevel(), middle, new Vec3(0, 0, 1), prey, 42);
        shape.write(score);
        score.calls().forEach(call -> score.find(call.which(), prey));
        return score.again(shape);
    }

    private static boolean touches(Beat beat, AABB body) {
        return beat.share() > 0 && beat.zone().touches(body);
    }

    @GameTest(template = "empty")
    public static void whoeverStandsStillIsStruck(GameTestHelper h) {
        Vec3 middle = h.absoluteVec(new Vec3(4.5, 1, 4.5));
        List<String> misses = new ArrayList<>();
        eachPhase(h, (rules, phase) -> ownArts(phase).forEach(art -> {
            ScoreShape shape = (ScoreShape) art.shape();
            // one stands far from the middle for what closes on it, on this side of the wall of the test for what runs over the ground, and off the rocks
            Vec3 prey = middle.add(0, 0, shape instanceof ClosingShape closing ? closing.to() + 2 : shape instanceof RollerShape || shape instanceof WhirlShape || shape instanceof HighTideShape || shape instanceof SheatheShape || shape instanceof ThroneShape || shape instanceof DemonStepsShape ? 3 : 7);
            Score score = written(h, shape, middle, prey);
            if (score.beats().stream().noneMatch(beat -> touches(beat, body(new Vec3(prey.x, ground(score, prey), prey.z))))) {
                misses.add(shape.kind());
            }
        }));
        check(h, misses.isEmpty(), "they miss who does not move: " + misses);
        h.succeed();
    }

    private static double ground(Score score, Vec3 at) {
        return score.ground(at).y;
    }

    /** As far from the middle as the walls of their worlds let anyone go, in blocks. */
    private static final double WALL = 24;

    @GameTest(template = "empty")
    public static void nothingOfTheirsIsUnavoidable(GameTestHelper h) {
        Vec3 middle = h.absoluteVec(new Vec3(4.5, 1, 4.5));
        eachPhase(h, (rules, phase) -> ownArts(phase).forEach(art -> {
            switch (art.shape()) {
                case WheelShape wheel -> jumps(h, wheel, middle);
                case GrateShape grate -> {
                    check(h, grate.width() / 2 + 0.3 <= RUN * grate.timing().warn(), "no time to leave: " + grate);
                    check(h, grate.apart() - grate.width() > 1.2, "no room between two: " + grate);
                    check(h, grate.rows() == 1 || grate.timing().gap() >= grate.timing().warn() - 4, "two rows at once: " + grate);
                }
                case BlastShape blast -> check(h, blast.radius() * blast.finale() + 0.3 <= RUN * blast.timing().warn(), "nobody can leave it: " + blast);
                case FieldShape field -> check(h, field.radius() + 0.3 <= RUN * field.timing().warn(), "nobody can leave it: " + field);
                case ClosingShape closing -> check(h, closing.to() >= 8 && (closing.from() - closing.to()) / closing.closes() < RUN / 3, "too narrow or too fast: " + closing);
                case RollerShape beast when beast.high() <= 1 -> {
                    check(h, 2 * Math.PI * 5 * beast.spread() / 360 / (beast.count() - 1) > beast.width() + 1.2, "no room between two clefts: " + beast);
                    // over it all the time that it passes under them
                    check(h, clears(written(h, beast, middle, middle.add(0, 0, 4)), new Vec3(middle.x, written(h, beast, middle, middle).ground(middle).y, middle.z + 4), beast), "nobody jumps over " + beast);
                }
                case RollerShape beast -> {
                    check(h, beast.width() / 2 + 0.3 <= RUN * beast.timing().warn(), "no time to leave: " + beast);
                    check(h, beast.timing().gap() >= (beast.width() / 2 + 0.3) / RUN, "no time between two: " + beast);
                }
                case LineShape line -> check(h, line.width() / 2 + 0.3 <= RUN * line.timing().warn(), "no time to leave: " + line);
                case PalmsShape hands -> {
                    double run = 1.5 * hands.width() + 0.3;                     // to the farthest place that one may be missing
                    check(h, run <= RUN * (hands.timing().warn() + hands.from() / hands.speed()), "no time to reach the way out: " + hands);
                    check(h, hands.rows() == 1 || run <= RUN * hands.timing().gap(), "no time between two rows: " + hands);
                }
                // from the middle of a square to the next one of the other ink
                case BoardShape board -> check(h, board.radius() / board.many() / 2 + 0.3 <= RUN * Math.min(board.last(), board.delay()), "no time to change square: " + board);
                case LanternsShape lanterns -> {
                    double apart = 2 * lanterns.radius() * Math.sin(Math.PI / lanterns.count());
                    check(h, apart - lanterns.lit() <= RUN * lanterns.timing().warn(), "no time to reach the next one: " + lanterns);
                    check(h, apart <= 2 * lanterns.lit() && lanterns.out() < lanterns.count() - 1, "no way from one to the next: " + lanterns);
                }
                case WhirlShape whirl -> check(h, whirl.speed() + (whirl.to() - whirl.from()) / (whirl.legs() * whirl.leg()) < RUN && whirl.from() + 0.3 <= RUN * whirl.timing().warn(), "nobody outruns it: " + whirl);
                case SkySpearShape spear -> check(h, spear.radius() + 0.3 <= RUN * spear.timing().warn() && spear.crest() <= 1, "nobody leaves it, or jumps over what follows: " + spear);
                case SwoopShape beast -> check(h, beast.width() / 2 + 0.3 <= RUN * beast.timing().warn() && beast.trail() <= beast.width(), "no time to leave its way: " + beast);
                case TideShape tide -> {
                    // from the wall to a flower that is half a flower too far
                    double run = Math.sqrt(WALL * WALL + tide.radius() * tide.radius() - 2 * WALL * tide.radius() * Math.cos(2 * Math.PI / tide.perches()));
                    check(h, run - 1.5 <= RUN * tide.timing().warn(), "no time to reach a flower: " + tide);
                }
                case SpiderShape beast -> {
                    check(h, Math.max(beast.radius(), beast.falls()) + 0.3 <= RUN * beast.timing().warn() && beast.last() >= beast.timing().warn(), "no time to leave: " + beast);
                    check(h, beast.reach() * Math.sqrt(2) > 2 * beast.radius() + 1.2, "no room between its legs: " + beast);
                }
                case RelayShape relay -> {
                    check(h, relay.finale() + 0.3 <= RUN * relay.timing().warn(), "no time to leave the middle: " + relay);
                    check(h, relay.half() + 0.3 <= RUN * Math.min(relay.timing().warn(), relay.last()), "no time to leave a way: " + relay);
                }
                case ConstellationShape sky -> {
                    check(h, sky.half() + 0.3 <= RUN * sky.timing().warn(), "no time to leave a wall: " + sky);
                    // the next figure is told while the walls still stand, and never strikes before they fall
                    check(h, sky.figures().size() == 1 || sky.timing().gap() > sky.lasts() && sky.timing().gap() - sky.timing().warn() <= sky.lasts(), "two skies at once: " + sky);
                }
                case SwordsShape swords -> {
                    check(h, Math.max(swords.radius(), swords.half()) + 0.3 <= RUN * swords.timing().warn(), "no time to leave a sword: " + swords);
                    check(h, swords.length() == 0 || swords.waits() > 0 && swords.every() > 2, "no time to see which one topples: " + swords);
                }
                // from one shelter to the next on their circle, they are as far as it is wide when six stand
                case EdictShape edict -> {
                    check(h, edict.swords() == 6 && edict.apart() + edict.lee() / 2 <= RUN * edict.timing().warn(), "no time to reach a shelter: " + edict);
                    check(h, edict.wide() > 0.9 && edict.swords() > edict.breaks() * (edict.waves() - 1), "no shelter is left: " + edict);
                }
                case SheatheShape ways -> check(h, ways.half() + 0.3 <= RUN * ways.waits(), "no time to leave the last way: " + ways);
                case RainCutsShape rain -> check(h, 2 * rain.half() + 0.6 <= RUN * rain.waits(), "no room between them: " + rain);
                // one jumps over it: rocks only help
                case HighTideShape tide -> check(h, tide.low() < 1 && tide.timing().warn() >= 20 && tide.timing().gap() >= 20, "no time to jump again: " + tide);
                case MoonCutShape moon -> check(h, moon.low() < 1 && moon.over() > 1.5 && moon.over() < 1.8 && moon.timing().warn() >= 16 && moon.timing().gap() >= moon.timing().warn(), "nobody can tell which it is: " + moon);
                case SootShape soot -> check(h, soot.half() + 0.3 <= RUN * soot.timing().warn() && soot.trails() < 9, "no room beside the trails: " + soot);
                case BlackSunShape sun -> check(h, sun.apart() + sun.lee() <= RUN * sun.timing().warn() && Math.toRadians(sun.turns()) * sun.lee() < RUN, "nobody can stay in a shadow: " + sun);
                case LastLightShape light -> check(h, light.radius() + 0.3 <= RUN * light.timing().warn() && light.to() > 3 * light.radius(), "no clean corner: " + light);
                default -> h.fail("nobody checked that this can be avoided: " + art.shape());
            }
        }));
        h.succeed();
    }

    /** Whoever jumps at the right moment has the blade go under them, near the middle as well as far from it. */
    private static void jumps(GameTestHelper h, WheelShape wheel, Vec3 middle) {
        Score score = written(h, wheel, middle, middle);
        double floor = score.ground(middle).y;
        for (double far = 5; far < wheel.radius(); far += 3) {
            Vec3 feet = new Vec3(middle.x, floor, middle.z + far);
            List<Integer> hits = score.beats().stream().filter(beat -> touches(beat, body(feet))).map(Beat::at).distinct().sorted().toList();
            check(h, !hits.isEmpty(), "the blade never comes");
            int from = hits.getFirst();
            int until = from;
            while (hits.contains(until + 1)) {
                until++;
            }
            boolean avoided = false;
            for (int leaves = from - 8; leaves <= from && !avoided; leaves++) {
                avoided = clears(score, feet, leaves, until);
            }
            check(h, avoided, "nobody jumps over " + wheel + " from " + far + " blocks");
        }
    }

    /** Whether there is a moment to jump that spares them. */
    private static boolean clears(Score score, Vec3 feet, RollerShape cleft) {
        List<Integer> hits = score.beats().stream().filter(beat -> touches(beat, body(feet))).map(Beat::at).distinct().sorted().toList();
        return !hits.isEmpty() && java.util.stream.IntStream.rangeClosed(hits.getFirst() - 8, hits.getFirst()).anyMatch(leaves -> clears(score, feet, leaves, hits.getLast()));
    }

    private static boolean clears(Score score, Vec3 feet, int leaves, int until) {
        double up = 0;
        double speed = LEAP;
        for (int tick = leaves; tick <= until; tick++) {
            int now = tick;
            AABB body = body(feet.add(0, up, 0));
            if (score.beats().stream().anyMatch(beat -> beat.at() == now && touches(beat, body))) {
                return false;
            }
            up = Math.max(0, up + speed);
            speed = (speed - FALLS) * DRAG;
        }
        return true;
    }

    @GameTest(template = "empty")
    public static void theyAreNeverIdleNorAlwaysTheSame(GameTestHelper h) {
        eachPhase(h, (rules, phase) -> {
            check(h, phase.flow().isPresent(), "no rhythm of their own");
            phase.flow().ifPresent(flow -> {
                check(h, flow.chains().stream().distinct().count() >= 3, "too few attacks");
                check(h, flow.chains().stream().allMatch(chain -> chain.size() >= 4 && chain.size() <= 6), "from four to six blows");
                check(h, 2 * flow.rest() <= 40, "more than two seconds without anything");
            });
        });
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aTrialHoldsThenLeavesThemOutOfBreath(GameTestHelper h) {
        ServerPlayer p = author(h, 1.5);
        WanderingCultivator one = head(h);
        LeaderFight fight = here(one);
        one.setHealth(0.6f * one.getMaxHealth());
        fight.tick();
        Leadership.Trial trial = fight.rules().phases().get(fight.phase()).trial().orElseThrow();
        one.setTarget(p);
        int waited = 0;
        for (; !fight.isTrying() && waited < 2000; waited++) {
            one.setOnGround(true);
            fight.tick();
        }
        check(h, waited < fight.rules().held() + trial.first() + 5, "it comes: " + waited);
        check(h, fight.isUntouched() && fight.isStill() && one.isNoGravity(), "out of reach");
        for (int i = 0; i < trial.lasts() + 1; i++) {
            check(h, fight.isTrying(), "it goes on");
            fight.tick();
        }
        one.setOnGround(true);
        fight.tick();
        check(h, !fight.isTrying() && !one.isNoGravity() && Fighter.of(one).isBroken(), "out of breath");
        check(h, !fight.isUntouched(), "and within reach");
        one.discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void nobodyDrinksInPeace(GameTestHelper h) {
        ServerPlayer p = author(h, 1.5);
        WanderingCultivator one = head(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.HONEY_BOTTLE));
        p.startUsingItem(InteractionHand.MAIN_HAND);
        check(h, p.isUsingItem(), "they drink");
        one.setTarget(p);
        boolean vanished = false;
        boolean struck = false;
        for (int i = 0; i < 30 && !struck; i++) {
            one.setTarget(p);
            one.setOnGround(true);
            one.tick();
            vanished |= Fighter.of(one).action() instanceof VanishAction;
            struck = vanished && Fighter.of(one).action() instanceof StrikeAction;
        }
        check(h, vanished && struck, "they are there at once: " + Optional.ofNullable(Fighter.of(one).action()));
        one.discard();
        h.succeed();
    }
}
