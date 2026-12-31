package net.ctd.ctdmod.client.skill.art.paint;

import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.InkBrush;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Squares;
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
import static net.ctd.ctdmod.client.skill.art.paint.InkTouches.fountains;
import static net.ctd.ctdmod.client.skill.art.paint.InkTouches.ribbon;
import static net.ctd.ctdmod.client.skill.art.paint.InkTouches.swept;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

/** What only the master of the two inks does. */
final class WudangTrials {
    static final Map<String, ArtPainter> LOOKS = Map.of(
            "force_returned", new ForceReturned(),
            "whirlpool", new Whirlpool(),
            "return_to_summit", new Summit(),
            "lake_turns", new LakeTurns(),
            "ink_jets", new Jets(),
            "ink_opens", new Opens());

    private WudangTrials() {
    }

    /** A wave that runs over the ground, and what it leaves on the water. */
    private static void runs(InkBrush ink, Mark mark, float time, float high) {
        float since = time - mark.at();
        float lasts = mark.until() - mark.at();
        if (since < 0 || since > lasts + 6) {
            return;
        }
        float far = Math.min(mark.size(), 0.6f + since * mark.length());
        float left = 1 - ramp(since, lasts, 6);
        ink.ripples(mark.place(), mark.size() * 1.15f, Math.min(1, since / (lasts + 6)), 1);
        ink.surge(mark.place(), far, 0.6f * high, high * Mth.sqrt(Math.min(1, since / 3)) * (0.3f + 0.7f * left), BLACK, left, 5);
        ink.surge(mark.place(), Math.max(0.3f, far - 1.5f), 0.4f * high, 0.6f * high * left, WHITE, 0.9f * left, 9);
    }

    // ------------------------------------------------------------------

    /** Everything goes to him, and nothing comes out; then it all does. Its first part is what he holds, any other one is the wave. */
    private static final class ForceReturned implements ArtPainter {
        private static final float SIZE = 3.4f;
        private static final int THREADS = 7;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.25f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            InkBrush ink = light.ink();
            for (Mark mark : scene.marks()) {
                if (mark.length() > 0) {
                    runs(ink, mark, time, 1.3f + 0.10f * mark.size());
                    continue;
                }
                float shown = ramp(time, 0, 5) * (1 - ramp(time, mark.until(), 4));
                Vec3 feet = scene.author();
                float turn = -time * 0.09f;
                ink.circle(feet, SIZE, -turn, ramp(time, 0, mark.at() + 3), 0.22f, BLACK, shown, 5);
                ink.halves(feet, SIZE * 0.58f * ramp(time, 0, 6), turn, 0, 0, shown);
                for (int i = 0; i < THREADS; i++) {                  // drawn in from all around, in curves
                    float way = Mth.frac(time * 0.045f + i / (float) THREADS);
                    ribbon(ink, up(feet, 0.4 + 0.28 * i), 0.7f + 4.6f * (1 - way), -time * 0.22f + i * 2.4f, 1.6f, 0.2f, i % 2, 0.20f, shown * Mth.sin(way * Mth.PI), i);
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (mark.length() > 0 && time == mark.at()) {
                    scene.tremble(0.9f);
                    scene.quake(mark.place(), 4);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 3, 0.5f);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 2, 0.6f);
                } else if (mark.length() <= 0 && time == 1) {
                    scene.sound(mark.place(), SoundEvents.AMBIENT_UNDERWATER_ENTER, 3, 0.5f);
                    scene.sound(mark.place(), SoundEvents.BEACON_ACTIVATE, 1.5f, 0.6f);
                }
            }
        }
    }

    // ------------------------------------------------------------------

    /** The whole lake turns and goes down in its middle; low rolls of ink go round with it. */
    private static final class Whirlpool implements ArtPainter {
        private static final int ROLL = 14;
        private static final float TAIL = 0.42f;
        private static final double KNEE = 0.45;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.25f * during(time, 0, scene.length(), 16);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            InkBrush ink = light.ink();
            for (Mark mark : scene.marks(0)) {
                float ends = mark.at() + mark.length();
                float shown = ramp(time, mark.from(), 5) * (1 - ramp(time, ends, 10));
                ink.swirl(mark.place(), mark.size() * (0.25f + 0.75f * ramp(time, mark.from(), 14)), 0.35f + 0.45f * ramp(time, mark.at(), 20), 0.13f, shown);
                float turning = ramp(time, mark.at() - 4, 8) * (1 - ramp(time, ends - 3, 6));
                for (int i = 0; i < 5; i++) {                        // what goes down stands up round the middle
                    ribbon(ink, up(mark.place(), 0.5 + 0.9 * i), 2.0f + 0.55f * i, -time * (0.42f - 0.04f * i) + i * 1.9f, 4.2f, 0.3f, i % 2, 0.42f - 0.03f * i, turning, i + 1);
                }
            }
            for (int i = 0; i < scene.tracks().size(); i++) {
                Track track = scene.tracks().get(i);
                Mark mark = scene.marks(1).get(i);
                float told = ramp(time, mark.from(), 5);
                float shown = told * (1 - ramp(time, track.until(), 6));
                if (shown < 0.01f) {
                    continue;
                }
                Vec3 middle = scene.marks(0).getFirst().place();
                roll(ink, middle, track, time, time < track.from() ? 0.4f : 1, shown, i);
            }
        }

        private static void roll(InkBrush ink, Vec3 middle, Track track, float time, float body, float shown, int seed) {
            Vec3 tip = track.at(time).subtract(middle);
            Vec3 before = track.at(Math.max(track.from(), time - 1)).subtract(middle);
            Vec3 after = track.at(Math.max(track.from() + 1, time)).subtract(middle);
            double turns = Math.signum(before.x * after.z - before.z * after.x);
            double angle = Math.atan2(tip.z, tip.x);
            double far = tip.horizontalDistance();
            for (int k = 2; k >= 0; k--) {
                Vec3[] points = new Vec3[ROLL];
                for (int n = 0; n < ROLL; n++) {
                    double on = (double) n / (ROLL - 1);
                    double out = Mth.lerp(on, track.size(), far);
                    double at = angle - turns * (0.10 * k + TAIL * on * on * 0.5);
                    points[n] = middle.add(Math.cos(at) * out, KNEE * (1 - 0.2 * k) + 0.12 * Math.sin(time * 0.6 + n), Math.sin(at) * out);
                }
                float half = (0.62f - 0.14f * k) * body;
                ink.stroke(points, on -> half * (0.7f + 0.3f * on), k == 1 ? WHITE : BLACK, 0.02f, shown * (k == 0 ? 1 : 0.8f), seed * 3 + k);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks(0)) {
                if (time == mark.from() + 1) {
                    scene.sound(mark.place(), SoundEvents.AMBIENT_UNDERWATER_ENTER, 4, 0.5f);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 3, 0.5f);
                    scene.tremble(0.5f);
                } else if (time > mark.at() && time < mark.at() + mark.length() && time % 10 == 0) {
                    scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 2, 0.5f);
                    scene.tremble(0.12f);
                }
            }
        }
    }

    // ------------------------------------------------------------------

    /** Black water closes over everything, but for a white round. */
    private static final class Summit implements ArtPainter {
        private static final int JETS = 12;
        private static final int CLAWS = 26;
        private static final int BEATS = 20;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.4f * during(time, 0, scene.length(), 20);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            InkBrush ink = light.ink();
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark) || scene.tracks().isEmpty()) {
                    continue;
                }
                Track track = scene.tracks().getFirst();
                Vec3 round = track.at(Math.max(time, track.from()));
                float come = Mth.clamp((time - mark.from()) / (mark.at() - mark.from()), 0, 1);
                float shown = ramp(time, mark.from(), 6) * (1 - ramp(time, track.until(), 12));
                // it comes from the shore, and stops at the round when it strikes
                float open = Mth.lerp(come * come * (3 - 2 * come), mark.size() * 1.2f, track.size());
                ink.cover(mark.place(), mark.size() * (come < 1 ? 1.25f : 1), round, open, BLACK, shown);
                ink.cover(round, track.size(), round, 0.02f, WHITE, shown);
                ink.circle(round, track.size() * 1.04f, time * 0.05f, Math.min(1, 0.02f + come * 2), 0.10f, WHITE, shown, 3);
                if (time < mark.at()) {
                    ink.ripples(round, track.size() * 1.5f, Mth.frac(time / BEATS), 0.9f * shown);
                    continue;
                }
                float since = time - mark.at();
                for (int wave = 0; wave < 2; wave++) {
                    float at = since - wave * 9;
                    int turn = Mth.floor(at / 18);
                    if (at >= 0 && time < track.until()) {
                        float size = Math.min(26, mark.size());
                        // a claw bends over the ground: none may reach over the round
                        claws(ink, mark.place(), size, CLAWS, 5, BLACK, Mth.frac(at / 18), turn * 53 + wave * 17, one -> one.subtract(round).horizontalDistance() > track.size() + 5);
                        fountains(ink, mark.place(), size, JETS, 7, BLACK, Mth.frac(at / 18), turn * 29 + wave * 11, one -> one.subtract(round).horizontalDistance() > track.size() + 1);
                    }
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from() + 1) {
                    scene.sound(mark.place(), SoundEvents.BELL_RESONATE, 5, 0.4f);
                    scene.sound(mark.place(), SoundEvents.AMBIENT_UNDERWATER_ENTER, 5, 0.4f);
                } else if (time < mark.at() && time % BEATS == 0) {
                    scene.sound(mark.place(), SoundEvents.AMETHYST_BLOCK_RESONATE, 5, 0.5f + 0.008f * time);
                }
                if (time == mark.at()) {
                    scene.tremble(1);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 5, 0.4f);
                } else if (time > mark.at() && time < mark.until() - 16 && (time - mark.at()) % 9 == 0) {
                    scene.sound(mark.place(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3, 0.5f);
                    scene.tremble(0.25f);
                }
            }
        }
    }

    // ------------------------------------------------------------------

    /** The lake is a board, and the two inks take turns. */
    private static final class LakeTurns implements ArtPainter {
        private static final int CLAWS = 26;
        /** Ticks a great stroke takes to cross the lake, and to dry; how much of a square it covers. */
        private static final float CROSSES = 4;
        private static final float DRIES = 9;
        private static final float WIDE = 0.42f;
        /** When the squares that strike next start to rise, as a share of the time they are told for. */
        private static final float RISES = 0.45f;

        /** Those of one ink touch by their corners: each line of them gets one stroke of a great brush. */
        private static void strokes(InkBrush ink, Mark mark, int many, boolean white, float since) {
            float side = mark.size() / many;
            for (int line = 1 - many; line < many; line++) {
                if (Math.floorMod(line, 2) == 0 != white) {
                    continue;
                }
                // the squares whose places add up to this number: their middles are on one line
                double off = (line + 1) * side / 2;
                double reach = Math.sqrt(Math.max(0, mark.size() * mark.size() - 2 * off * off)) * 0.94 / Mth.SQRT_OF_TWO;
                Vec3 a = mark.place().add(off - reach, 0, off + reach);
                Vec3 b = mark.place().add(off + reach, 0, off - reach);
                boolean back = Math.floorMod(line, 4) < 2;
                swept(ink, back ? b : a, back ? a : b, side * WIDE, 0.7f, white ? WHITE : BLACK, Mth.clamp(since / CROSSES, 0, 1), Mth.clamp((since - CROSSES) / DRIES, 0, 1), line + many);
            }
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.15f * during(time, 0, scene.length(), 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            InkBrush ink = light.ink();
            if (scene.marks().isEmpty() || scene.isVague(scene.marks().getFirst())) {
                return;
            }
            Mark last = scene.marks().getLast();
            Mark next = scene.marks().stream().filter(mark -> time < mark.at()).findFirst().orElse(last);
            float come = Mth.clamp((time - next.from()) / (next.at() - next.from()), 0, 1);
            float boiling = next.index() == 0 ? 0 : 1 - ramp(time, next.from(), 6);
            int many = Math.round(Math.abs(next.length()));
            float shown = ramp(time, 0, 6) * (1 - ramp(time, last.at() + 4, 8));
            ink.squares(next.place(), next.size(), many, next.length() < 0, time < last.at() ? Math.max(0.02f, come) : 0, boiling, shown);
            if (come > RISES && time < last.at()) {                  // they stir before they strike
                boolean white = next.length() < 0;
                claws(ink, next.place(), Math.min(24, next.size()), CLAWS, 0.8f, white ? WHITE : BLACK, 0.45f * (come - RISES) / (1 - RISES), next.index() * 37,
                        at -> Squares.isWhite(next.place(), next.size(), many, at) == white);
            }
            for (Mark mark : scene.marks()) {
                boolean white = mark.length() < 0;
                float tone = white ? WHITE : BLACK;
                float since = time - mark.at();
                if (since >= 0) {
                    strokes(ink, mark, many, white, since);
                }
                claws(ink, mark.place(), Math.min(24, mark.size()), CLAWS, 2.6f, tone, since / 11, mark.index() * 37, at -> Squares.isWhite(mark.place(), mark.size(), many, at) == white);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.tremble(0.35f);
                    scene.sound(mark.place(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3, 0.6f);
                    scene.sound(mark.place(), SoundEvents.AMETHYST_BLOCK_RESONATE, 4, (mark.length() < 0 ? 1.0f : 0.6f) + 0.03f * mark.index());
                }
            }
        }
    }

    // ------------------------------------------------------------------

    /** Ink that gathers in a pool, then bursts out of it. */
    private static final class Jets implements ArtPainter {
        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            InkBrush ink = light.ink();
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark) || time < mark.from()) {
                    continue;
                }
                float tone = mark.index() % 2;
                float come = Mth.clamp((time - mark.from()) / Math.max(1, mark.at() - mark.from()), 0, 1);
                float since = time - mark.at();
                ink.pool(mark.place(), mark.size() * 1.05f, 0.3f + 0.7f * come, tone, 1 - ramp(since, 5, 8), mark.index() + 1);
                if (since < 0) {
                    ink.circle(mark.place(), mark.size() * (1.7f - 0.7f * come), 0, 1, 0.06f, 1 - tone, come, mark.index());
                } else {
                    ink.jet(mark.place(), mark.size() * 0.85f, 7, tone, since / 15, 1, mark.index() * 5);
                    ink.splash(up(mark.place(), 0.8), mark.size() * 1.3f, tone, since / 11, 1, mark.index() * 3);
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.sound(mark.place(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, 0.6f);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.4f, 0.8f);
                }
            }
        }
    }

    /** The two halves open under him, and a wave drives everyone away. */
    private static final class Opens implements ArtPainter {
        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            InkBrush ink = light.ink();
            for (Mark mark : scene.marks()) {
                float since = time - mark.at();
                float shown = ramp(since, 0, 2) * (1 - ramp(since, 14, 8));
                ink.halves(mark.place(), mark.size() * ramp(since, 0, 8), -0.05f * time, 0, 0, shown);
                if (since >= 0 && since < 16) {
                    ink.surge(mark.place(), 0.8f + mark.size() * ramp(since, 0, 11), 1.4f, 3.4f * Mth.sin(Mth.PI * Math.min(1, 0.15f + since / 16)), BLACK, 1 - ramp(since, 11, 5), 7);
                    ink.jet(mark.place(), 2, 10, WHITE, since / 16, 1, 2);
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.tremble(0.8f);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 4, 0.5f);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 2, 0.6f);
                }
            }
        }
    }
}
