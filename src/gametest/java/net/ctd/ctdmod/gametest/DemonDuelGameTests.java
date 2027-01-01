package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.SectArtScoreGameTests.author;
import static net.ctd.ctdmod.gametest.SectArtScoreGameTests.head;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.feat.FireFeat;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.foe.boss.LeaderFight;
import net.ctd.ctdmod.combat.foe.boss.Leadership;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.score.Beat;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.ctd.ctdmod.skill.art.shape.LastLightShape;
import net.ctd.ctdmod.skill.art.shape.SootShape;
import net.ctd.ctdmod.skill.art.shape.ThroneShape;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The light that closes while the head of the Heavenly Demon fights in it: see docs/specs/sects-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class DemonDuelGameTests {
    private static final int PHASE = 1;
    /** What a player runs in a tick, in blocks, and how many ticks they take to understand what is announced. */
    private static final double RUNS = 0.28;
    private static final int REACTS = 3;
    /** They look no farther ahead than this, in ticks. */
    private static final int SEES = 20;
    private static final int SEEDS = 12;
    private static final int TURN = 15;
    /** Above all that the tests build: the ground is level there. */
    private static final double SKY = 120;
    /** How the one of this test follows, in blocks per tick, and how near they come between two attacks. */
    private static final double FOLLOWS = 0.22;
    private static final double KEEPS = 4;
    /** Ticks from a whole attack with their sword to the next, and those that a fire of it takes to burn again. */
    private static final int ATTACKS = 60;
    private static final int BURNS = 10;

    private static Leadership.Trial trial(GameTestHelper h) {
        return h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SECT).get(ResourceLocation.parse("ctdmod:demon_celeste")).members().get("leader").leader().orElseThrow().phases().get(PHASE).trial().orElseThrow();
    }

    private static AABB body(Vec3 feet) {
        return AABB.ofSize(feet.add(0, 0.9, 0), 0.6, 1.8, 0.6);
    }

    /** An art under way, as {@code ScoreRun} plays it. */
    private static final class Cast {
        private final ScoreShape shape;
        private final int left;
        private Score score;

        private Cast(GameTestHelper h, ScoreShape shape, int left, Vec3 origin, Vec3 prey, long seed) {
            this.shape = shape;
            this.left = left;
            Vec3 way = prey.subtract(origin).multiply(1, 0, 1);
            score = new Score(h.getLevel(), origin, way.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : way.normalize(), prey, seed);
            shape.write(score);
        }

        private void look(int now, Vec3 prey) {
            List<Score.Call> due = score.calls().stream().filter(call -> call.at() == now - left).toList();
            if (!due.isEmpty()) {
                due.forEach(call -> score.find(call.which(), prey));
                score = score.again(shape);
            }
        }

        /** How many ticks before it strikes they know of something. */
        private int told(Zone zone) {
            return switch (shape) {
                case LastLightShape light when zone instanceof Zone.Rim -> SEES;
                case LastLightShape light -> light.timing().warn() - REACTS;
                case ThroneShape throne when zone instanceof Zone.Strip -> throne.burns() - REACTS;
                case ThroneShape throne -> throne.timing().warn() - REACTS;
                case SootShape soot -> soot.timing().warn() - REACTS;
                default -> throw new IllegalArgumentException("nobody knows when it is announced: " + shape);
            };
        }
    }

    /** The whole trial, against someone who sees what comes and steps aside, or who does not move. */
    private static final class Play {
        private final GameTestHelper h;
        private final Leadership.Trial trial;
        private final boolean moves;
        private final long seed;
        private final List<Cast> casts = new ArrayList<>();
        /** Where the fires of their sword are, and when they take. */
        private final List<Burning> fires = new ArrayList<>();
        private final Vec3 middle;
        private Vec3 prey;
        private Vec3 master;
        private int burnt;
        private int struck;

        private record Burning(Zone zone, int from, int until) {
            boolean at(int tick) {
                return tick >= from && tick <= until && (tick - from) % BURNS == 0;
            }
        }

        private Play(GameTestHelper h, boolean moves, long seed) {
            this.h = h;
            this.moves = moves;
            this.seed = seed;
            trial = trial(h);
            middle = h.absoluteVec(new Vec3(4.5, 2, 4.5)).add(0, SKY, 0);
            // the one who does not move has the very middle, and the other comes to them from some side
            Vec3 side = middle.add(Score.turned(new Vec3(0, 0, 1), seed * 360.0 / SEEDS).scale(KEEPS));
            master = moves ? middle : side;
            prey = moves ? side : middle;
        }

        private void run() {
            Leadership.Duel duel = trial.duel().orElseThrow();
            List<Skill> arts = duel.arts().stream().map(id -> Skills.get(h.getLevel().registryAccess(), id).orElseThrow()).toList();
            int cast = (int) seed;
            int next = duel.after() + duel.rest() / 2;
            for (int now = 0; now <= trial.lasts(); now++) {
                int tick = now;
                trial.waves().stream().filter(wave -> wave.at() == tick).forEach(wave -> begin((ScoreShape) wave.art().shape(), middle, tick));
                if (now >= next) {
                    begin((ScoreShape) ((QiArt) arts.get(cast++ % arts.size()).effect()).shape(), master, now);
                    next = now + duel.rest();
                }
                if (now > duel.after() && (now - duel.after()) % ATTACKS == 0) {
                    slash(now);
                }
                casts.forEach(one -> one.look(tick, prey));
                List<List<Zone>> seen = new ArrayList<>();
                for (int ahead = 0; ahead <= SEES; ahead++) {
                    seen.add(strikes(now, ahead, true));
                }
                if (moves) {
                    prey = step(seen);
                }
                AABB body = body(prey);
                burnt += seen.getFirst().stream().anyMatch(zone -> zone.touches(body)) ? 1 : 0;
                struck += strikes(now, 0, false).stream().anyMatch(zone -> zone.touches(body)) ? 1 : 0;
                Vec3 off = prey.subtract(master);
                if (now > duel.after() && off.length() > KEEPS) {
                    Vec3 nearer = master.add(off.normalize().scale(FOLLOWS));
                    master = nearer.closerThan(middle, duel.within()) ? nearer : master;
                }
            }
        }

        private void begin(ScoreShape shape, Vec3 from, int now) {
            casts.add(new Cast(h, shape, now, from, prey, seed * 31 + now));
        }

        /** All the fires that a whole attack with the sword leaves, toward whom it is for. */
        private void slash(int now) {
            Vec3 off = prey.subtract(master);
            Vec3 way = off.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : off.normalize();
            for (StrikeProfile blow : CombatStyles.get(h.getLevel().registryAccess(), "sword/demon").strikes()) {
                blow.feats().stream().filter(FireFeat.class::isInstance).map(FireFeat.class::cast).forEach(fire -> {
                    for (int i = 0; i < fire.count(); i++) {
                        Vec3 at = master.add(Score.turned(way, fire.angle()).scale(fire.ahead() + fire.step() * i));
                        fires.add(new Burning(new Zone.Disc(at, fire.radius(), 3), now + BURNS, now + fire.lasts()));
                    }
                });
            }
        }

        /** What they know will strike {@code ahead} ticks from now. @param light whether that of the light counts as well as what they do themself */
        private List<Zone> strikes(int now, int ahead, boolean light) {
            int tick = now + ahead;
            List<Zone> all = new ArrayList<>(casts.stream().filter(one -> light || !(one.shape instanceof LastLightShape))
                    .flatMap(one -> one.score.beats().stream().filter(beat -> beat.at() == tick - one.left && beat.share() > 0 && ahead <= one.told(beat.zone())).map(Beat::zone)).toList());
            fires.stream().filter(fire -> ahead <= BURNS && fire.at(tick)).map(Burning::zone).forEach(all::add);
            return all;
        }

        /** They stay if they can. Otherwise they run the shortest way out, in a straight line, and toward the middle rather than away from it. */
        private Vec3 step(List<List<Zone>> seen) {
            for (int steps = 0; steps <= SEES; steps++) {
                Vec3 best = null;
                double near = Double.MAX_VALUE;
                for (int turn = 0; turn < (steps == 0 ? 1 : 360); turn += TURN) {
                    Vec3 way = Score.turned(new Vec3(0, 0, 1), turn).scale(RUNS);
                    double far = prey.add(way.scale(steps)).distanceTo(middle);
                    if (far < near && isClear(seen, way, steps)) {
                        best = prey.add(way.scale(Math.min(1, steps)));
                        near = far;
                    }
                }
                if (best != null) {
                    return best;
                }
            }
            return prey;
        }

        private boolean isClear(List<List<Zone>> seen, Vec3 way, int steps) {
            for (int ahead = 0; ahead < seen.size(); ahead++) {
                List<Zone> zones = seen.get(ahead);
                if (!zones.isEmpty()) {
                    AABB body = body(prey.add(way.scale(Math.min(ahead + 1, steps))));
                    if (zones.stream().anyMatch(zone -> zone.touches(body))) {
                        return false;
                    }
                }
            }
            return true;
        }
    }

    @GameTest(template = "empty")
    public static void allOfItCanBeAvoidedInTheRoomLeft(GameTestHelper h) {
        List<String> caught = new ArrayList<>();
        for (int seed = 0; seed < SEEDS; seed++) {
            Play play = new Play(h, true, seed);
            play.run();
            if (play.burnt > 0) {
                caught.add(seed + ": " + play.burnt);
            }
        }
        check(h, caught.isEmpty(), "no way out of it, by seed: " + caught);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nobodyStaysInTheMiddle(GameTestHelper h) {
        for (int seed = 0; seed < SEEDS; seed++) {
            Play play = new Play(h, false, seed);
            play.run();
            check(h, play.struck >= 3, "what the light does not do itself hardly touches them: " + play.struck + " with the seed " + seed);
        }
        h.succeed();
    }

    /** The true one, sword in hand: on the ground, among those who fight them, and within their reach. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void theyFightWhileTheLightCloses(GameTestHelper h) {
        ServerPlayer p = author(h, 1.5);
        WanderingCultivator one = head(h, "demon_celeste");
        one.getRandom().setSeed(7);
        one.setHealth(0.6f * one.getMaxHealth());
        one.settle(null);                                                       // as if they had just come, in this phase
        Leadership.Trial trial = trial(h);
        Leadership.Duel duel = trial.duel().orElseThrow();
        for (int waited = 0; waited < 3 * trial.first() && !one.leads().filter(LeaderFight::isTrying).isPresent(); waited++) {
            tick(one, p);
        }
        LeaderFight fight = one.leads().orElseThrow();
        check(h, fight.isTrying() && fight.phase() == PHASE, "the light comes");
        check(h, fight.isUntouched() && fight.isStill(), "they gather it first");
        for (int i = 0; i <= duel.after(); i++) {
            tick(one, p);
        }
        check(h, duel.within() < ((LastLightShape) trial.waves().getFirst().art().shape()).to(), "their own place is in the light");
        check(h, !fight.isUntouched() && !fight.isStill() && !one.isNoGravity(), "then they come down to fight");
        check(h, fight.arts().size() == duel.arts().size() && fight.rest() == duel.rest(), "with the arts that the room is enough for");
        Vec3 home = one.position();
        one.setPos(home.add(duel.within() + 3, 0, 0));
        tick(one, p);
        check(h, one.position().subtract(home).horizontalDistance() < duel.within() + 1, "nobody draws them out of the light");
        one.setPos(home);
        int blows = 0;
        int touched = 0;
        StrikeAction last = null;
        for (int i = duel.after() + 2; i < trial.lasts(); i++) {
            check(h, fight.isTrying(), "it goes on");
            tick(one, p);
            if (Fighter.of(one).action() instanceof StrikeAction strike && strike != last) {
                touched += last != null && last.hasTouched() ? 1 : 0;
                last = strike;
                blows++;
            }
        }
        check(h, blows >= 8 && touched >= 4, "whoever does not move is struck: " + blows + " blows, " + touched + " of them touch");
        one.setHealth(0.2f * one.getMaxHealth());
        tick(one, p);
        check(h, fight.phase() == PHASE, "the next phase waits for the light to go out");
        for (int i = 0; i < 20 && fight.isTrying(); i++) {
            tick(one, p);
        }
        check(h, !fight.isTrying() && Fighter.of(one).isBroken(), "out of breath");
        one.discard();
        p.discard();
        h.succeed();
    }

    /** All in one tick of the world: what they let loose only begins, so that nothing but their weapon strikes. */
    private static void tick(WanderingCultivator one, ServerPlayer target) {
        target.setHealth(target.getMaxHealth());
        one.setTarget(target);
        one.tick();
    }
}
