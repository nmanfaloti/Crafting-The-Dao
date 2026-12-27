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

/** Dongying: a blade that is not seen, rain, and the sea. */
public final class DongyingArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "silent_lightning", new Silent(),
            "hundred_cuts", new HundredCuts(),
            "parted_sea", new PartedSea());

    private DongyingArts() {
    }

    /** A single thread of light. Only then does the air open. */
    private static final class Silent implements ArtPainter {
        private static final float LATER = 4;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                float since = time - mark.at();
                if (since < 0) {
                    continue;
                }
                Vec3 side = aside(mark.way());
                Vec3 far = mark.place().add(mark.way().scale(mark.length()));
                light.line(Light.CUT, up(mark.place(), 1.25), up(far, 1.05), 0.12f, 0xFFFFFF, 1 - ramp(since, 5, 6), 1);
                float open = ramp(since, LATER, 3) * (1 - ramp(since, LATER + 4, 8));
                Vec3 middle = up(mark.place().add(mark.way().scale(mark.length() / 2)), 1.15);
                light.quad(Light.VEIL, middle, side.scale(mark.size() * 1.3).add(0, 0.2, 0), mark.way().scale(mark.length() / 2), scene.deep(), open, 1);
                light.quad(Light.CUT, middle, side.scale(mark.size() * 0.8).add(0, 0.12, 0), mark.way().scale(mark.length() / 2), scene.bright(), open, 2);
                for (int i = -2; i <= 2; i++) {
                    Vec3 off = side.scale(0.35 * i * (1 + 0.15 * since));
                    light.line(Light.CUT, up(mark.place(), 1.2 + 0.1 * i).add(off), up(far, 1.05 + 0.1 * i).add(off), 0.06f, scene.bright(), 0.8f * open, i + 3);
                }
                light.lying(Light.GROUND, mark.place(), mark.way(), mark.length(), mark.size(), 0, scene.deep(), open, 1);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at() + LATER) {
                    Vec3 on = mark.place().add(mark.way().scale(mark.length() / 2));
                    scene.sound(on, SoundEvents.PLAYER_ATTACK_SWEEP, 2, 1.6f);
                    scene.sound(on, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4f, 1.5f);
                    for (int i = 0; i < 12; i++) {
                        scene.petals().fling(up(mark.place().add(mark.way().scale(mark.length() * i / 12)), 1.1), mark.way().scale(0.1), 0.12);
                    }
                }
            }
        }
    }

    /** Rain falls, and every drop is an edge. */
    private static final class HundredCuts implements ArtPainter {
        private static final int DROPS = 46;
        private static final float WIDE = 5;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.45f * during(time, 0, scene.length(), 8);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            float all = during(time, 0, scene.length(), 7);
            Vec3 middle = scene.place();
            light.ground(Light.GROUND, middle, WIDE, 0, scene.deep(), 0.7f * all, 2);
            light.ring(middle, WIDE, 0.07f, scene.bright(), all);
            for (int i = 0; i < DROPS; i++) {
                float way = Mth.frac(time * 0.085f + i * 0.618f);
                float angle = i * 2.4f;
                float far = WIDE * (float) Math.sqrt((i + 0.5f) / DROPS);
                Vec3 at = middle.add(far * Mth.cos(angle), 9 * (1 - way), far * Mth.sin(angle));
                light.line(Light.SPARK, up(at, 1.1), at, 0.035f, scene.bright(), 0.7f * all, i);
                light.ground(Light.SHOCK, middle.add(far * Mth.cos(angle), 0, far * Mth.sin(angle)), 0.45f * way, 0, scene.deep(), 0.6f * all * (1 - way), i);
            }
            for (Mark mark : scene.marks()) {
                float since = time - mark.at();
                float shown = since < 0 ? 0 : 1 - ramp(since, 3, 8);
                if (shown > 0.01f) {
                    float tilt = 0.55f * Mth.sin(mark.index() * 2.6f);
                    Vec3 along = mark.way().scale(Mth.cos(tilt)).add(0, Mth.sin(tilt), 0).scale(mark.length() / 2 * (0.4f + 0.6f * ramp(since, -1, 2)));
                    Vec3 heart = up(mark.place().add(mark.way().scale(mark.length() / 2)), 1.5 + 0.4 * Mth.sin(mark.index() * 1.7f));
                    light.line(Light.CUT, heart.subtract(along), heart.add(along), 0.32f, scene.deep(), shown, mark.index());
                    light.line(Light.CUT, heart.subtract(along), heart.add(along), 0.10f, 0xFFFFFF, shown, mark.index());
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            soundAt(scene, time, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, 1.3f);
            if (time % 5 == 0 && time < scene.length()) {
                scene.sound(scene.place(), SoundEvents.WEATHER_RAIN, 0.8f, 1.2f);
            }
        }
    }

    /** The sea stands up under a full moon, and breaks. */
    private static final class PartedSea implements ArtPainter {
        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.7f * during(time, 0, scene.length() + 8, 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                float moon = during(time, 0, track.until() + 14, 14);
                light.facing(Light.FULLMOON, up(scene.origin().add(track.way().scale(26)), 15), 6, 0, scene.bright(), moon, 1);
                float rise = ramp(time, 0, track.from() + 4);
                float falls = ramp(time, track.until(), 9);
                if (rise * (1 - falls) < 0.01f) {
                    continue;
                }
                Vec3 at = track.at(time);
                Vec3 side = aside(track.way()).scale(track.size() * 1.15);
                float high = 7.5f * rise * (1 - 0.75f * falls);
                float shown = Math.min(1, rise * 2) * (1 - falls);
                for (int i = 2; i >= 0; i--) {                      // three waves, one behind the other
                    float own = high * (1 - 0.16f * i) * (1 + 0.06f * Mth.sin(time * 0.3f + i));
                    Vec3 back = at.subtract(track.way().scale(1.5 * i));
                    Vec3 slope = UP.scale(own / 2).add(track.way().scale(own * (0.10 + 0.14 * (2 - i))));
                    light.quad(Light.SURF, back.add(slope), side.scale(1 - 0.05 * i), slope, scene.deep(), shown, i * 3);
                }
                crest(scene, light, at, track, high, shown, time);
                light.lying(Light.SHOCK, at.subtract(track.way().scale(2)), track.way(), 6, track.size() * 1.3f, 0, scene.bright(), 0.7f * shown, 1);
                for (int i = 1; i < 6; i++) {
                    light.ground(Light.GROUND, at.subtract(track.way().scale(1.8 * i)), track.size() * 0.8f, i, scene.deep(), 0.5f * shown * (1 - i / 6f), i);
                }
            }
        }

        /** The claws of foam that hang from it. */
        private static void crest(ArtScene scene, ArtLight light, Vec3 at, Track track, float high, float shown, float time) {
            Vec3 side = aside(track.way());
            int claws = 13;
            for (int i = 0; i < claws; i++) {
                double off = (2.0 * i / (claws - 1) - 1) * track.size();
                Vec3 top = up(at, high * (0.96 - 0.10 * Math.abs(Mth.sin(i * 1.7f)))).add(track.way().scale(high * 0.72)).add(side.scale(off));
                float curl = 0.9f + 0.35f * Mth.sin(time * 0.35f + i * 1.3f);
                light.line(Light.SPARK, top, top.add(track.way().scale(1.1 * curl)).add(0, -1.1 * curl, 0), 0.5f, 0xEAF6FF, shown, i);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Track track : scene.tracks()) {
                Vec3 at = track.at(time);
                if (time == 0) {
                    scene.sound(at, SoundEvents.CONDUIT_ACTIVATE, 3, 0.5f);
                }
                if (time >= track.from() && time <= track.until()) {
                    for (int i = 0; i < 7; i++) {
                        double off = (scene.petals().draw() * 2 - 1) * track.size();
                        scene.petals().fling(up(at, 5.5).add(track.way().scale(4)).add(aside(track.way()).scale(off)), track.way().scale(0.25), 0.15);
                    }
                    if ((time - track.from()) % 7 == 0) {
                        scene.tremble(0.3f);
                        scene.sound(at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.4f, 0.5f);
                    }
                }
                if (time == track.until()) {
                    scene.tremble(0.9f);
                    scatter(scene, at, track.size(), 60, 0.4);
                    scene.sound(at, SoundEvents.GENERIC_EXPLODE.value(), 2, 0.6f);
                    scene.sound(at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 4, 0.4f);
                }
            }
        }
    }
}
