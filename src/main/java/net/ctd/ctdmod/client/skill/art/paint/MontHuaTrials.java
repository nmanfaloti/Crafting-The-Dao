package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.aside;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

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

/** Mount Hua: what its head makes of the ground around them. */
final class MontHuaTrials {
    static final Map<String, ArtPainter> LOOKS = Map.of(
            "low_blades", new LowBlades(),
            "petal_noose", new Noose(),
            "crossed_rays", new CrossedRays(),
            "closing_petals", new Closing(),
            "cutting_petals", new Cutting(),
            "plum_doubles", new Doubles());

    private MontHuaTrials() {
    }

    private static Vec3 round(Vec3 middle, double angle, double far) {
        return middle.add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
    }

    /** Long blades of light that turn at the height of a shin. */
    private static final class LowBlades implements ArtPainter {
        private static final double HIGH = 0.35;
        /** Ticks of the way behind a blade that are still seen. */
        private static final int TAIL = 5;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                Mark mark = scene.marks().get(track.index());
                Vec3 middle = mark.place().subtract(mark.way().scale(track.size()));
                scene.announceStrip(light, mark, time);
                float shown = ramp(time, track.from() - 2, 3) * (1 - ramp(time, track.until(), 6));
                if (shown <= 0) {
                    continue;
                }
                for (int i = TAIL; i >= 0; i--) {
                    float then = time - 0.55f * i;
                    if (then < track.from() && i > 0) {
                        continue;
                    }
                    Vec3 way = track.at(then).subtract(middle).normalize();
                    float left = shown * (1 - (float) i / (TAIL + 1));
                    Vec3 from = up(middle.add(way.scale(track.size())), HIGH);
                    Vec3 to = up(track.at(then), HIGH);
                    light.line(Light.VEIL, from, to, 0.55f, scene.deep(), 0.7f * left, i);
                    if (i == 0) {
                        light.line(Light.CUT, from, to, 0.42f, scene.deep(), left, 1);
                        light.line(Light.CUT, from, to, 0.18f, 0xFFFFFF, left, 2);
                    }
                }
            }
            light.ground(Light.FLOWER, scene.marks().getFirst().place().subtract(scene.marks().getFirst().way().scale(scene.tracks().getFirst().size())), 3.2f, 0.09f * time, scene.deep(), during(time, 0, scene.length(), 10), 1);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Track track : scene.tracks()) {
                if (time >= track.from() && time <= track.until()) {
                    Mark mark = scene.marks().get(track.index());
                    Vec3 middle = mark.place().subtract(mark.way().scale(track.size()));
                    for (int i = 0; i < 5; i++) {
                        scene.petals().fling(up(middle.lerp(track.at(time), 0.15 + 0.85 * scene.petals().draw()), 0.3), UP.scale(0.04), 0.09);
                    }
                    if ((time - track.from()) % 9 == 0) {
                        scene.sound(middle, SoundEvents.PLAYER_ATTACK_SWEEP, 2.2f, 0.5f + 0.1f * track.index());
                    }
                }
            }
        }
    }

    /** A ring of petals that draws in on someone, then shuts. */
    private static final class Noose implements ArtPainter {
        private static final int LEAVES = 26;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float come = Mth.clamp((time - mark.from()) / Math.max(1, mark.at() - mark.from()), 0, 1);
                float shown = ramp(time, mark.from(), 4) * (1 - ramp(time, mark.at() + 1, 3));
                float far = mark.size() * (1 - 0.92f * come * come);
                for (int i = 0; i < LEAVES && shown > 0; i++) {
                    double angle = Mth.TWO_PI * i / LEAVES + 0.16 * time;
                    Vec3 on = up(round(mark.place(), angle, far), 0.4 + 0.5 * Math.sin(i * 2.1 + 0.3 * time));
                    Vec3 along = round(Vec3.ZERO, angle + Mth.HALF_PI, 0.45);
                    light.line(Light.PETAL, on.subtract(along), on.add(along), 0.34f, i % 3 == 0 ? scene.bright() : scene.deep(), shown, i);
                }
                float since = time - mark.at();
                if (since >= 0) {
                    float left = 1 - ramp(since, 4, 10);
                    light.round(Light.PILLAR, mark.place(), 6 * ramp(since, 0, 3), high -> mark.size() * (0.9f - 0.45f * high), scene.deep(), left, mark.index());
                    light.facing(Light.FLOWER, up(mark.place(), 2.2), mark.size() * 1.1f * ramp(since, 0, 4), 0.05f * time, scene.bright(), left, mark.index());
                    Touches.burst(scene, light, mark.place(), mark.size(), since, mark.index());
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from()) {
                    scene.sound(mark.place(), SoundEvents.CHERRY_LEAVES_BREAK, 2, 0.5f);
                }
                if (time == mark.at()) {
                    scene.tremble(0.45f);
                    scatter(scene, mark.place(), mark.size(), 40, 0.35);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_2.value(), 2, 1.2f);
                }
            }
        }
    }

    /** Rays that cross the whole place: they are thin threads until they strike. */
    private static final class CrossedRays implements ArtPainter {
        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.35f * during(time, 0, scene.length(), 8);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announceStrip(light, mark, time);
                float since = time - mark.at();
                if (since < 0 || scene.marks().isEmpty()) {
                    continue;
                }
                float left = 1 - ramp(since, 2, 9);
                Vec3 to = mark.place().add(mark.way().scale(mark.length()));
                light.line(Light.PILLAR, up(mark.place(), 1), up(to, 1), mark.size() * 1.3f, scene.deep(), left, mark.index());
                light.line(Light.CUT, up(mark.place(), 1), up(to, 1), mark.size() * 0.55f, scene.bright(), left, mark.index());
                light.line(Light.VEIL, up(mark.place(), 0.3), up(to, 0.3), mark.size(), scene.deep(), 0.8f * left, mark.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    for (int i = 0; i < 10; i++) {
                        scene.petals().fling(up(mark.place().add(mark.way().scale(mark.length() * scene.petals().draw())), 1), UP.scale(0.05), 0.2);
                    }
                    if (mark.index() == 0) {
                        scene.tremble(0.5f);
                        scene.sound(scene.place(), SoundEvents.TRIDENT_THUNDER.value(), 1.6f, 1.6f);
                    }
                }
            }
        }
    }

    /** A wall of petals that turns, and draws in: beyond it the ground is lost. */
    private static final class Closing implements ArtPainter {
        private static final float HIGH = 9;
        private static final int STORM = 30;
        /** Those that always turn with the wall, for one block of its radius. */
        private static final float LEAVES = 5;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        private static float radius(Mark mark, float time) {
            return Mth.lerp(Mth.clamp((time - mark.from()) / Math.max(1, mark.at() - mark.from()), 0, 1), mark.size(), mark.length());
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark mark = scene.marks().getFirst();
            float shown = ramp(time, mark.from(), 16) * (1 - ramp(time, mark.until() - 16, 16));
            float far = radius(mark, time);
            light.round(Light.VEIL, mark.place(), HIGH, high -> far + 1.4f * high, scene.deep(), 0.30f * shown, 1);
            light.round(Light.VEIL, mark.place(), 0.3f * HIGH, high -> far + 0.3f + high, scene.bright(), 0.22f * shown, 2);
            for (int i = 0; i < LEAVES * mark.length(); i++) {
                double high = 0.3 + (HIGH - 1) * Mth.frac(i * 0.618f);
                double angle = i * 2.4 + time * (0.030 + 0.030 * Mth.frac(i * 0.37f));
                Vec3 on = up(round(mark.place(), angle, far + 1.4 * high / HIGH + 0.8 * Mth.frac(i * 0.23f)), high + 0.3 * Math.sin(0.2 * time + i));
                Vec3 along = round(new Vec3(0, 0.12 * Math.sin(i), 0), angle + Mth.HALF_PI, 0.55 + 0.4 * Mth.frac(i * 0.71f));
                light.line(Light.PETAL, on.subtract(along), on.add(along), 0.60f, i % 3 == 0 ? scene.bright() : scene.deep(), shown, i);
            }
            light.ring(mark.place(), far, 0.16f, scene.bright(), shown);
            for (int i = 0; i < 3; i++) {
                light.ring(up(mark.place(), 0.02), far + 1.6f + 2.4f * i, 0.35f, scene.deep(), shown * (0.7f - 0.2f * i));
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark mark = scene.marks().getFirst();
            if (time < mark.until() - 16) {
                float far = radius(mark, time);
                for (int i = 0; i < STORM; i++) {
                    double angle = scene.petals().draw() * Mth.TWO_PI;
                    Vec3 at = up(round(mark.place(), angle, far + 2.5 * scene.petals().draw()), 5 * scene.petals().draw());
                    scene.petals().fling(at, round(Vec3.ZERO, angle + Mth.HALF_PI, 0.45), 0.06);
                }
                if (time % 40 == 0) {
                    scene.sound(mark.place(), SoundEvents.CHERRY_LEAVES_BREAK, 3, 0.4f);
                }
            }
        }
    }

    /** Petals that whirl over a part of the ground, and cut whoever stays there. */
    private static final class Cutting implements ArtPainter {
        private static final int LEAVES = 18;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float shown = ramp(time, mark.at(), 5) * (1 - ramp(time, mark.until() - 14, 12));
                if (shown <= 0) {
                    continue;
                }
                light.ring(mark.place(), mark.size(), 0.10f, scene.bright(), shown);
                light.ground(Light.GROUND, mark.place(), mark.size() * 1.1f, 0.03f * time, scene.deep(), 0.8f * shown, 1);
                for (int i = 0; i < LEAVES; i++) {
                    float far = mark.size() * (0.25f + 0.75f * Mth.frac(i * 0.618f));
                    double angle = i * 2.4 + time * (0.55 - 0.3 * far / mark.size());
                    Vec3 on = up(round(mark.place(), angle, far), 0.25 + 1.0 * Mth.frac(i * 0.37f));
                    Vec3 along = round(Vec3.ZERO, angle + Mth.HALF_PI, 0.55);
                    light.line(Light.CUT, on.subtract(along), on.add(along), 0.10f, i % 3 == 0 ? scene.bright() : scene.deep(), shown, i);
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time >= mark.at() && time < mark.until() - 14) {
                    scatter(scene, mark.place(), mark.size(), 3, 0.12);
                    if (time % 10 == 0) {
                        scene.sound(mark.place(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f, 1.6f);
                    }
                }
            }
        }
    }

    /** Images of the one who casts it: each waits in the pose of a blow, then goes through whom it strikes. */
    private static final class Doubles implements ArtPainter {
        private static final String[] POSES = {"strike_1", "strike_4", "strike_2", "strike_5"};
        /** Ticks to go all the way, and to fade once there. */
        private static final float GOES = 3;
        private static final float FADES = 8;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announceStrip(light, mark, time);
                float shown = ramp(time, mark.from(), 4) * (1 - ramp(time, mark.at(), FADES));
                if (shown <= 0 || scene.isVague(mark)) {
                    continue;
                }
                float gone = ramp(time, mark.at() - GOES, GOES);
                Vec3 to = mark.place().add(mark.way().scale(mark.length()));
                Vec3 feet = mark.place().lerp(to, gone);
                light.hologram(scene.body(), POSES[mark.index() % POSES.length], ramp(time, mark.from(), mark.at() - GOES - mark.from()), gone, feet, mark.way(), ArtLight.BODY_HIGH, scene.deep(), shown);
                if (gone > 0) {
                    light.line(Light.VEIL, up(mark.place(), 1.1), up(feet, 1.1), 0.9f, scene.deep(), shown, mark.index());
                    light.line(Light.CUT, up(mark.place(), 1.1), up(feet, 1.1), 0.28f, scene.bright(), shown, mark.index());
                }
                float blow = fade(time, mark.at() - 1, 6);
                Vec3 middle = up(mark.place().add(mark.way().scale(mark.length() / 2)), 1.1);
                Vec3 across = aside(mark.way()).scale(1.7).add(0, mark.index() % 2 == 0 ? 1.1 : -1.1, 0);
                light.line(Light.CUT, middle.subtract(across), middle.add(across), 0.34f, scene.bright(), blow, mark.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from() + 1) {
                    scene.petals().burst(up(mark.place(), 1), 18, 0.15);
                    scene.sound(mark.place(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1, 1.1f + 0.1f * mark.index());
                }
                if (time == mark.at()) {
                    scene.petals().burst(up(mark.place().add(mark.way().scale(mark.length() / 2)), 1.1), 24, 0.3);
                    scene.sound(mark.place(), SoundEvents.PLAYER_ATTACK_CRIT, 1.6f, 0.7f + 0.1f * mark.index());
                }
            }
        }
    }
}
