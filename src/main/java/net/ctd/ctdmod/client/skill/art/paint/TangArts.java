package net.ctd.ctdmod.client.skill.art.paint;

import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.shape.NeedleRingShape;
import net.ctd.ctdmod.skill.art.shape.NestShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static net.ctd.ctdmod.client.skill.art.ArtLight.*;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.*;

/** The Tang: needles, threads, poison and hidden things, green and violet. */
public final class TangArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "needle_fan", new NeedleFan(),
            "nest_wakes", new Nest(),
            "flower_rain", new ClosingRing());
    /** Those that only the head of the clan has. */
    public static final Map<String, ArtPainter> TRIALS = TangTrials.LOOKS;
    /** The greatest of them, that only the head of the clan knows. */
    public static final Map<String, ArtPainter> WONDERS = TangWonders.LOOKS;

    private TangArts() {
    }

    /** Five sprays of needles; the poison hangs behind them. */
    private static final class NeedleFan implements ArtPainter {
        private static final int EACH = 5;
        private static final float FAST = 3.2f;
        private static final float LONG = 0.9f;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                float since = time - mark.at();
                float shown = since < 0 ? 0 : 1 - ramp(since, 6, 8);
                if (shown < 0.01f) {
                    continue;
                }
                Vec3 side = aside(mark.way());
                for (int i = 0; i < EACH; i++) {
                    float reach = Math.min(mark.length(), FAST * since - 0.7f * i);
                    if (reach > 0) {
                        Vec3 from = up(mark.place(), 1.1 + 0.16 * Mth.sin(i * 2.7f)).add(side.scale(0.28 * (i - 2)));
                        Vec3 head = from.add(mark.way().scale(reach));
                        TangIron.needle(light, head, mark.way(), LONG, scene.deep(), shown);
                        TangIron.wake(light, head, mark.way(), Math.min(reach, 3), i % 2 == 0 ? scene.deep() : scene.bright(), reach < mark.length() ? shown : 0.3f * shown, i);
                    }
                }
                float reach = Math.min(mark.length(), FAST * since);
                light.lying(Light.VEIL, mark.place(), mark.way(), reach, 0.7f, 1.0f, scene.deep(), 0.4f * shown, 2);
                for (int i = 1; i < reach / 2; i++) {
                    light.facing(Light.SMOKE, up(mark.place().add(mark.way().scale(2 * i)), 1), 0.8f + 0.05f * since, i, scene.deep(), 0.5f * shown, i + mark.index());
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            soundAt(scene, time, SoundEvents.CROSSBOW_SHOOT, 1.2f, 1.5f);
            soundAt(scene, time, SoundEvents.SPIDER_STEP, 1.5f, 1.4f);
        }
    }

    /** Stakes shoot out of the ground, and threads whip from one to the next. */
    private static final class Nest implements ArtPainter {
        private static final float SNAPS = 9;
        /** Ticks a thread takes to go from one stake to the other. */
        private static final float SHOOTS = 3;
        private static final float STAKE = 1.9f;
        private static final float THICK = 0.11f;
        private static final float LEANS = 0.28f;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        private static boolean isThread(Mark mark) {
            return mark.index() >= NestShape.THREADS;
        }

        /** Where a thread is tied. */
        private static float high(ArtScene scene) {
            return scene.marks().getFirst().length();
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            if (scene.isVague(scene.marks().getFirst())) {
                return;
            }
            float high = high(scene);
            Mark first = scene.marks().getFirst();
            for (Mark mark : scene.marks()) {
                if (isThread(mark)) {
                    thread(scene, light, mark, high, time);
                } else {
                    float out = ramp(time, mark.from() + mark.index() % 3, 5);
                    float shown = out * (1 - ramp(time, mark.until() - 8, 8));
                    TangIron.stake(light, mark.place(), mark.way().scale(LEANS), STAKE, THICK, out, scene.deep(), shown);
                    light.ground(Light.GROUND, mark.place(), 0.9f, mark.index(), scene.deep(), 0.7f * shown, mark.index());
                }
            }
            Vec3 middle = first.place().subtract(first.way().scale(first.place().distanceTo(scene.marks().get(3).place()) / 2));
            TangIron.mist(light, middle, 5, 9, scene.deep(), time, 0.45f * during(time, first.at(), first.until(), 12));
        }

        private static void thread(ArtScene scene, ArtLight light, Mark mark, float high, float time) {
            Vec3 to = mark.place().add(mark.way().scale(mark.length()));
            float told = ramp(time, mark.from(), 5) * (1 - ramp(time, mark.at(), 2));
            light.line(Light.CUT, up(mark.place(), 0.07), up(to, 0.07), 0.10f, scene.bright(), 0.85f * told, mark.index());
            Vec3 from = up(mark.place(), high);
            Vec3 end = up(to, high);
            if (time >= mark.at() && time < mark.until()) {
                float gone = Math.min(1, (time - mark.at()) / SHOOTS);
                TangIron.thread(light, from, from.lerp(end, gone), scene.deep(), 0.05f * (1 - ramp(time, mark.at(), 14)) + 0.012f, time, 1, mark.index());
                // its shadow of poison: from above too, one sees where it is
                light.line(Light.CUT, up(mark.place(), 0.07), up(mark.place().lerp(to, gone), 0.07), 0.16f, scene.deep(), 0.55f, mark.index());
                for (int i = 0; i < 4; i++) {
                    Vec3 drop = from.lerp(end, Mth.frac(0.13f + i * 0.26f + 0.004f * time));
                    float falls = Mth.frac(time * 0.05f + i * 0.37f + mark.index() * 0.21f);
                    light.facing(Light.STAR, up(drop, -falls * falls * high), 0.16f, 0, scene.deep(), 0.9f * (1 - falls), i);
                }
            }
            TangIron.snapped(light, from, end, scene.deep(), time - mark.until(), SNAPS, mark.index());
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark)) {
                    continue;
                }
                if (isThread(mark) && time == mark.at()) {
                    scene.sound(mark.place(), SoundEvents.TRIPWIRE_CLICK_ON, 2, 1.1f + 0.08f * (mark.index() - NestShape.THREADS));
                    scene.sound(mark.place(), SoundEvents.CROSSBOW_LOADING_END.value(), 1.4f, 1.6f);
                } else if (!isThread(mark) && time == mark.from() + mark.index() % 3) {
                    scene.sound(mark.place(), SoundEvents.TRIDENT_HIT_GROUND, 1.6f, 0.7f);
                    scene.quake(mark.place(), 0.7f);
                }
            }
        }

        @Override
        public void lost(ArtScene scene, int part) {
            snap(scene, scene.marks().stream().filter(mark -> mark.index() == NestShape.THREADS + part).findFirst().orElseThrow(), high(scene));
        }
    }

    /** What flies from a thread that a blade has just cut. */
    static void snap(ArtScene scene, Mark thread, float high) {
        for (float far = 0; far < thread.length(); far += 0.6f) {
            scene.petals().fling(up(thread.place().add(thread.way().scale(far)), high), Vec3.ZERO, 0.12);
        }
        Vec3 middle = thread.place().add(thread.way().scale(thread.length() / 2));
        scene.sound(middle, SoundEvents.SHEEP_SHEAR, 1.6f, 1.5f);
        scene.sound(middle, SoundEvents.TRIPWIRE_DETACH, 1.6f, 1.4f);
    }

    /** A flower as large as a house opens in the night; all it hides comes down in a ring around someone, and closes. */
    private static final class ClosingRing implements ArtPainter {
        private static final float SKY = 9.5f;
        private static final float FLOWER = 5;
        /** Between two needles of a row, in blocks, when the ring is still wide. */
        private static final float APART = 0.85f;
        private static final float[] ROWS = {0.55f, 1.35f, 2.2f};
        private static final float LONG = 1.25f;
        /** Ticks they take to come down from the flower. */
        private static final float FALLS = 9;
        private static final int PARTS = 48;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.55f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark ring = scene.marks().get(0);
            Mark end = scene.marks().get(1);
            if (scene.isVague(ring)) {
                return;
            }
            float open = ramp(time, ring.from(), 9);
            float shown = open * (1 - ramp(time, end.at() + 2, 10));
            Vec3 heart = up(ring.place(), SKY);
            TangIron.flower(light, heart, new Vec3(0, -1, 0), FLOWER * (0.4f + 0.6f * open), open, 0.012f * time, scene.bright(), scene.deep(), shown);
            float radius = time < ring.at() ? ring.size() : NeedleRingShape.radius(ring.size(), (int) ring.length(), time - ring.at());
            contour(scene, light, ring, end.length() / 2, radius, ramp(time, ring.from(), 4) * (1 - ramp(time, end.at(), 3)));
            int count = Math.round(Mth.TWO_PI * ring.size() / APART);
            float down = ramp(time, ring.at() - FALLS, FALLS);
            float there = ramp(time, ring.at() - FALLS, 3) * (1 - ramp(time, end.at() + 1, 5));
            for (int i = 0; i < count && there > 0.01f; i++) {
                double angle = Mth.TWO_PI * i / count;
                Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                if (out.dot(ring.way()) > 0 && Math.abs(out.x * ring.way().z - out.z * ring.way().x) * radius < end.length() / 2) {
                    continue;                                       // the way out
                }
                for (int row = 0; row < ROWS.length; row++) {
                    if ((i + row) % 2 == 0) {
                        Vec3 on = up(ring.place().add(out.scale(Math.max(0.15, radius))), ROWS[row] + 0.06 * Mth.sin(time * 0.6f + i));
                        Vec3 from = heart.add(out.scale(0.5 * FLOWER));
                        Vec3 way = out.reverse().lerp(new Vec3(0, -1, 0), 1 - down).normalize();
                        Vec3 head = from.lerp(on, down);
                        int glow = i % 3 == 0 ? scene.bright() : scene.deep();
                        TangIron.needle(light, head, way, LONG, glow, there);
                        float fast = down < 1 ? 1 : ramp(time, ring.at(), 4);
                        TangIron.wake(light, head, way, down < 1 ? 2.4f : 1.9f, glow, 0.75f * fast * there * (time < end.at() ? 1 : 0), i);
                    }
                }
            }
            burst(scene, light, ring.place(), end.size() * 1.6f, time - end.at(), 5);
            if (time > end.at()) {                                  // all of them met: they leave upwards as one sheaf
                float since = time - end.at();
                for (int i = 0; i < 14; i++) {
                    Vec3 out = new Vec3(Mth.cos(i * 2.4f) * 0.35, 1, Mth.sin(i * 2.4f) * 0.35).normalize();
                    TangIron.wake(light, ring.place().add(out.scale(1.4 * since)), out, 2.5f, i % 2 == 0 ? scene.deep() : scene.bright(), fade(since, 0, 8), i);
                }
            }
        }

        /** One line: the ring, and where it opens. */
        private static void contour(ArtScene scene, ArtLight light, Mark ring, float half, float radius, float shown) {
            if (radius <= half) {
                return;
            }
            float opens = (float) Math.toDegrees(Math.asin(half / radius));
            Vec3[] line = TangIron.arc(up(ring.place(), 0.08), ring.way().reverse(), radius, 180 - opens, PARTS);
            light.path(Light.CUT, line, 0.24f, scene.deep(), 0.8f * shown, false, 1);
            light.path(Light.CUT, line, 0.08f, scene.bright(), shown, false, 2);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark ring = scene.marks().get(0);
            Mark end = scene.marks().get(1);
            if (time == ring.from() + 1) {
                scene.sound(ring.place(), SoundEvents.CHORUS_FLOWER_GROW, 4, 0.5f);
                scene.sound(ring.place(), SoundEvents.AMETHYST_BLOCK_RESONATE, 4, 0.6f);
            }
            if (time > ring.from() && time < end.at() && time % 2 == 0) {
                scene.petals().fling(up(ring.place(), SKY).add((scene.petals().draw() - 0.5) * 2 * FLOWER, -1, (scene.petals().draw() - 0.5) * 2 * FLOWER), new Vec3(0, -0.10, 0), 0.05);
            }
            if (time == ring.at()) {
                scene.sound(ring.place(), SoundEvents.TRIDENT_RETURN, 4, 0.8f);
            }
            if (time > ring.at() && time < end.at() && time % 4 == 0) {
                scene.sound(ring.place(), SoundEvents.AMETHYST_CLUSTER_STEP, 3, 0.7f + 0.9f * (time - ring.at()) / ring.length());
            }
            if (time == end.at()) {
                scene.quake(ring.place(), end.size());
                scene.tremble(0.6f);
                scatter(scene, ring.place(), end.size(), 30, 0.35);
                scene.sound(ring.place(), SoundEvents.TRIDENT_THUNDER.value(), 1.5f, 1.6f);
                scene.sound(ring.place(), SoundEvents.AMETHYST_CLUSTER_BREAK, 3, 0.8f);
            }
        }
    }
}
