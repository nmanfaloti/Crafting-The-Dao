package net.ctd.ctdmod.skill.art.score;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.skill.art.shape.GroundPath;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * All that an art will do, written down as it leaves. The server plays the beats and the clients draw the marks and the tracks: both
 * write the same score, from the same places and the same seed.
 */
public final class Score {
    /** How far around the height of an art the ground is looked for, in blocks. */
    private static final double SEARCH = 6;

    private final Level level;
    private final Vec3 origin;
    private final Vec3 heading;
    private final Vec3 place;
    private final long seed;
    private final RandomSource random;
    /** Where the prey of each call was found, for those already made. Shared by all the times it is written again. */
    private final Map<Integer, Vec3> found;
    /** The ground as it was when it was first looked for: the art itself digs it. Shared as well. */
    private final Map<Vec3, Vec3> grounds;
    /** When each part that someone broke was, by its number. Shared as well. */
    private final Map<Integer, Integer> lost;
    private final List<Call> calls = new ArrayList<>();
    /** Marks that wait for a call: nobody knows yet where they are. */
    private final Set<Mark> vague = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean waits;
    private final List<Beat> beats = new ArrayList<>();
    private final List<Mark> marks = new ArrayList<>();
    private final List<Track> tracks = new ArrayList<>();
    private int groups;
    private int step;
    private int late;
    private float share = 1;

    /** A moment when its author looks again for whom it strikes. @param at ticks after it left */
    public record Call(int which, int at) {
    }

    /** @param origin the feet of its author @param heading where they look, level @param place the one they aim at, on the ground */
    public Score(Level level, Vec3 origin, Vec3 heading, Vec3 place, long seed) {
        this(level, origin, heading, place, seed, new HashMap<>(), new HashMap<>(), new HashMap<>());
    }

    private Score(Level level, Vec3 origin, Vec3 heading, Vec3 place, long seed, Map<Integer, Vec3> found, Map<Vec3, Vec3> grounds, Map<Integer, Integer> lost) {
        this.level = level;
        this.origin = origin;
        this.heading = heading;
        this.place = place;
        this.seed = seed;
        this.found = found;
        this.grounds = grounds;
        this.lost = lost;
        random = RandomSource.create(seed);
        // the first numbers of near seeds are alike
        random.nextLong();
    }

    // ------------------------------------------------------------------ to write it

    public Level level() {
        return level;
    }

    public Vec3 origin() {
        return origin;
    }

    public Vec3 heading() {
        return heading;
    }

    /** @param degrees to the right */
    public Vec3 heading(double degrees) {
        return turned(heading, degrees);
    }

    public Vec3 place() {
        return place;
    }

    public RandomSource random() {
        return random;
    }

    /** The same place, on the ground. */
    public Vec3 ground(Vec3 at) {
        return grounds.computeIfAbsent(at, one -> GroundPath.ground(level, one, SEARCH));
    }

    /**
     * Where whom it strikes is at a moment. Until then nobody knows, and it is written again once they do: what is written after this one
     * must not change how many times this is called.
     */
    public Vec3 prey(int at) {
        Call call = new Call(calls.size(), Math.max(0, late + at));
        calls.add(call);
        waits = !found.containsKey(call.which);
        return found.getOrDefault(call.which, place);
    }

    /** Whether whom a call is for is known. @param which calls are numbered from 0, in the order they are written */
    public boolean isFound(int which) {
        return found.containsKey(which);
    }

    /** The way to them, level. */
    public Vec3 toward(Vec3 prey) {
        Vec3 off = prey.subtract(origin).multiply(1, 0, 1);
        return off.lengthSqr() < 0.25 ? heading : off.normalize();
    }

    /** @param degrees to the right */
    public static Vec3 turned(Vec3 way, double degrees) {
        return way.yRot((float) (-degrees * Mth.DEG_TO_RAD));
    }

    public int newGroup() {
        return groups++;
    }

    /** Writes a part that starts later, and is not as strong. */
    public void part(int after, float share, Runnable writing) {
        int lateBefore = late;
        float shareBefore = this.share;
        late += after;
        this.share *= share;
        waits = false;
        writing.run();
        waits = false;
        late = lateBefore;
        this.share = shareBefore;
        step++;
    }

    public void beat(int at, Zone zone, float share, int group, int again, @Nullable Force force, boolean bare, float scar) {
        beats.add(new Beat(late + at, zone, share * this.share, group, again, force, bare, scar));
    }

    public void mark(int index, int from, int at, int until, Vec3 place, Vec3 way, float size, float length) {
        Mark mark = new Mark(step, index, late + from, late + at, late + until, place, way, size, length);
        marks.add(mark);
        if (waits) {
            vague.add(mark);
        }
    }

    public void track(int index, int from, List<Vec3> points, Vec3 way, float size) {
        tracks.add(new Track(step, index, late + from, List.copyOf(points), way, size));
    }

    // ------------------------------------------------------------------ to play it

    public List<Call> calls() {
        return calls;
    }

    /** Someone was found: it must be written again. */
    public void find(int which, Vec3 prey) {
        found.put(which, prey);
    }

    /** The same art, with all those that were found since. */
    public Score again(ScoreShape shape) {
        Score next = new Score(level, origin, heading, place, seed, found, grounds, lost);
        shape.write(next);
        return next;
    }

    /** Someone broke a part of it: it must be written again. */
    public void lose(int part, int at) {
        lost.putIfAbsent(part, at);
    }

    /** Ticks after it left when someone broke that part; far beyond its end if nobody did. What is written must not call for less prey because of it. */
    public int lostAt(int part) {
        return lost.getOrDefault(part, Integer.MAX_VALUE);
    }

    /** Whether nobody knows yet where it will be. */
    public boolean isVague(Mark mark) {
        return vague.contains(mark);
    }

    public List<Beat> beats() {
        return beats;
    }

    public List<Mark> marks() {
        return marks;
    }

    public List<Track> tracks() {
        return tracks;
    }

    /** Ticks until nothing of it is left. */
    public int length() {
        int last = 0;
        for (Beat beat : beats) {
            last = Math.max(last, beat.at());
        }
        for (Mark mark : marks) {
            last = Math.max(last, mark.until());
        }
        for (Track track : tracks) {
            last = Math.max(last, track.until());
        }
        return last;
    }
}
