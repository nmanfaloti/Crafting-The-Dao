package net.ctd.ctdmod.skill.art.score;

import java.util.ArrayList;
import java.util.List;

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
    private final RandomSource random;
    private final List<Beat> beats = new ArrayList<>();
    private final List<Mark> marks = new ArrayList<>();
    private final List<Track> tracks = new ArrayList<>();
    private int groups;
    private int step;
    private int late;
    private float share = 1;

    /** @param origin the feet of its author @param heading where they look, level @param place the one they aim at, on the ground */
    public Score(Level level, Vec3 origin, Vec3 heading, Vec3 place, long seed) {
        this.level = level;
        this.origin = origin;
        this.heading = heading;
        this.place = place;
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
        return heading.yRot((float) (-degrees * Mth.DEG_TO_RAD));
    }

    public Vec3 place() {
        return place;
    }

    public RandomSource random() {
        return random;
    }

    /** The same place, on the ground. */
    public Vec3 ground(Vec3 at) {
        return GroundPath.ground(level, at, SEARCH);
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
        writing.run();
        late = lateBefore;
        this.share = shareBefore;
        step++;
    }

    public void beat(int at, Zone zone, float share, int group, int again, @Nullable Force force, boolean bare, float scar) {
        beats.add(new Beat(late + at, zone, share * this.share, group, again, force, bare, scar));
    }

    public void mark(int index, int from, int at, int until, Vec3 place, Vec3 way, float size, float length) {
        marks.add(new Mark(step, index, late + from, late + at, late + until, place, way, size, length));
    }

    public void track(int index, int from, List<Vec3> points, Vec3 way, float size) {
        tracks.add(new Track(step, index, late + from, List.copyOf(points), way, size));
    }

    // ------------------------------------------------------------------ to play it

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
