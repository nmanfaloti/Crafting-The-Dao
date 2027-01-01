package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.aside;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.burst;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.WarPikes;
import net.ctd.ctdmod.client.vfx.WarPikes.Model;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.shape.SkySpearShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The three great moments of the general, one in each part of his fight: the wheel of fire, the spear from the sky, and the dragon let loose. */
final class YangWonders {
    static final Map<String, ArtPainter> LOOKS = Map.of(
            "fire_whirl", new FireWhirl(),
            "sky_spear", new SkySpear(),
            "living_dragon", new LivingDragon());

    private static final int EMBER = 0xFF7A20;
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final Vec3 SOUTH = new Vec3(0, 0, 1);

    private YangWonders() {
    }

    private static Vec3 around(float angle, double far) {
        return new Vec3(far * Mth.cos(angle), 0, far * Mth.sin(angle));
    }

    /** A ring of flames that stands on the ground. @param high of the highest tongue, in blocks */
    private static void flames(ArtLight light, Vec3 middle, float radius, float high, int rgb, float strength, int seed) {
        int tongues = Math.max(8, Math.round(3 * radius));
        float half = 1.7f * Mth.PI * radius / tongues;
        for (int i = 0; i < tongues; i++) {
            float angle = Mth.TWO_PI * i / tongues + seed;
            float own = high * (0.7f + 0.3f * Mth.sin(i * 2.4f + seed));
            light.standing(Light.FLAME, middle.add(around(angle, radius)), around(angle, 1), half, own, i % 3 == 0 ? EMBER : rgb, strength, i + seed);
        }
    }

    // ------------------------------------------------------------------ the wheel of fire
    /** Spears of light fly round him in a whirlwind of flames that opens more and more: its foot is where it strikes. */
    private static final class FireWhirl implements ArtPainter {
        private static final int SPEARS = 8;
        private static final float TURNS = 0.55f;
        private static final float HIGH = 7;
        /** Each trail: its height, and how far out it is, as a share of the whole. */
        private static final float[][] TRAILS = {{0.35f, 1}, {1.2f, 0.92f}, {2.2f, 0.98f}, {3.4f, 1.08f}};

        private static float radius(Mark mark, float time) {
            return Mth.lerp(Mth.clamp((time - mark.at()) / (mark.until() - mark.at() - stopped()), 0, 1), mark.size(), mark.length());
        }

        /** Ticks for which its mark is still there once he stands still. */
        private static float stopped() {
            return 10;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.35f * during(time, 0, scene.length(), 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark mark = scene.marks().getFirst();
            Track walk = scene.tracks().getFirst();
            float grows = ramp(time, 2, mark.at() - 2);
            float gone = ramp(time, walk.until(), stopped());
            float shown = grows * (1 - gone);
            Vec3 at = walk.at(time);
            float radius = radius(mark, time) * (0.35f + 0.65f * grows) * (1 + 0.35f * gone);
            float turn = TURNS * time;
            for (int i = 0; i < SPEARS; i++) {
                float angle = turn + Mth.TWO_PI * i / SPEARS;
                float high = 0.7f + 0.75f * (i % 3) + 0.2f * Mth.sin(time * 0.3f + i);
                Vec3 along = around(angle + Mth.HALF_PI + 0.12f, 1);
                Vec3 heart = up(at.add(around(angle, radius * 0.86)), high);
                light.pikes(Model.PIKE, heart.subtract(along.scale(WarPikes.HIGH * 0.5)), along, UP, 1, scene.deep(), 0.5f + 0.5f * grows, shown);
            }
            for (int i = 0; i < TRAILS.length; i++) {
                float head = turn * (1 + 0.12f * i) + 1.9f * i;
                float far = radius * TRAILS[i][1];
                Vec3 middle = up(at, TRAILS[i][0]);
                light.sweep(middle, EAST, SOUTH, far * 0.72f, far, head - 5.2f, head, i % 2 == 0 ? scene.deep() : EMBER, 0.85f * shown, i);
                light.sweep(middle, EAST, SOUTH, far * 0.94f, far * 1.03f, head - 3.6f, head, scene.bright(), 0.9f * shown, i + 4);
            }
            light.round(Light.GUST, at, HIGH, up -> radius * (0.70f + 0.45f * up), scene.deep(), 0.75f * shown, 2);
            flames(light, at, radius, 1.5f + 0.9f * grows, scene.deep(), shown, 1);
            light.ring(at, radius, 0.10f, scene.bright(), shown);
            light.ground(Light.GROUND, at, radius * 1.1f, turn * 0.2f, scene.deep(), 0.9f * shown, 3);
            if (time < mark.at()) {
                light.ring(at, mark.size(), 0.09f, scene.bright(), ramp(time, 0, 4));
            }
            burst(scene, light, at, mark.length(), time - walk.until(), 6);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark mark = scene.marks().getFirst();
            Track walk = scene.tracks().getFirst();
            Vec3 at = walk.at(time);
            if (time == 1) {
                scene.sound(at, SoundEvents.TRIDENT_RIPTIDE_3.value(), 3, 0.6f);
            }
            if (time < walk.until() && time % 5 == 0) {
                scene.sound(at, SoundEvents.PLAYER_ATTACK_SWEEP, 2.4f, 0.5f + 0.3f * time / walk.until());
                scene.sound(at, SoundEvents.FIRECHARGE_USE, 1.2f, 0.6f);
                scene.tremble(time < mark.at() ? 0.1f : 0.22f);
                scatter(scene, at, radius(mark, time), 5, 0.3);
            }
            if (time == walk.until()) {
                scene.sound(at, SoundEvents.TRIDENT_HIT_GROUND, 3, 0.6f);
                scene.sound(at, SoundEvents.FIRE_EXTINGUISH, 2, 0.6f);
            }
        }
    }

    // ------------------------------------------------------------------ the spear from the sky
    /** As high as a tower, it falls through the clouds and stays planted; low walls of fire and points run away from it. */
    private static final class SkySpear implements ArtPainter {
        private static final float SIZE = 10;
        private static final float FROM = 58;
        private static final double DEEP = 3.2;
        private static final float STANDS = 34;
        private static final float FADES = 20;
        /** A wave: how many points come out of it for a block of its size, and how big they are. */
        private static final float POINTS = 1.5f;
        private static final float POINT = 0.42f;
        private static final float FIRE = 1.0f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.6f * during(time, 0, scene.length(), 16);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            leap(scene, light, time);
            Mark fall = scene.marks().get(SkySpearShape.FALL);
            if (scene.isVague(fall)) {
                return;
            }
            scene.announce(light, fall, time);
            float falls = Mth.clamp((time - fall.at() + SkySpearShape.FALLS) / SkySpearShape.FALLS, 0, 1);
            float since = time - fall.at();
            float left = 1 - ramp(since, STANDS, FADES);
            Vec3 tip = up(fall.place(), FROM * (1 - falls * falls) - DEEP * falls);
            float told = during(time, fall.from(), fall.at() + 2, 4);
            light.pillar(fall.place(), FROM, fall.size() * 0.35f, scene.deep(), 0.5f * told);
            if (falls > 0) {
                Vec3 butt = up(tip, WarPikes.HIGH * SIZE);
                light.pikes(Model.PIKE, butt, UP.reverse(), scene.heading(), SIZE, scene.deep(), 1 - 0.75f * ramp(since, 2, 20), left);
                if (since < 4) {
                    light.line(Light.CUT, tip, up(tip, 46), 2.4f, scene.deep(), falls * (1 - ramp(since, 0, 4)), 1);
                    light.line(Light.CUT, tip, up(tip, 40), 0.8f, scene.bright(), falls * (1 - ramp(since, 0, 4)), 2);
                }
            }
            if (since >= 0) {
                burst(scene, light, fall.place(), fall.size() * 1.3f, since, 3);
                light.ground(Light.GROUND, fall.place(), fall.size() * 1.5f, 0.4f, EMBER, left, 4);
                light.round(Light.GUST, fall.place(), 9 * ramp(since, 0, 6), up -> fall.size() * (0.5f + 0.9f * ramp(since, 0, 9)) * (1 - 0.3f * up), scene.deep(), fade(since, 0, 12), 5);
            }
            for (Mark wave : scene.marks().subList(1, scene.marks().size())) {
                wave(scene, light, wave, time);
            }
        }

        private static void leap(ArtScene scene, ArtLight light, float time) {
            float shown = during(time, 7, 26, 5);
            light.line(Light.CUT, scene.origin(), up(scene.origin(), 34 * ramp(time, 8, 12)), 0.9f, scene.deep(), shown, 7);
            light.ground(Light.SHOCK, scene.origin(), 6 * ramp(time, 8, 12), 0, scene.bright(), shown, 8);
        }

        private static void wave(ArtScene scene, ArtLight light, Mark wave, float time) {
            float since = time - wave.at();
            float shown = ramp(since, 0, 2) * (1 - ramp(time, wave.until() - 5, 6));
            if (shown < 0.01f) {
                return;
            }
            float far = Mth.lerp(Math.min(1, since / (wave.until() - wave.at())), wave.size(), wave.length());
            int points = Math.round(POINTS * far) + 8;
            for (int i = 0; i < points; i++) {
                float angle = Mth.TWO_PI * i / points + wave.index();
                Vec3 out = around(angle, 1);
                Vec3 along = out.scale(0.5).add(UP).normalize();
                Vec3 foot = wave.place().add(out.scale(far));
                light.pikes(Model.PIKE, foot.subtract(along.scale(WarPikes.HIGH * POINT * (0.45 + 0.2 * Mth.sin(time * 0.9f + i * 2.4f)))), along, out, POINT, scene.deep(), 1, shown);
            }
            flames(light, wave.place(), far, FIRE, scene.deep(), shown, wave.index());
            light.ring(wave.place(), far, 0.16f, scene.bright(), shown);
            light.ground(Light.SHOCK, wave.place(), far * 1.06f, 0, scene.deep(), shown, wave.index());
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark fall = scene.marks().get(SkySpearShape.FALL);
            if (time == 9) {
                scene.sound(scene.origin(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 4, 0.6f);
                scene.quake(scene.origin(), 2.4f);
                scene.tremble(0.4f);
            }
            if (time == fall.from()) {
                scene.sound(fall.place(), SoundEvents.BELL_RESONATE, 5, 0.6f);
            }
            if (time == fall.at() - SkySpearShape.FALLS) {
                scene.sound(fall.place(), SoundEvents.TRIDENT_THROW.value(), 6, 0.4f);
            }
            if (time == fall.at()) {
                scene.sound(fall.place(), SoundEvents.TRIDENT_THUNDER.value(), 6, 0.7f);
                scene.sound(fall.place(), SoundEvents.GENERIC_EXPLODE.value(), 6, 0.5f);
                scene.quake(fall.place(), fall.size() * 1.2f);
                scene.tremble(1);
                scatter(scene, fall.place(), fall.size(), 60, 0.7);
            }
            for (Mark wave : scene.marks().subList(1, scene.marks().size())) {
                if (time == wave.at()) {
                    scene.sound(wave.place(), SoundEvents.FIRECHARGE_USE, 4, 0.5f);
                    scene.tremble(0.5f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the dragon let loose
    /** It comes out of his spear, goes round the whole field and dives on them. What burns behind it is what hurts. */
    private static final class LivingDragon implements ArtPainter {
        private static final float SIZE = 1.5f;
        /** Its way is bent over this length on both sides of each place, in blocks: it never turns at once. */
        private static final float SUPPLE = 2.2f;
        private static final float COMES = 3;
        private static final float FADES = 14;
        /** Between two tongues of fire, in blocks. */
        private static final float TONGUES = 1.1f;
        private static final float FLARES = 9;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.5f * during(time, 0, scene.length(), 16);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Track flight = scene.tracks().getFirst();
            float[] gone = lengths(flight.points());
            float head = length(gone, time);
            float shown = ramp(time, 0, 5) * (1 - ramp(time, flight.until() - FADES, FADES));
            light.dragon(behind -> supple(flight.points(), gone, head - RedDragon.drawn(behind)),
                    behind -> RedDragon.thick(behind) * Mth.clamp((head - RedDragon.drawn(behind)) / COMES, 0, 1), SIZE, RedDragon.LACQUER, RedDragon.GOLD, shown, 5);
            for (Mark dive : scene.marks()) {
                if (!scene.isVague(dive)) {
                    scene.announceStrip(light, dive, time);
                    fire(scene, light, dive, flight, time);
                }
            }
        }

        /** The strip burns from where it came down, and dies out all at once: its edge is where it hurts. */
        private static void fire(ArtScene scene, ArtLight light, Mark dive, Track flight, float time) {
            Vec3 head = flight.at(time);
            float over = time < dive.at() ? 0 : (float) Mth.clamp(head.subtract(dive.place()).dot(dive.way()), 0, dive.length());
            float lit = time > dive.at() + FLARES * 2 ? dive.length() : over;
            float shown = 1 - ramp(time, dive.until() - 8, 8);
            if (lit < 0.2f || shown < 0.01f) {
                return;
            }
            float flares = fade(time, dive.at() + FLARES, FLARES * 2);
            light.lying(Light.GROUND, dive.place(), dive.way(), lit, dive.size() * 0.9f, 0, EMBER, 0.9f * shown, dive.index());
            Vec3 side = aside(dive.way());
            for (int i = 0; i * TONGUES < lit; i++) {
                Vec3 foot = dive.place().add(dive.way().scale(i * TONGUES)).add(side.scale(0.6 * Mth.sin(i * 2.4f)));
                float high = 1.2f + 0.4f * Mth.sin(i * 1.7f) + 1.8f * flares;
                light.upright(Light.FLAME, foot, 1.5f, high, i % 3 == 0 ? EMBER : scene.deep(), shown, i);
            }
            float since = time - dive.at();
            for (int i = 0; i < 3; i++) {
                float own = (since - 4 - 3 * i) / FLARES;
                if (own > 0 && own < 1) {
                    float half = 1.6f + 3 * Mth.sqrt(own);
                    light.quad(Light.SHOCK, up(dive.place().add(dive.way().scale(dive.length() * (0.2 + 0.3 * i))), 1.3), side.scale(half), UP.scale(half), i % 2 == 0 ? EMBER : scene.deep(), 1 - own, i);
                }
            }
        }

        /** How far it has flown at each place of its way. */
        private static float[] lengths(List<Vec3> points) {
            float[] gone = new float[points.size()];
            for (int i = 1; i < gone.length; i++) {
                gone[i] = gone[i - 1] + (float) points.get(i).distanceTo(points.get(i - 1));
            }
            return gone;
        }

        private static float length(float[] gone, float time) {
            int tick = Mth.clamp((int) time, 0, gone.length - 2);
            return Mth.lerp(Mth.clamp(time - tick, 0, 1), gone[tick], gone[tick + 1]);
        }

        private static Vec3 supple(List<Vec3> points, float[] gone, float far) {
            return on(points, gone, far - SUPPLE).add(on(points, gone, far).scale(2)).add(on(points, gone, far + SUPPLE)).scale(0.25);
        }

        private static Vec3 on(List<Vec3> points, float[] gone, float far) {
            int low = 0;
            int high = gone.length - 1;
            while (high - low > 1) {
                int middle = (low + high) / 2;
                if (gone[middle] <= far) {
                    low = middle;
                } else {
                    high = middle;
                }
            }
            return points.get(low).lerp(points.get(high), Mth.clamp((far - gone[low]) / Math.max(1e-4f, gone[high] - gone[low]), 0, 1));
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Track flight = scene.tracks().getFirst();
            if (time == 1) {
                scene.sound(scene.origin(), SoundEvents.ENDER_DRAGON_GROWL, 6, 0.8f);
                scene.tremble(0.5f);
            }
            if (time % 12 == 0 && time < flight.until()) {
                scene.sound(flight.at(time), SoundEvents.ENDER_DRAGON_FLAP, 3, 0.7f);
            }
            for (Mark dive : scene.marks()) {
                if (time == dive.from() + 2) {
                    scene.sound(flight.at(time), SoundEvents.ENDER_DRAGON_GROWL, 4, 1.3f);
                }
                if (time > dive.at() + 3 && time < dive.at() + 16 && time % 4 == 0) {
                    Vec3 under = dive.place().add(dive.way().scale(Mth.clamp(flight.at(time).subtract(dive.place()).dot(dive.way()), 0, dive.length())));
                    scene.quake(under, 1.8f);
                    scene.sound(under, SoundEvents.FIRECHARGE_USE, 3, 0.6f);
                    scene.tremble(0.45f);
                    scatter(scene, under, 2, 8, 0.4);
                }
            }
        }
    }
}
