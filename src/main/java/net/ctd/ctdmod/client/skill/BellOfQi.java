package net.ctd.ctdmod.client.skill;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.skill.BellShape.Carving;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The bell around someone. What is carved lights up from its mouth to its crown with what it has taken; whoever is in it only sees its sides. */
final class BellOfQi implements WorldEffect {
    static final int DULL = 0x6F5746;
    static final int BRONZE = 0x9C7F66;
    static final int IVORY = 0xFFFAEE;
    /** Ticks to come down, to go away, and to fall apart. */
    private static final float COMES = 5;
    private static final float GOES = 4;
    private static final float FALLS = 13;
    /** Ticks the rings of a blow spread. */
    private static final float RIPPLE = 9;
    private static final int AROUND = 64;
    private static final int HIGH = 30;
    /** Nobody holds it longer, in ticks, whatever the server forgot to tell. */
    private static final int LONGEST = 200;
    /** Beyond this, in blocks, the finest lines are not drawn. */
    private static final float FAR = 20;
    private static final float FINE = 0.0075f;
    private static final double REACH = 64;
    private static final float OWN_WIDTH = 0.62f;
    /** Of its ring, on the crown. */
    private static final float RING_WIDE = 0.15f;
    private static final float RING_HIGH = 0.19f;

    /** A blow it took. @param angle where @param at when */
    private record Hit(float angle, float height, int at) {
    }

    private final Entity body;
    private final List<Hit> hits = new ArrayList<>();
    private int age;
    /** What it is filled to, and what is shown of it. */
    private float filled;
    private float shown;
    private float shownBefore;
    private int gone = Integer.MAX_VALUE;
    private int broken = Integer.MAX_VALUE;
    @Nullable
    private BellCracks cracks;
    /** Which plate each carved point is on. */
    private int[][] plates = {};
    /** Where it was, once it is broken: it does not follow any more. */
    private Vec3 left = Vec3.ZERO;

    BellOfQi(Entity body) {
        this.body = body;
    }

    // ------------------------------------------------------------------ what happens to it

    void struck(Vec3 way, float now) {
        filled = now;
        if (way.y == 0) {
            hits.add(new Hit(angle(way), 0.5f, age));
        }
    }

    private static float angle(Vec3 way) {
        return (float) Mth.atan2(way.z, way.x);
    }

    void breaks(Vec3 way) {
        cracks = new BellCracks(way.y == 0 ? angle(way) : 0, 0.52f, body.level().random);
        broken = age;
        left = body.position();
        plates = BellShape.CARVINGS.stream().map(line -> {
            int[] on = new int[line.places().length];
            for (int i = 0; i < on.length; i++) {
                on[i] = cracks.on(line.places()[i]);
            }
            return on;
        }).toArray(int[][]::new);
    }

    void goes(boolean atOnce) {
        gone = atOnce ? age - (int) GOES : age;
    }

    @Override
    public void tick() {
        age++;
        shownBefore = shown;
        shown = Mth.lerp(0.4f, shown, filled);
        hits.removeIf(hit -> age > hit.at + RIPPLE);
    }

    @Override
    public boolean isOver() {
        return body.isRemoved() || age > LONGEST || age - (long) gone >= GOES || age - (long) broken >= FALLS;
    }

    @Override
    public Vec3 center() {
        return body.position();
    }

    @Override
    public double reach() {
        return REACH;
    }

    // ------------------------------------------------------------------ how it looks

    /** What the eyes that look at it see of it. */
    private final class Sight {
        private final Vector3f foot;
        private final boolean own;
        private final float level;
        private final float alpha;
        /** Nothing of it is under this height yet. */
        private final float low;
        private final float apart;
        private final Vector3f look = new Vector3f();
        private final Vector3f up = new Vector3f();
        private final Vector3f side = new Vector3f();
        private final float wide;
        private final float high;

        private Sight(FxBrush fx, float partialTick, boolean own) {
            this.own = own;
            foot = fx.local(cracks == null ? body.getPosition(partialTick) : left);
            float now = age + partialTick;
            level = cracks == null ? Mth.lerp(partialTick, shownBefore, shown) * 1.03f : filled * 0.3f;
            float fall = cracks == null ? 0 : (now - broken) / FALLS;
            alpha = cracks != null ? Mth.clamp(1.6f * (1 - fall), 0, 1) : gone == Integer.MAX_VALUE ? 1 : Mth.clamp(1 - (now - gone) / GOES, 0, 1);
            low = cracks == null ? 1 - Veil.smooth(0, COMES, now) : 0;
            apart = 1 - (1 - Mth.clamp(fall, 0, 1)) * (1 - Mth.clamp(fall, 0, 1));
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            look.set(camera.getLookVector());
            up.set(camera.getUpVector());
            side.set(camera.getLeftVector());
            Matrix4f projection = RenderSystem.getProjectionMatrix();
            wide = projection.m00();
            high = projection.m11();
        }

        /** Through the eyes of who is in it, nothing is in the middle of the screen. */
        private float clear(Vector3f p) {
            float ahead = p.dot(look);
            return !own ? 1 : ahead < 0.05f ? 0 : Veil.smooth(0.62f, 1.02f, (float) Math.hypot(p.dot(side) / ahead * wide, p.dot(up) / ahead * high * 0.93f));
        }

        /** Whether what is carved there is lit, 0 to 1. */
        private float lit(Vector3f p, float height) {
            float ahead = Math.max(0.05f, p.dot(look));
            float at = own ? (p.dot(up) / ahead * high + 0.9f) / 1.8f : height / 0.95f;
            return level <= 0 ? 0 : Veil.smooth(-0.03f, 0.03f, level - at);
        }
    }

    private boolean isOwn() {
        Minecraft minecraft = Minecraft.getInstance();
        return body == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        Sight sight = new Sight(fx, partialTick, isOwn());
        if (sight.alpha <= 0 || body.isInvisible()) {
            return;
        }
        Veil veil = new Veil(fx.pose(), fx.buffers());
        if (cracks == null) {
            surface(veil, sight);
        } else {
            broken(veil, sight);
        }
        boolean far = sight.foot.length() > FAR;
        for (int i = 0; i < BellShape.CARVINGS.size(); i++) {
            Carving line = BellShape.CARVINGS.get(i);
            if (!far || line.width() > FINE) {
                carving(veil, sight, line, cracks == null ? null : plates[i]);
            }
        }
        for (Hit hit : hits) {
            ripple(veil, sight, hit, age + partialTick - hit.at);
        }
        if (!sight.own && cracks == null && sight.low < 0.9f) {
            ring(veil, sight);
        }
    }

    private int skin(Sight sight, Vector3f p, Vector3f normal, float height) {
        float edge = 1 - Math.abs(normal.dot(p) / Math.max(0.01f, p.length()));
        float strength = sight.own ? 0.10f * sight.clear(p) : 0.055f + 0.42f * edge * edge * edge + 0.05f * sight.lit(p, height);
        float grown = sight.low <= 0 ? 1 : Veil.smooth(sight.low - 0.001f, sight.low + 0.10f, height);
        return Veil.paint(Veil.mix(BRONZE, IVORY, 0.12f + 0.35f * edge), strength * sight.alpha * grown);
    }

    private void surface(Veil veil, Sight sight) {
        Vector3f[] below = null;
        int[] paintsBelow = null;
        for (int j = 0; j <= HIGH; j++) {
            Vector3f[] row = new Vector3f[AROUND + 1];
            int[] paints = new int[AROUND + 1];
            float height = (float) j / HIGH;
            for (int i = 0; i <= AROUND; i++) {
                row[i] = new Vector3f(Surface.POINTS[j][i]).add(sight.foot);
                paints[i] = skin(sight, row[i], Surface.NORMALS[j][i], height);
            }
            for (int i = 0; below != null && i < AROUND; i++) {
                veil.quad(below[i], paintsBelow[i], below[i + 1], paintsBelow[i + 1], row[i + 1], paints[i + 1], row[i], paints[i]);
            }
            below = row;
            paintsBelow = paints;
        }
    }

    /** The points of the whole surface, the same for all the bells. */
    private static final class Surface {
        private static final Vector3f[][] POINTS = new Vector3f[HIGH + 1][AROUND + 1];
        private static final Vector3f[][] NORMALS = new Vector3f[HIGH + 1][AROUND + 1];

        static {
            for (int j = 0; j <= HIGH; j++) {
                for (int i = 0; i <= AROUND; i++) {
                    POINTS[j][i] = BellShape.at(Mth.TWO_PI * i / AROUND, (float) j / HIGH);
                    NORMALS[j][i] = BellShape.normal(Mth.TWO_PI * i / AROUND, (float) j / HIGH);
                }
            }
        }
    }

    private void broken(Veil veil, Sight sight) {
        for (BellCracks.Plate plate : cracks.plates()) {
            Vector3f off = off(sight, plate);
            Vector3f middle = BellShape.at(plate.middle().x, plate.middle().y).add(off).add(sight.foot);
            int inside = skin(sight, middle, BellShape.normal(plate.middle().x, plate.middle().y), plate.middle().y);
            int points = plate.edge().size();
            Vector3f[] edge = new Vector3f[points + 1];
            Vector3f[] normals = new Vector3f[points + 1];
            int[] paints = new int[points + 1];
            float shine = Math.min(1, 0.3f + off.length() * 4) * sight.alpha;
            for (int i = 0; i <= points; i++) {
                Vector2f at = plate.edge().get(i % points);
                normals[i] = BellShape.normal(at.x, at.y);
                edge[i] = BellShape.at(at.x, at.y).add(off).add(sight.foot);
                paints[i] = Veil.paint(IVORY, (normals[i].dot(edge[i]) < 0 ? 1 : 0.3f) * shine * sight.clear(edge[i]));
            }
            for (int i = 0; i < points; i++) {
                veil.quad(middle, inside, edge[i], skin(sight, edge[i], normals[i], plate.edge().get(i).y), edge[i + 1],
                        skin(sight, edge[i + 1], normals[i + 1], plate.edge().get((i + 1) % points).y), middle, inside);
            }
            veil.lying(edge, normals, 0.0085f, paints);
        }
    }

    private Vector3f off(Sight sight, BellCracks.Plate plate) {
        return new Vector3f(plate.off()).mul(sight.apart * 1.3f).sub(0, 0.5f * sight.apart * sight.apart, 0);
    }

    /** @param on the plate of each of its points, if the bell is broken */
    private void carving(Veil veil, Sight sight, Carving line, @Nullable int[] on) {
        int from = 0;
        int count = line.points().length;
        while (from < count) {
            int to = from + 1;
            while (on != null && to < count && on[to] == on[from]) {
                to++;
            }
            to = on == null ? count : to;
            if (to - from > 1) {
                run(veil, sight, line, from, to, on == null ? null : off(sight, cracks.plates().get(on[from])));
            }
            from = to;
        }
    }

    private void run(Veil veil, Sight sight, Carving line, int from, int to, @Nullable Vector3f off) {
        Vector3f[] points = new Vector3f[to - from];
        Vector3f[] normals = new Vector3f[to - from];
        int[] paints = new int[to - from];
        int[] halo = new int[to - from];
        boolean seen = false;
        boolean glows = false;
        for (int i = from; i < to; i++) {
            float height = line.places()[i].y;
            Vector3f p = new Vector3f(line.points()[i]).add(sight.foot);
            if (off != null) {
                p.add(off);
            }
            float lit = sight.lit(p, height);
            float strength = (0.62f + 0.38f * lit) * (sight.own || line.normals()[i].dot(p) < 0 ? 1 : 0.30f) * (off == null ? 1 : 0.75f) * sight.alpha * sight.clear(p)
                    * (sight.low <= 0 ? 1 : Veil.smooth(sight.low, sight.low + 0.05f, height));
            points[i - from] = p;
            normals[i - from] = line.normals()[i];
            paints[i - from] = Veil.paint(Veil.mix(DULL, IVORY, lit), strength);
            halo[i - from] = Veil.paint(IVORY, 0.15f * lit * strength);
            seen |= strength > 0.01f;
            glows |= lit * strength > 0.05f;
        }
        float width = line.width() * (sight.own ? OWN_WIDTH : 1);
        if (glows && line.width() > FINE) {
            veil.lying(points, normals, width * 3.4f, halo);
        }
        if (seen) {
            veil.lying(points, normals, width, paints);
        }
    }

    private void ripple(Veil veil, Sight sight, Hit hit, float since) {
        float spread = Mth.clamp(since / RIPPLE, 0, 1);
        float size = (sight.own ? 0.5f : 1) * (0.35f + 0.65f * (1 - (1 - spread) * (1 - spread)));
        float[][] rings = {{0.13f, 0.016f, 1}, {0.27f, 0.010f, 0.75f}, {0.43f, 0.006f, 0.5f}};
        for (float[] ring : rings) {
            Vector3f[] points = new Vector3f[41];
            Vector3f[] normals = new Vector3f[41];
            int[] paints = new int[41];
            for (int i = 0; i <= 40; i++) {
                float turn = Mth.TWO_PI * i / 40;
                float angle = hit.angle + (sight.own ? 0.35f : 0) + ring[0] * size * Mth.cos(turn) / BellShape.radius(hit.height);
                float height = hit.height + ring[0] * size * Mth.sin(turn) / BellShape.TALL;
                normals[i] = BellShape.normal(angle, height);
                points[i] = BellShape.at(angle, height).fma(0.012f, normals[i]).add(sight.foot);
                paints[i] = Veil.paint(IVORY, ring[2] * (1 - spread) * sight.alpha);
            }
            veil.lying(points, normals, ring[1], paints);
        }
    }

    private void ring(Veil veil, Sight sight) {
        Vector3f[] points = new Vector3f[17];
        int[] wide = new int[17];
        int[] thin = new int[17];
        float lit = Veil.smooth(0.93f, 1, sight.level);
        for (int i = 0; i <= 16; i++) {
            float turn = Mth.PI * i / 16;
            points[i] = new Vector3f(RING_WIDE * Mth.cos(turn), BellShape.TALL + 0.02f + RING_HIGH * Mth.sin(turn), 0).add(sight.foot);
            wide[i] = Veil.paint(BRONZE, 0.35f * sight.alpha);
            thin[i] = Veil.paint(Veil.mix(DULL, IVORY, lit), 0.9f * sight.alpha);
        }
        veil.line(points, 0.055f, wide);
        veil.line(points, 0.020f, thin);
    }
}
