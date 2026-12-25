package net.ctd.ctdmod.formation.breach;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import net.ctd.ctdmod.minigame.MiniGame;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.minigame.MiniGameStatus;
import net.ctd.ctdmod.minigame.MiniGameType;
import net.ctd.ctdmod.minigame.MiniGameTypes;
import net.minecraft.SharedConstants;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The mini-game to breach a formation, "Le Sceau aux anneaux". A spark of Qi turns around a seal and must get to its
 * middle.
 * <ul>
 * <li>The main control makes it jump over the next {@link SealRing}, through its true opening: the one whose glow beats
 * with the heart of the seal. In a wall it falls back one ring; in a false opening, to the edge.</li>
 * <li>The second control makes it turn the other way.</li>
 * <li>In the middle, a {@link SealMemory} shows some elements, to choose again when they pass in front of the
 * spark.</li>
 * </ul>
 * Too many mistakes, or no time left, are a failure.
 */
public final class BreachGame implements MiniGame<SealView> {
    /** Length of a beat of the heart, in ticks. */
    public static final int BEAT_TICKS = 24;
    private static final float SPARK_SPEED = 0.17f / SharedConstants.TICKS_PER_SECOND;
    private static final float WHEEL_SPEED = 0.12f / SharedConstants.TICKS_PER_SECOND;

    private final BreachDifficulty difficulty;
    private final int maxMistakes;
    private final int kinds;
    private final List<SealRing> rings;
    private final Orbit spark;
    private final Orbit wheel;
    private final SealMemory memory;
    private int age;
    private int crossed;
    private int mistakes;
    private SealView.Move lastMove = SealView.Move.NONE;
    private int moveTick;

    /** @param kinds how many different elements the middle can show */
    public BreachGame(BreachDifficulty difficulty, int maxMistakes, int kinds, RandomSource random) {
        this.difficulty = difficulty;
        this.maxMistakes = maxMistakes;
        this.kinds = kinds;
        rings = Stream.generate(() -> new SealRing(random, difficulty)).limit(difficulty.rings()).toList();
        spark = new Orbit(random.nextFloat(), random.nextBoolean() ? SPARK_SPEED : -SPARK_SPEED);
        wheel = new Orbit(random.nextFloat(), random.nextBoolean() ? WHEEL_SPEED : -WHEEL_SPEED);
        memory = new SealMemory(random, kinds, difficulty.elements());
    }

    @Override
    public MiniGameType<SealView> type() {
        return MiniGameTypes.FORMATION_BREACH.get();
    }

    @Override
    public MiniGameStatus tick() {
        age++;
        rings.forEach(SealRing::tick);
        spark.tick();
        wheel.tick();
        if (isInMiddle()) {
            memory.tick();
        }
        if (isInMiddle() && memory.isComplete()) {
            return MiniGameStatus.COMPLETED;
        }
        return mistakes >= maxMistakes || age >= totalTicks() ? MiniGameStatus.FAILED : MiniGameStatus.RUNNING;
    }

    private int totalTicks() {
        return difficulty.seconds() * SharedConstants.TICKS_PER_SECOND;
    }

    private boolean isInMiddle() {
        return crossed >= rings.size();
    }

    // MOVES

    /** The value of the input is the {@link SealView#tick} the player saw, or 0 for now. */
    @Override
    public void onInput(UUID player, MiniGameInput input) {
        if (mistakes >= maxMistakes) {
            return;
        }
        if (input.isPress(MiniGameInput.SECONDARY)) {
            spark.reverse();
        } else if (input.isPress(MiniGameInput.PRIMARY)) {
            float ago = input.value() <= 0 ? 0 : Mth.clamp(age - input.value(), 0, Orbit.MEMORY);
            if (!isInMiddle()) {
                jump(ago);
            } else if (!memory.isShowing() && !memory.isComplete()) {
                choose(ago);
            }
        }
    }

    private void jump(float ago) {
        SealRing ring = rings.get(crossed);
        float place = spark.angleAgo(ago) - ring.orbit().angleAgo(ago);
        SealView.Opening opening = ring.openings().stream()
                .filter(one -> distance(place, one.place()) <= difficulty.opening() / 2).findFirst().orElse(null);
        if (opening == null) {
            crossed = Math.max(0, crossed - 1);
            show(SealView.Move.WALL);
        } else if (!opening.isTrue()) {
            crossed = 0;
            show(SealView.Move.FALSE_OPENING);
        } else {
            crossed++;
            show(SealView.Move.CROSSED);
        }
    }

    private void choose(float ago) {
        if (memory.choose(elementAt(spark.angleAgo(ago) - wheel.angleAgo(ago), kinds))) {
            show(SealView.Move.RIGHT_ELEMENT);
        } else {
            memory.restart();
            show(SealView.Move.WRONG_ELEMENT);
        }
    }

    /** The element of the wheel at a place on it. The first one has its middle at 0. */
    public static int elementAt(float place, int kinds) {
        return Math.min((int) (Mth.positiveModulo(place + 0.5f / kinds, 1f) * kinds), kinds - 1);
    }

    /** Between two places of a circle, at most half a turn. */
    private static float distance(float a, float b) {
        return Math.abs(Mth.positiveModulo(a - b + 0.5f, 1f) - 0.5f);
    }

    private void show(SealView.Move move) {
        lastMove = move;
        moveTick = age;
        if (move.isMistake()) {
            mistakes++;
        }
    }

    @Override
    public SealView state() {
        List<SealView.Ring> seen = rings.stream().map(ring -> new SealView.Ring(ring.orbit().angle(),
                ring.openings())).toList();
        return new SealView(age, Math.max(0, totalTicks() - age), totalTicks(), mistakes, maxMistakes, crossed,
                spark.angle(), difficulty.opening(), seen, wheel.angle(),
                new SealView.Memory(isInMiddle() && memory.isShowing(), isInMiddle() ? memory.shown()
                        : SealMemory.NOTHING, memory.found(), memory.length()), lastMove, moveTick);
    }
}
