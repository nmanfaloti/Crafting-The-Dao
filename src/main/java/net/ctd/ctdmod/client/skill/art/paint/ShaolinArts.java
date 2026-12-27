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

/** Shaolin: gold. */
public final class ShaolinArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "hundred_pace_palm", new PalmAhead(),
            "golden_bell", new GoldenBell(),
            "buddha_palm", new BuddhaPalm());

    private ShaolinArts() {
    }

    /** A palm as high as a door that crosses the field. */
    private static final class PalmAhead implements ArtPainter {
        private static final int ECHOES = 4;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                if (!isUnderWay(track, time, 7)) {
                    continue;
                }
                float shown = shown(track, time, 7);
                float grown = 1 + 0.5f * ramp(time, track.until(), 7);
                Vec3 at = track.at(time);
                for (int i = ECHOES - 1; i >= 0; i--) {
                    float half = track.size() * 1.25f * grown * (1 - 0.08f * i);
                    Vec3 on = up(at.subtract(track.way().scale(0.8 * i)), 0.15 + half);
                    light.quad(Light.PALM, on, aside(track.way()).scale(half), UP.scale(half).add(track.way().scale(-0.12 * half)), i == 0 ? scene.bright() : scene.deep(), shown * (i == 0 ? 1 : 0.42f / i), i);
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

    /** A bell of light around its author: it rings, and the sound itself strikes. */
    private static final class GoldenBell implements ArtPainter {
        private static final float HIGH = 4.2f;
        private static final float WIDE = 2.3f;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            float shown = during(time, 0, scene.length() + 8, 7);
            float ring = 0;
            for (Mark mark : scene.marks()) {
                ring = Math.max(ring, fade(time, mark.at(), 9));
                wave(scene, light, mark, time, 1.6f);
            }
            float beat = 1 + 0.10f * ring * Mth.sin(time * 2.4f);
            Vec3 foot = up(scene.author(), 1.2 * (1 - ramp(time, 0, 8)));
            light.round(Light.BELL, foot, HIGH, up -> WIDE * beat * profile(up), scene.deep(), shown * (0.8f + 0.2f * ring), 1);
            light.round(Light.BELL, foot, HIGH * 0.985f, up -> WIDE * 0.97f * beat * profile(up), scene.bright(), shown * (0.25f + 0.75f * ring), 2);
            light.ground(Light.SEAL, foot, WIDE * 1.5f, 0.02f * time, scene.deep(), 0.7f * shown, 1);
            light.facing(Light.STAR, up(foot, HIGH), 0.9f, 0, scene.bright(), shown * (0.4f + 0.6f * ring), 1);
        }

        /** Its lip opens, its shoulders are round. */
        private static float profile(float up) {
            float lip = 0.16f * (1 - ramp(up, 0, 0.22f));
            return up < 0.68f ? 0.86f + lip - 0.10f * up : 0.79f * (float) Math.sqrt(Math.max(0.004, 1 - Math.pow((up - 0.68) / 0.32, 2)));
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.tremble(0.45f);
                    scene.sound(mark.place(), SoundEvents.BELL_BLOCK, 4, 0.5f);
                    scene.sound(mark.place(), SoundEvents.BELL_RESONATE, 3, 0.8f);
                    scatter(scene, mark.place(), 2.4f, 18, 0.3);
                }
            }
        }
    }

    /** The hand of the Buddha comes down out of the clouds, and leaves its print. */
    private static final class BuddhaPalm implements ArtPainter {
        private static final float FROM = 26;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.55f * during(time, 0, scene.length(), 16);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float come = Mth.clamp((time - mark.from()) / (mark.at() - mark.from()), 0, 1);
                float shown = ramp(time, mark.from(), 10) * (1 - ramp(time, mark.at() + 6, 13));
                float half = mark.size() * 1.35f;
                // it hangs in the sky, then falls faster and faster
                float high = 0.25f + FROM * (1 - come * come * come);
                Vec3 at = up(mark.place(), high);
                float tilt = 0.55f * (1 - come * come);
                Vec3 fingers = mark.way().scale(Mth.cos(tilt)).add(0, Mth.sin(tilt), 0);
                light.ground(Light.SEAL, up(mark.place(), FROM + 1), half * 2.1f, 0.012f * time, scene.deep(), 0.8f * during(time, mark.from(), mark.at() + 6, 8), 1);
                light.quad(Light.PALM, at, aside(mark.way()).scale(half), fingers.scale(half), scene.deep(), shown, 1);
                light.quad(Light.PALM, up(at, 0.35), aside(mark.way()).scale(half * 0.98), fingers.scale(half * 0.98), scene.bright(), 0.55f * shown, 1);
                for (int i = 0; i < 12; i++) {                       // the air it pushes down
                    float angle = i * Mth.TWO_PI / 12;
                    Vec3 on = at.add(half * 0.8 * Mth.cos(angle), 0, half * 0.8 * Mth.sin(angle));
                    light.line(Light.SPARK, up(on, 6), on, 0.10f, scene.bright(), come * come * (1 - ramp(time, mark.at(), 2)), i);
                }
                light.pillar(mark.place(), 24, mark.size() * 0.9f, scene.deep(), fade(time, mark.at(), 14));
                burst(scene, light, mark.place(), mark.size() * 1.6f, time - mark.at(), 1);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from()) {
                    scene.sound(mark.place(), SoundEvents.BELL_RESONATE, 4, 0.5f);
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
