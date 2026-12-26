package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.FlightPose;
import net.ctd.ctdmod.skill.effect.FlyingSword;
import net.ctd.ctdmod.skill.effect.FlyingWeapon;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The light of a weapon that flies, as its file tells: a line behind it, the circle it draws as it turns, what is seen where it goes through someone. The weapon itself for one of Qi. A white shock when it is turned. */
public final class SwordWake implements WorldEffect {
    private static final int ICE = 0x80C7FF;
    private static final int PALE = 0xDBF2FF;
    /** Ticks one of Qi takes to appear. */
    private static final int LENGTH = 5;
    /** Half widths and strengths, from the halo to the heart. */
    private static final float[][] LAYERS = {{0.22f, 0.35f}, {0.11f, 0.6f}, {0.045f, 1}};
    /** Of a sword of Qi, in blocks: half of it, and half of its width. */
    private static final float HALF = 0.72f;
    private static final float WIDE = 0.20f;
    private static final float CLEAR = 0.55f;
    /** Of a weapon of Qi that has a shape of its own. */
    private static final float LIKENESS = 0.75f;
    /** The same for what is worn: it is hollow, and seen through many times. */
    private static final float HOLLOW = 0.22f;
    /** How far each side of the wheel leaves its light behind it, in radians, and in how many parts a circle is drawn. */
    private static final float BEHIND = 2.4f;
    private static final int PARTS = 48;
    /** Ticks the circle of a single turn stays once it is closed. */
    private static final float FADES = 4;
    /** From a turn of the line that winds to the next, in blocks, and its points between two of the line. */
    private static final float WINDS = 1.1f;
    private static final int FINE = 6;
    /** Ticks a ring is seen where it went through someone. */
    private static final float PIERCED = 6;
    /** Half of a cut, in blocks, how wide it is, how far it leans from the horizon, in radians, and ticks it is seen. */
    private static final float CUT = 0.6f;
    private static final float THIN = 0.035f;
    private static final float LEANS = 0.55f;
    private static final float CLOSES = 5;
    /** Ticks a shock is seen, and its size in blocks. */
    private static final float SHOCK = 7;
    private static final float RING = 0.75f;
    private static final int SPARKS = 14;
    /** Light nearer than this to the eyes fades, in blocks. */
    private static final float NEAR = 2.2f;
    private static final int NEVER = -100;

    private final FlyingSword sword;
    /** Where it was at each tick, the last one at the end; a list for each line it leaves. */
    private final List<List<Vec3>> ways = new ArrayList<>();
    private int age;
    private int turned = NEVER;
    private Vec3 turnedAt = Vec3.ZERO;
    /** How far it went before the first of these places, in blocks. */
    private double gone;
    /** Where it last went through someone, and how it pointed then. */
    private Vec3 passed;
    private Vec3 passedAt;
    private Quaternionf passing = new Quaternionf();

    private SwordWake(FlyingSword sword) {
        this.sword = sword;
    }

    public static void follow(FlyingSword sword) {
        WorldEffects.add(new SwordWake(sword));
    }

    @Override
    public void tick() {
        age++;
        if (!sword.isRemoved()) {
            List<Vector3f> lines = FlightPose.lines(sword, 1);
            for (int i = 0; i < lines.size(); i++) {
                if (ways.size() == i) {
                    ways.add(new ArrayList<>());
                }
                ways.get(i).add(sword.position().add(new Vec3(lines.get(i))));
            }
        }
        for (List<Vec3> way : ways) {
            if (way.size() > trace().ticks() || sword.isRemoved() && !way.isEmpty()) {
                Vec3 left = way.removeFirst();
                gone += way.isEmpty() ? 0 : left.distanceTo(way.getFirst());
            }
        }
        if (sword.passedAt() != passed) {
            passed = sword.passedAt();
            passedAt = passed.add(new Vec3(FlightPose.first(sword)));
            passing = FlightPose.ahead(sword, 1);
        }
        if (turned == NEVER && sword.state() == FlyingSword.State.FALLS) {
            turned = age;
            turnedAt = sword.position();
        }
    }

    private FlyingWeapon.Trace trace() {
        return sword.weapon() == null ? FlyingWeapon.Trace.NONE : sword.weapon().trace();
    }

    @Override
    public boolean isOver() {
        return sword.isRemoved() && ways.stream().allMatch(List::isEmpty) && age - turned > SHOCK;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        LightBrush light = new LightBrush(new Matrix4f());
        boolean falls = !sword.isRemoved() && sword.state() == FlyingSword.State.FALLS;
        Vec3 now = sword.isRemoved() ? null : sword.getPosition(partialTick);
        if (!falls) {
            List<Vector3f> lines = now == null ? List.of() : FlightPose.lines(sword, partialTick);
            for (int i = 0; i < ways.size(); i++) {
                line(fx, light, ways.get(i), now == null ? null : now.add(new Vec3(lines.get(i))));
            }
        }
        if (now != null && !falls && FlightPose.isSpinning(sword, partialTick)) {
            wheel(light, fx.local(now), partialTick);
        }
        if (now != null && passedAt != null) {
            passed(light, fx.local(passedAt), sword.sincePass(partialTick));
            cuts(light, fx.local(passedAt), sword.sincePass(partialTick));
        }
        if (now != null && sword.isOfQi()) {
            ofQi(light, fx.local(now), partialTick);
        }
        float since = age + partialTick - turned;
        if (since < SHOCK) {
            shock(light, fx.local(turnedAt), Math.max(0, since / SHOCK));
        }
        light.paint();
    }

    private void ofQi(LightBrush light, Vector3f at, float partialTick) {
        float strength = Math.min(1, (sword.tickCount + partialTick) / LENGTH) * light.away(at, NEAR);
        if (QiLikeness.has(sword.item())) {
            boolean worn = WeaponHold.isWorn(sword.item());
            for (FlightPose.Piece piece : FlightPose.pieces(sword, partialTick)) {
                QiLikeness.draw(sword.item(), new Matrix4f().translation(at).mul(piece.held()), worn && piece.left(), ICE, (worn ? HOLLOW : LIKENESS) * strength);
            }
            return;
        }
        Vector3f half = FlightPose.ahead(sword, partialTick).transform(new Vector3f(0, HALF, 0));
        light.line(LightBrush.Light.BLADE, new Vector3f(at).sub(half), new Vector3f(at).add(half), WIDE, ICE, CLEAR * strength, sword.getId());
    }

    /** Behind both ends of a weapon that turns without end. */
    private void wheel(LightBrush light, Vector3f at, float partialTick) {
        float radius = trace().circle();
        if (radius == 0) {
            return;
        }
        Quaternionf turn = FlightPose.turn(sword, partialTick);
        float behind = -Math.signum(sword.weapon().spin().speed()) * BEHIND;
        for (float end : new float[] {0, Mth.PI}) {
            arc(light, at, turn, radius, end + behind, end, end == 0 ? 1 : 0.6f);
        }
    }

    /** The circle of a single turn, and the ring of what pierces. */
    private void passed(LightBrush light, Vector3f at, float since) {
        FlyingWeapon.Trace trace = trace();
        float speed = sword.weapon() == null || !sword.weapon().spin().passing() ? 0 : sword.weapon().spin().speed() * Mth.DEG_TO_RAD;
        if (trace.circle() > 0 && speed != 0) {
            float whole = Mth.TWO_PI / Math.abs(speed);
            arc(light, at, passing, trace.circle(), 0, speed * Math.min(since, whole), 1 - Mth.clamp((since - whole) / FADES, 0, 1));
        }
        if (trace.pierce() > 0 && since < PIERCED) {
            float left = 1 - since / PIERCED;
            float size = trace.pierce() * (1 - 0.6f * left * left) * light.away(at, NEAR);
            PalmWave.ring(light, at, passing.transform(new Vector3f(size, 0, 0)), passing.transform(new Vector3f(0, 0, size)), 0.03f, PALE, left);
        }
    }

    /** Across the way it went, each one leaning to the other side. */
    private void cuts(LightBrush light, Vector3f at, float since) {
        for (int i = 0; since < CLOSES && i < trace().cuts(); i++) {
            float left = 1 - since / CLOSES;
            float lean = i % 2 == 0 ? LEANS : -LEANS;
            Vector3f half = passing.transform(new Vector3f(Mth.cos(lean), 0, Mth.sin(lean))).mul(CUT * (0.6f + 0.4f * left));
            light.line(LightBrush.Light.CUT, new Vector3f(at).sub(half), new Vector3f(at).add(half), THIN, PALE, left * light.away(at, NEAR), i);
        }
    }

    /** A part of a circle in the plane of a weapon that points along y, brighter where it ends. The angles are from this y, in radians. */
    private static void arc(LightBrush light, Vector3f at, Quaternionf turn, float radius, float from, float to, float strength) {
        if (strength <= 0 || from == to) {
            return;
        }
        Vector3f[] points = new Vector3f[PARTS + 1];
        for (int i = 0; i <= PARTS; i++) {
            float angle = Mth.lerp((float) i / PARTS, from, to);
            points[i] = turn.transform(new Vector3f(-radius * Mth.sin(angle), radius * Mth.cos(angle), 0)).add(at);
        }
        ribbons(light, points, 1, strength);
    }

    /** A soft light, a clear one and a white heart along the same points, that vanish towards the first one. */
    private static void ribbons(LightBrush light, Vector3f[] points, float wide, float strength) {
        for (float[] layer : LAYERS) {
            light.ribbon(LightBrush.Light.CUT, points, along -> wide * layer[0] * (0.3f + 0.7f * along), layer == LAYERS[2] ? PALE : ICE,
                    along -> strength * layer[1] * along * light.away(points[Math.round(along * (points.length - 1))], NEAR), false, 0);
        }
    }

    private void line(FxBrush fx, LightBrush light, List<Vec3> way, Vec3 now) {
        List<Vec3> line = WakeLine.through(way, now);
        if (line.isEmpty()) {
            return;
        }
        Vector3f[] points = line.stream().map(fx::local).toArray(Vector3f[]::new);
        ribbons(light, points, trace().wide(), 1);
        if (trace().spiral() > 0) {
            winds(light, points, trace().spiral());
        }
    }

    /** A finer line around it, that stays where it is as the weapon goes on. */
    private void winds(LightBrush light, Vector3f[] line, float wide) {
        Vector3f[] points = new Vector3f[(line.length - 1) * FINE + 1];
        float far = (float) (gone % WINDS);
        for (int part = 0; part < line.length - 1; part++) {
            Vector3f along = new Vector3f(line[part + 1]).sub(line[part]);
            float length = along.length();
            Vector3f aside = new Vector3f(along).cross(0, 1, 0);
            aside = aside.lengthSquared() < 1e-6f ? new Vector3f(wide, 0, 0) : aside.normalize(wide);
            Vector3f over = length < 1e-3f ? new Vector3f(0, wide, 0) : new Vector3f(aside).cross(along).div(length);
            for (int i = part == 0 ? 0 : 1; i <= FINE; i++) {
                float share = (float) i / FINE;
                float angle = Mth.TWO_PI * (far + share * length) / WINDS;
                points[part * FINE + i] = new Vector3f(line[part]).fma(share, along).fma(Mth.cos(angle), aside).fma(Mth.sin(angle), over);
            }
            far += length;
        }
        light.ribbon(LightBrush.Light.CUT, points, along -> 0.022f, PALE, along -> {
            float away = light.away(points[Math.round(along * (points.length - 1))], 2 * NEAR);
            return 0.8f * along * away * away * away;
        }, false, 0);
    }

    private static void shock(LightBrush light, Vector3f at, float gone) {
        float open = 1 - (1 - gone) * (1 - gone);
        float left = 1 - gone;
        Vector3f way = new Vector3f(at).normalize();
        Vector3f right = new Vector3f(way).cross(0, 1, 0).normalize(RING * open + 0.1f);
        PalmWave.ring(light, at, right, new Vector3f(right).cross(way), 0.03f, PALE, left);
        RandomSource random = RandomSource.create(SPARKS);
        for (int i = 0; i < SPARKS; i++) {
            Vector3f out = new Vector3f(random.nextFloat() - 0.5f, random.nextFloat() - 0.4f, random.nextFloat() - 0.5f).normalize();
            float reach = RING * (0.6f + random.nextFloat());
            light.line(LightBrush.Light.CUT, new Vector3f(at).fma(reach * gone, out), new Vector3f(at).fma(reach * open, out), 0.025f, PALE, left, i);
        }
        light.facing(LightBrush.Light.STAR, at, 0.7f * left, 0, PALE, left, 5);
    }

    @Override
    public Vec3 center() {
        return sword.position();
    }

    @Override
    public double reach() {
        return 64;
    }
}
