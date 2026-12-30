package net.ctd.ctdmod.client.skill.art.paint;

import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Track;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static net.ctd.ctdmod.client.skill.art.ArtLight.*;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.*;

/** Shaolin: great hands of gold. */
public final class ShaolinArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "hundred_pace_palm", new PalmAhead(),
            "golden_bell", new GoldenBell(),
            "buddha_palm", new BuddhaPalm());
    /** What only their head does. */
    public static final Map<String, ArtPainter> TRIALS = ShaolinTrials.LOOKS;

    private ShaolinArts() {
    }

    /** A hand as high as a door that crosses the field. */
    private static final class PalmAhead implements ArtPainter {
        private static final int WAKE = 11;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                if (!isUnderWay(track, time, 7)) {
                    continue;
                }
                float shown = shown(track, time, 7);
                float grown = 1 + 0.5f * ramp(time, track.until(), 7);
                Vec3 at = track.at(time);
                float half = track.size() * 1.15f * grown;
                Vec3 on = up(at, 0.1 + half);
                light.hand(on, track.way(), UP, half, true, scene.deep(), shown);
                for (int i = 0; i < WAKE; i++) {
                    float angle = i * 2.4f;
                    Vec3 tip = on.add(aside(track.way()).scale(0.75 * half * Mth.cos(angle))).add(0, 0.85 * half * Mth.sin(angle), 0);
                    light.line(Light.CUT, tip.subtract(track.way().scale(2.5 + 0.5 * (i % 4))), tip, 0.07f, scene.bright(), 0.7f * shown, i);
                }
                light.quad(Light.SHOCK, up(at, 1.7), aside(track.way()).scale(2.6), UP.scale(2.6), scene.deep(), 0.7f * shown, 5);
                for (int i = 0; i < 5; i++) {
                    light.ground(Light.GROUND, at.subtract(track.way().scale(i)), track.size() * 1.2f, i, scene.deep(), 0.6f * shown * (1 - i / 5f), i);
                }
                burst(scene, light, at, track.size() * 1.4f, time - track.until(), 2);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Track track : scene.tracks()) {
                if (time == track.from()) {
                    scene.sound(track.at(time), SoundEvents.BELL_BLOCK, 2, 0.7f);
                    scene.sound(track.at(time), SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.2f, 0.8f);
                }
                if (time == track.until()) {
                    scene.quake(track.at(time), track.size());
                    scatter(scene, track.at(time), 1.2f, 20, 0.25);
                }
            }
        }
    }

    /** Qi rises in a circle where the bell will stand. The bell itself is what it leaves on its author: see BellAura. */
    private static final class GoldenBell implements ArtPainter {
        private static final float WIDE = 2.4f;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                float shown = ramp(time, mark.from(), 3) * (1 - ramp(time, mark.at(), 6));
                drawnIn(scene, light, up(scene.author(), 1.4), WIDE * 1.6f, time, shown, 14);
                light.ground(Light.SEAL, scene.author(), WIDE, 0.05f * time, scene.deep(), shown, 1);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
        }
    }

    /** A hand of the Buddha comes down out of the clouds and leaves its print; the other one rises under whoever ran away. */
    static final class BuddhaPalm implements ArtPainter {
        private static final float FROM = 26;
        private static final float UNDER = 1.6f;
        private static final float OVER = 3.4f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.55f * during(time, 0, scene.length(), 16);
        }

        private static boolean isFromSky(Mark mark) {
            return mark.index() % 2 == 0;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark)) {
                    continue;
                }
                scene.announce(light, mark, time);
                float come = Mth.clamp((time - mark.from()) / (mark.at() - mark.from()), 0, 1);
                if (isFromSky(mark)) {
                    falls(scene, light, mark, time, come);
                } else {
                    rises(scene, light, mark, time, come);
                }
                burst(scene, light, mark.place(), mark.size() * 1.6f, time - mark.at(), 1);
            }
        }

        private static void falls(ArtScene scene, ArtLight light, Mark mark, float time, float come) {
            float shown = ramp(time, mark.from(), 5) * (1 - ramp(time, mark.at() + 7, 12));
            float half = mark.size() * 1.25f;
            // it hangs in the sky, then falls faster and faster
            Vec3 at = up(mark.place(), 0.2f * half + FROM * (1 - come * come * come));
            light.hand(at, UP.reverse(), mark.way(), half, true, scene.deep(), shown);
            light.ground(Light.SEAL, up(mark.place(), FROM + 1), half * 2.1f, 0.012f * time, scene.deep(), 0.8f * during(time, mark.from(), mark.at() + 6, 8), 1);
            for (int i = 0; i < 12; i++) {                           // the air it pushes down
                float angle = i * Mth.TWO_PI / 12;
                Vec3 on = at.add(half * 0.8 * Mth.cos(angle), 0, half * 0.8 * Mth.sin(angle));
                light.line(Light.SPARK, up(on, 6), on, 0.10f, scene.bright(), come * come * (1 - ramp(time, mark.at(), 2)), i);
            }
            light.pillar(mark.place(), 24, mark.size() * 0.9f, scene.deep(), fade(time, mark.at(), 14));
        }

        static void rises(ArtScene scene, ArtLight light, Mark mark, float time, float come) {
            float half = mark.size() * 1.2f;
            float out = ramp(time, mark.at() - 2, 4);
            float shown = ramp(time, mark.at() - 3, 2) * (1 - ramp(time, mark.at() + 9, 12));
            Vec3 at = up(mark.place(), Mth.lerp(out, -UNDER, OVER));
            light.hand(at, UP, mark.way().reverse(), half, false, scene.deep(), shown);
            light.ground(Light.SEAL, mark.place(), half * 1.1f, -0.03f * time, scene.deep(), 0.9f * ramp(come, 0, 0.5f) * (1 - ramp(time, mark.at() + 6, 8)), 2);
            for (int i = 0; i < 14; i++) {                           // the ground gives way under it
                float angle = i * 2.4f;
                float far = half * (0.35f + 0.6f * Mth.frac(i * 0.618f));
                Vec3 on = mark.place().add(far * Mth.cos(angle), 0, far * Mth.sin(angle));
                light.line(Light.SPARK, on, up(on, 1.5 + 5 * out * Mth.frac(i * 0.37f)), 0.12f, scene.bright(), ramp(come, 0.4f, 0.6f) * (1 - ramp(time, mark.at() + 3, 6)), i);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from()) {
                    scene.sound(mark.place(), SoundEvents.BELL_RESONATE, 4, isFromSky(mark) ? 0.5f : 0.7f);
                }
                if (time == mark.at()) {
                    scene.quake(mark.place(), mark.size());
                    scene.tremble(1);
                    scatter(scene, mark.place(), mark.size(), 60, 0.45);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 3, 0.6f);
                    scene.sound(mark.place(), SoundEvents.BELL_BLOCK, 4, 0.5f);
                }
            }
        }
    }
}
