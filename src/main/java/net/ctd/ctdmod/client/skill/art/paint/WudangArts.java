package net.ctd.ctdmod.client.skill.art.paint;

import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.InkBrush;
import net.ctd.ctdmod.skill.art.score.Halves;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Track;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.InkTouches.BLACK;
import static net.ctd.ctdmod.client.skill.art.paint.InkTouches.WHITE;
import static net.ctd.ctdmod.client.skill.art.paint.InkTouches.claws;
import static net.ctd.ctdmod.client.skill.art.paint.InkTouches.ribbon;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.aside;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

/** The arts of Wudang: two inks, and nothing that goes straight. */
public final class WudangArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "ink_thread", new InkThread(),
            "endless_circle", new EndlessCircle(),
            "two_principles", new TwoPrinciples());
    /** Those of their head. */
    public static final Map<String, ArtPainter> TRIALS = WudangTrials.LOOKS;

    private WudangArts() {
    }

    // ------------------------------------------------------------------

    /** A thread that whips out of the hand, winds round what it reaches, and is drawn back. */
    private static final class InkThread implements ArtPainter {
        private static final double HAND = 1.25;
        private static final int POINTS = 30;
        private static final int COIL = 26;
        private static final float COILS = 14;
        private static final float WIDE = 0.95f;
        private static final int BACK = 9;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            InkBrush ink = light.ink();
            for (int i = 0; i < scene.tracks().size(); i++) {
                Track track = scene.tracks().get(i);
                Mark mark = scene.marks().get(i);
                if (scene.isVague(mark) || time < mark.from()) {
                    continue;
                }
                told(ink, mark, time);
                float shown = ramp(time, track.from(), 1) * (1 - ramp(time, track.until() + 5 + BACK - 3, 4));
                if (time < track.from() || shown < 0.01f) {
                    continue;
                }
                float home = ramp(time, track.until() + 5, BACK);
                Vec3 hand = up(scene.author(), HAND).add(mark.way().scale(0.7));
                Vec3 tip = up(track.at(time), HAND).lerp(hand, home * 0.85f);
                thread(ink, hand, tip, mark.way(), time, BLACK, 0.52f, 0, shown, i);
                thread(ink, hand, tip, mark.way(), time, WHITE, 0.20f, Mth.PI, shown, i + 7);
                float winds = ramp(time, track.until() - 3, 5) * (1 - home);
                coil(ink, tip, time, winds, shown, i);
                float since = time - track.until();
                if (since >= 0 && since < 9) {
                    ink.splash(tip, 3.4f, BLACK, since / 9, 1, i * 3 + 1);
                }
            }
        }

        /** Where it will go: a dry stroke on the ground, that fills from the hand. */
        private static void told(InkBrush ink, Mark mark, float time) {
            float come = Mth.clamp((time - mark.from()) / Math.max(1, mark.at() - mark.from()), 0, 1);
            float shown = ramp(time, mark.from(), 3) * (1 - ramp(time, mark.at() + 2, 5));
            Vec3 side = aside(mark.way()).scale(mark.size());
            Vec3[] left = new Vec3[9];
            Vec3[] right = new Vec3[9];
            for (int k = 0; k < 9; k++) {
                Vec3 on = up(mark.place(), 0.05).add(mark.way().scale(mark.length() * come * k / 8));
                left[k] = on.subtract(side);
                right[k] = on.add(side);
            }
            ink.sheet(left, right, BLACK, 0.35f * (1 - come), 0.75f * shown, mark.index() + 3);
        }

        private static void thread(InkBrush ink, Vec3 hand, Vec3 tip, Vec3 way, float time, float tone, float half, float phase, float shown, int seed) {
            Vec3[] points = new Vec3[POINTS];
            Vec3 side = aside(way);
            double far = tip.subtract(hand).length();
            for (int k = 0; k < POINTS; k++) {
                float on = (float) k / (POINTS - 1);
                float loose = 0.75f * Mth.sin(on * Mth.PI) * (float) Math.min(1, far / 5);
                float turn = (float) (on * far * 0.75) - time * 0.75f + phase;
                points[k] = hand.lerp(tip, on).add(side.scale(loose * Mth.cos(turn))).add(0, loose * 0.7 * Mth.sin(turn), 0);
            }
            ink.stroke(points, on -> half * (0.45f + 0.9f * on), tone, 0.02f, shown, seed);
        }

        private static void coil(InkBrush ink, Vec3 at, float time, float winds, float shown, int seed) {
            if (winds < 0.02f) {
                return;
            }
            for (int tone = 0; tone < 2; tone++) {
                Vec3[] points = new Vec3[COIL];
                for (int k = 0; k < COIL; k++) {
                    float on = (float) k / (COIL - 1);
                    float angle = on * COILS * winds - time * 0.5f + tone * Mth.PI;
                    points[k] = at.add(Mth.cos(angle) * WIDE, (on - 0.5) * 1.7, Mth.sin(angle) * WIDE);
                }
                float half = tone == 0 ? 0.32f : 0.15f;
                ink.stroke(points, on -> half, tone, 0, shown * winds, seed + tone);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Track track : scene.tracks()) {
                if (time == track.from()) {
                    scene.sound(track.at(time), SoundEvents.TRIDENT_THROW.value(), 1.6f, 0.7f + 0.1f * track.index());
                    scene.sound(track.at(time), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.6f, 1.4f);
                }
                if (time == track.until()) {
                    scene.sound(track.at(time), SoundEvents.LEASH_KNOT_PLACE, 2, 0.5f);
                    scene.sound(track.at(time), SoundEvents.TRIDENT_RETURN, 1.4f, 0.7f);
                }
            }
        }
    }

    // ------------------------------------------------------------------

    /** Water that turns, ribbons of ink that turn with it and higher and higher, until all of it opens. */
    private static final class EndlessCircle implements ArtPainter {
        private static final int OPENS = 9;
        private static final int RIBBONS = 4;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.25f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            InkBrush ink = light.ink();
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark) || time < mark.from()) {
                    continue;
                }
                float ends = mark.at() + mark.length();
                float open = ramp(time, mark.from(), OPENS);
                float shown = ramp(time, mark.from(), 3) * (1 - ramp(time, ends + 1, 7));
                float turning = ramp(time, mark.at() - 2, 6);
                ink.swirl(mark.place(), mark.size() * open, 0.25f + 0.35f * turning, 0.10f, shown);
                for (int i = 0; i < RIBBONS; i++) {
                    float high = 0.35f + 0.75f * i;
                    float far = mark.size() * (0.97f - 0.17f * i);
                    float from = -time * (0.24f + 0.05f * i) + i * 2.2f;
                    ribbon(ink, up(mark.place(), high), far, from, 3.6f, 0.5f, i % 2, i % 2 == 0 ? 0.42f : 0.26f, turning * (1 - ramp(time, ends, 4)), i + 2);
                }
                for (int i = 0; i < 10; i++) {
                    float angle = -time * 0.3f + i * 2.4f;
                    float far = mark.size() * (0.35f + 0.6f * Mth.frac(i * 0.618f));
                    ink.drop(mark.place().add(Mth.cos(angle) * far, 0.4 + 2.2 * Mth.frac(i * 0.37f) + 0.2 * Mth.sin(time * 0.2f + i), Mth.sin(angle) * far), new Vec3(Mth.sin(angle), 0.15, -Mth.cos(angle)).scale(0.6), 0.07f + 0.07f * Mth.frac(i * 0.77f), i % 2,
                            turning * (1 - ramp(time, ends, 3)), i);
                }
                float since = time - ends;
                if (since >= 0 && since < 14) {
                    ink.surge(mark.place(), 0.8f + mark.size() * 1.15f * ramp(since, 0, 9), 0.9f, 2.6f * Mth.sin(Mth.PI * Math.min(1, 0.15f + since / 14)), BLACK, 1 - ramp(since, 9, 5), 4);
                    ink.jet(mark.place(), 1.6f, 7, BLACK, since / 14, 1, 3);
                    ink.splash(up(mark.place(), 1.2), mark.size() * 0.8f, WHITE, since / 14, 1, 6);
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from() + 1) {
                    scene.sound(mark.place(), SoundEvents.AMBIENT_UNDERWATER_ENTER, 2, 0.7f);
                }
                if (time == mark.at() + (int) mark.length()) {
                    scene.tremble(0.6f);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, 0.6f);
                    scene.sound(mark.place(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, 0.5f);
                } else if (time > mark.at() && time < mark.at() + mark.length() && (time - mark.at()) % 14 == 0) {
                    scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 1, 0.5f + 0.004f * time);
                }
            }
        }
    }

    // ------------------------------------------------------------------

    /** Black and white. The one that boils bursts out of the ground, then it is the turn of the other one. */
    private static final class TwoPrinciples implements ArtPainter {
        private static final int CLAWS = 34;
        private static final float HIGH = 4;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.3f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            InkBrush ink = light.ink();
            if (scene.marks().isEmpty() || scene.isVague(scene.marks().getFirst())) {
                return;
            }
            Mark first = scene.marks().getFirst();
            Mark last = scene.marks().getLast();
            float shown = ramp(time, first.from(), 5) * (1 - ramp(time, last.at() + 6, 8));
            float turn = (float) Halves.along(first.way());
            float[] comes = new float[2];
            for (Mark mark : scene.marks()) {
                float come = (time - mark.from()) / Math.max(1, mark.at() - mark.from());
                if (come >= 0 && time <= mark.at() + 3) {
                    int which = (int) mark.length();
                    comes[which] = Math.max(comes[which], Math.min(1, 0.05f + come));
                }
            }
            // while one bursts the other one is not told yet: what is safe has to be clear
            float black = comes[0] >= comes[1] ? comes[0] : 0;
            float white = comes[1] > comes[0] ? comes[1] : 0;
            ink.halves(first.place(), first.size() * (0.4f + 0.6f * ramp(time, first.from(), 6)), turn, black, white, shown);
            for (Mark mark : scene.marks()) {
                float since = time - mark.at();
                boolean isWhite = mark.length() > 0;
                claws(ink, mark.place(), mark.size() * 0.95f, CLAWS, HIGH, isWhite ? WHITE : BLACK, since / 14, mark.index() * 31,
                        at -> Halves.isWhite(mark.place(), mark.size(), turn, at) == isWhite);
                if (since >= 0 && since < 12) {
                    ink.ripples(up(mark.place(), 0.03), mark.size() * 1.25f, since / 12, 0.9f);
                }
            }
            // both turn above their author
            Vec3 heart = up(scene.author(), 3.1 + 0.15 * Mth.sin(time * 0.15f));
            Vec3 eye = light.eye().subtract(heart);
            if (eye.horizontalDistanceSqr() > 1) {
                Vec3 right = new Vec3(eye.z, 0, -eye.x).normalize();
                Vec3 high = eye.normalize().cross(right);
                float spun = time * (0.12f + 0.004f * time);
                Vec3 u = right.scale(Mth.cos(spun)).add(high.scale(Mth.sin(spun))).scale(0.75f * shown);
                Vec3 v = high.scale(Mth.cos(spun)).subtract(right.scale(Mth.sin(spun))).scale(0.75f * shown);
                ink.halves(heart, u, v, shown);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from() + 1) {
                    scene.sound(mark.place(), SoundEvents.AMETHYST_BLOCK_RESONATE, 2.5f, mark.length() > 0 ? 1.3f : 0.6f);
                }
                if (time == mark.at()) {
                    scene.tremble(0.55f);
                    scene.quake(mark.place().add(mark.way().scale(mark.length() > 0 ? 3 : -3)), 3);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, mark.length() > 0 ? 1.0f : 0.6f);
                    scene.sound(mark.place(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, 0.6f);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 1, 0.8f);
                }
            }
        }
    }
}
