package net.ctd.ctdmod.client.skill.art.paint;

import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.TigerBody;
import net.ctd.ctdmod.skill.art.score.Track;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static net.ctd.ctdmod.client.skill.art.ArtLight.*;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.*;

/** The Peng: tigers of Qi, orange and black. */
public final class PengArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "tiger_paw", new Paw(),
            "tiger_leap", new Leap(),
            "five_tigers", new FiveTigers());

    public static final Map<String, ArtPainter> TRIALS = PengTrials.LOOKS;

    private PengArts() {
    }

    // ------------------------------------------------------------------ the paw

    /** The paw of a giant comes down from behind the caster, and ploughs the ground with its four claws. */
    private static final class Paw implements ArtPainter {
        /** Ticks: it is seen before it lands, it hangs, it goes. */
        private static final int COMES = 4;
        private static final float FALLS = 3;
        private static final float GOES = 7;
        private static final float FURROWS = 18;
        private static final float HIGH = 4.2f;
        private static final float RAISED = 0.85f;
        private static final int CLAWS = 4;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                float wide = 2 * track.size();
                furrows(scene, light, track, time);
                float shown = ramp(time, track.from() - COMES, 2) * (1 - ramp(time, track.until() + 1, GOES));
                if (shown < 0.01f) {
                    continue;
                }
                float up = 1 - (float) Math.pow(Mth.clamp((time - track.from() + FALLS) / FALLS, 0, 1), 2);
                float leaves = ramp(time, track.until() + 1, GOES);
                Vec3 sole = up(track.at(time).subtract(track.way().scale(0.4 * wide * up)), HIGH * up + 0.8 * leaves);
                light.paw(sole, track.way(), RAISED * up + 0.25f * leaves, wide, scene.deep(), shown);
                burst(scene, light, track.at(track.from()), wide * 0.6f, time - track.from(), 1);
            }
        }

        private static void furrows(ArtScene scene, ArtLight light, Track track, float time) {
            float shown = 1 - ramp(time, track.until() + FURROWS - 8, 8);
            float far = (float) track.at(track.from()).distanceTo(track.at(time));
            if (time <= track.from() || shown <= 0) {
                return;
            }
            Vec3 side = aside(track.way());
            for (int claw = 0; claw < CLAWS; claw++) {
                double off = (claw - (CLAWS - 1) / 2.0) * 0.52 * track.size();
                Vec3 from = track.at(track.from()).add(side.scale(off)).add(track.way().scale(0.2));
                light.lying(Light.RIFT, from, track.way(), far + 1.2f, 0.17f * track.size(), 0.02f, scene.deep(), shown, claw + 1);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Track track : scene.tracks()) {
                if (time == Math.max(0, track.from() - COMES)) {
                    scene.sound(track.at(time), SoundEvents.RAVAGER_ROAR, 0.9f, 1.3f);
                }
                if (time == track.from()) {
                    scene.tremble(0.35f);
                    scene.quake(track.at(time), track.size() * 0.8f);
                    scene.sound(track.at(time), SoundEvents.RAVAGER_ATTACK, 1.6f, 0.7f);
                }
                if (time > track.from() && time <= track.until()) {
                    scatter(scene, track.at(time), track.size(), 6, 0.2);
                }
            }
        }
    }

    // ------------------------------------------------------------------ whole tigers

    /** What all the tigers of the Peng do: they gather themselves, gallop, and leap at the end with their fore paws out. Their claws leave their mark on the ground. */
    abstract static class Tigers implements ArtPainter {
        /** Size of the model for one block of width of the path, and blocks of a bound for one of size. */
        static final float SIZE = 0.88f;
        static final float BOUND = 4.2f;
        /** Ticks it gathers itself, those of its last leap, and those it fades in. */
        static final float GATHERS = 12;
        private static final float LEAPS = 7;
        static final float FADES = 8;
        private static final float JUMPS = 1.1f;
        static final int EYES = 0xFFE27A;

        /** From the moment it starts to run. */
        static void run(ArtScene scene, ArtLight light, Track track, float time, float shown) {
            float size = SIZE * track.size();
            float on = Mth.clamp(time - track.from(), 0, track.until() - track.from());
            float leap = ramp(time, track.until() - LEAPS, LEAPS * 0.6f);
            float air = Mth.sin(Mth.PI * Mth.clamp((time - track.until() + LEAPS) / (LEAPS + 3), 0, 1));
            double run = track.at(track.from()).distanceTo(track.at(track.from() + on));
            Vec3 at = stands(track, time, size);
            Vec3 side = aside(track.way());
            for (int s = -1; s <= 1; s += 2) {                        // what its claws tear open
                for (int claw = 0; claw < 3; claw++) {
                    Vec3 from = at.add(side.scale((s * 0.24 + (claw - 1) * 0.07) * size));
                    light.line(Light.CUT, up(from.subtract(track.way().scale(Math.min(7, run))), 0.06), up(from, 0.06), 0.10f * size, scene.bright(), shown * 0.9f, claw + 2);
                }
            }
            for (int i = 1; i <= 3; i++) {                            // the fire it leaves in the air
                Vec3 back = at.subtract(track.way().scale((0.9 + 0.8 * i) * size));
                light.quad(Light.FLAME, up(back, (0.85 + JUMPS * air) * size), track.way().scale(1.1 * size), UP.scale(0.75 * size), i % 2 == 0 ? scene.bright() : scene.deep(),
                        shown * 0.38f * Math.min(1, on / (3f * i)), i);
            }
            Vec3 way = track.way().add(0, 0.45 * leap * Mth.cos(Mth.PI * Mth.clamp((time - track.until() + LEAPS) / (LEAPS + 3), 0, 1)), 0).normalize();
            light.tiger(up(at, JUMPS * air * size), way, size, new TigerBody.Gait((float) (run / (BOUND * size)) + 0.31f * track.index(), leap, 1 - ramp(time, track.from(), 3)), scene.deep(), EYES, shown, track.index());
        }

        /** Its feet, for its jaws to be where it strikes. */
        static Vec3 stands(Track track, float time, float size) {
            return track.at(time).subtract(track.way().scale(TigerBody.JAWS * size * 0.6));
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Track track : scene.tracks()) {
                if (time == track.from()) {
                    scene.sound(track.at(time), SoundEvents.RAVAGER_ROAR, 1.6f, 0.9f + 0.05f * track.index());
                }
                if (time >= track.from() && time <= track.until() && time % 2 == 0) {
                    scatter(scene, track.at(time), track.size(), 4, 0.15);
                }
                if (time == track.until()) {
                    scene.tremble(0.5f);
                    scene.quake(track.at(time), track.size());
                    scatter(scene, track.at(time), track.size(), 24, 0.35);
                    scene.sound(track.at(time), SoundEvents.RAVAGER_ATTACK, 2, 0.7f);
                }
            }
        }
    }

    /** One tiger. At the end of its way it turns round, low on its paws, and comes back on its prey. */
    static class Leap extends Tigers {
        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            List<Track> all = scene.tracks();
            for (int i = 0; i < all.size(); i++) {
                Track track = all.get(i);
                Track before = i > 0 && isBack(all.get(i - 1), track) ? all.get(i - 1) : null;
                boolean turns = i + 1 < all.size() && isBack(track, all.get(i + 1));
                float size = SIZE * track.size();
                float shown = turns ? 1 : 1 - ramp(time, track.until(), FADES);
                if (time >= track.from() && (!turns || time <= track.until())) {
                    if (shown > 0.01f) {
                        run(scene, light, track, time, shown);
                    }
                } else if (time < track.from() && before == null) {
                    light.tiger(stands(track, track.from(), size), track.way(), size, new TigerBody.Gait(0, 0, ramp(time, track.from() - GATHERS, GATHERS - 2)), scene.deep(), EYES,
                            ramp(time, track.from() - GATHERS, GATHERS - 4), 0);
                } else if (time < track.from() && time > before.until()) {
                    turn(scene, light, before, track, size, time);
                }
                burst(scene, light, track.at(time), track.size() * 1.4f, time - track.until(), track.index());
            }
        }

        /** Whether the same one goes on from where it stopped. */
        private static boolean isBack(Track before, Track track) {
            return before.step() == track.step() && before.points().getLast().distanceToSqr(track.points().getFirst()) < 1;
        }

        private static void turn(ArtScene scene, ArtLight light, Track before, Track track, float size, float time) {
            float turned = ramp(time, before.until(), track.from() - before.until() - 1);
            double from = Math.atan2(before.way().z, before.way().x);
            double angle = from + Mth.wrapDegrees(Math.toDegrees(Math.atan2(track.way().z, track.way().x) - from)) * Mth.DEG_TO_RAD * turned;
            Vec3 way = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 feet = stands(before, before.until(), size).lerp(stands(track, track.from(), size), turned);
            light.tiger(feet, way, size, new TigerBody.Gait(0.5f * turned, 0, 0.35f + 0.65f * turned), scene.deep(), EYES, 1, 0);
        }
    }

    /** They prowl around their prey, all of them seen; the one that crouches, its eyes ablaze, is the next to leap. */
    private static final class FiveTigers extends Tigers {
        /** How far they go round it, in radians a tick, and how a prowling tiger holds itself. */
        private static final float PROWLS = 0.035f;
        private static final float LOW = 0.30f;
        private static final int ABLAZE = 0xFFFFFF;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.5f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                float size = SIZE * track.size();
                if (time < track.from()) {
                    prowl(scene, light, track, size, time);
                } else if (time < track.until() + FADES) {
                    run(scene, light, track, time, 1 - ramp(time, track.until(), FADES));
                }
                burst(scene, light, track.at(time), track.size() * 1.4f, time - track.until(), track.index());
            }
        }

        private static void prowl(ArtScene scene, ArtLight light, Track track, float size, float time) {
            float near = ramp(time, track.from() - GATHERS, GATHERS - 3);
            Vec3 start = track.at(track.from());
            Vec3 heart = start.add(track.way().scale(scene.place().subtract(start).dot(track.way())));
            float left = track.from() - GATHERS - time;
            // it comes to where it leaps from just as it stops
            float angle = -PROWLS * Math.max(0, left);
            Vec3 off = start.subtract(heart).yRot(angle);
            Vec3 at = heart.add(off);
            Vec3 along = off.normalize().cross(UP);
            Vec3 way = along.scale(1 - near).add(track.way().scale(near)).normalize();
            float walked = (float) (off.length() * -angle) / (0.42f * BOUND * size);
            float shown = ramp(time, track.index(), 8);
            light.tiger(at.subtract(way.scale(TigerBody.JAWS * size * 0.6)), way, size, new TigerBody.Gait(walked + 0.23f * track.index(), 0, Math.max(LOW, near)), scene.deep(), near > 0 ? ABLAZE : EYES, shown, track.index());
            if (near > 0) {
                float length = (float) start.distanceTo(track.at(track.until()));
                light.lying(Light.CUT, start, track.way(), length * near, 0.16f * track.size(), 0.02f, scene.bright(), 0.8f * near, track.index());
                light.ground(Light.GROUND, start, 1.2f * track.size(), track.index(), scene.deep(), 0.8f * near, track.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            super.tick(scene, time);
            for (Track track : scene.tracks()) {
                if (time == Math.round(track.from() - GATHERS)) {
                    scene.sound(track.at(time), SoundEvents.RAVAGER_STUNNED, 1.4f, 0.8f + 0.06f * track.index());
                }
            }
        }
    }
}
