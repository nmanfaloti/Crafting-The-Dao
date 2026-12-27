package net.ctd.ctdmod.client.skill.art.paint;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Track;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Brush strokes that several arts share. */
final class Touches {
    static final Vec3 UP = new Vec3(0, 1, 0);
    private static final float BURST = 12;

    private Touches() {
    }

    static Vec3 up(Vec3 at, double high) {
        return at.add(0, high, 0);
    }

    static Vec3 aside(Vec3 way) {
        return way.cross(UP);
    }

    /** What a blow leaves on the ground: a ring, cracks of light and a flash. @param since ticks */
    static void burst(ArtScene scene, ArtLight light, Vec3 at, float size, float since, int seed) {
        if (since < 0 || since > BURST) {
            return;
        }
        float gone = since / BURST;
        light.ground(Light.SHOCK, at, size * (0.6f + 1.1f * (float) Math.sqrt(gone)), 0, scene.bright(), 1 - gone, seed);
        light.ground(Light.GROUND, at, size * 1.3f, seed, scene.deep(), 1 - gone * gone, seed);
        light.facing(Light.STAR, up(at, 0.7), size * 0.9f, seed, scene.bright(), ArtLight.fade(since, 0, 5), seed);
    }

    /** A ring that races over the ground, with a low curtain of light on it. */
    static void wave(ArtScene scene, ArtLight light, Mark mark, float time, float high) {
        float since = time - mark.at();
        float far = Math.min(mark.size(), since * mark.length());
        float shown = since < 0 ? 0 : 1 - ArtLight.ramp(time, mark.until() - 3, 6);
        if (shown > 0.01f && far > 0.2f) {
            light.round(Light.PILLAR, mark.place(), high, up -> far + 0.25f * up, scene.deep(), 0.8f * shown, mark.index());
            for (int i = 0; i < 3; i++) {
                light.ring(up(mark.place(), i * high * 0.28), Math.max(0.1f, far - 0.2f * i), 0.16f - 0.03f * i, i == 0 ? scene.bright() : scene.deep(), shown * (1 - 0.25f * i));
            }
            light.ground(Light.SHOCK, mark.place(), far * 1.15f, 0, scene.deep(), shown, mark.index());
        }
    }

    /** Threads of Qi drawn from all around to a place. */
    static void drawnIn(ArtScene scene, ArtLight light, Vec3 heart, float far, float time, float strength, int count) {
        for (int i = 0; i < count; i++) {
            float way = Mth.frac(time * 0.045f + i * 0.618f);
            light.line(Light.SPARK, spiral(heart, far, i, way), spiral(heart, far, i, Math.min(1, way + 0.14f)), 0.07f, i % 2 == 0 ? scene.bright() : scene.deep(), strength * Mth.sin(way * Mth.PI), i);
        }
    }

    private static Vec3 spiral(Vec3 heart, float far, int which, float way) {
        float angle = which * 2.4f + 2.2f * way;
        float off = far * (1 - way);
        return heart.add(off * Mth.cos(angle), 1.4 * Mth.sin(which * 2.1f) * (1 - way), off * Mth.sin(angle));
    }

    /** Small things thrown all around from a place that is struck. */
    static void scatter(ArtScene scene, Vec3 at, float size, int count, double spread) {
        for (int i = 0; i < count; i++) {
            double angle = scene.petals().draw() * Mth.TWO_PI;
            double far = size * Math.sqrt(scene.petals().draw());
            scene.petals().fling(at.add(Math.cos(angle) * far, 0.2 + scene.petals().draw(), Math.sin(angle) * far), new Vec3(0, spread, 0), spread);
        }
    }

    /** The sound of all the marks that strike at this tick. */
    static void soundAt(ArtScene scene, int time, SoundEvent sound, float volume, float pitch) {
        for (Mark mark : scene.marks()) {
            if (mark.at() == time) {
                scene.sound(mark.place(), sound, volume, pitch + 0.04f * (mark.index() % 5));
            }
        }
    }

    static boolean isUnderWay(Track track, float time, float more) {
        return time >= track.from() && time <= track.until() + more;
    }

    /** How much of something that goes through the world is seen: it opens, then fades when it stops. */
    static float shown(Track track, float time, float fades) {
        return ArtLight.ramp(time, track.from(), 4) * (1 - ArtLight.ramp(time, track.until(), fades));
    }
}
