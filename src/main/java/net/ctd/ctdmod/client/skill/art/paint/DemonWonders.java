package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.burst;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.drawnIn;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.IronBrush;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.shape.BlackSunShape;
import net.ctd.ctdmod.skill.art.shape.EclipseShape;
import net.ctd.ctdmod.skill.art.shape.LastLightShape;
import net.ctd.ctdmod.skill.art.shape.ThroneShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What the Heavenly Demon does with black fire and with the light: he lays the one, and takes the other away. */
public final class DemonWonders {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "soot_trail", new Soot(),
            "black_sun", new BlackSun(),
            "throne_claims", new Throne(),
            "last_light", new LastLight(),
            "demon_steps", new Steps(),
            "total_eclipse", new TotalEclipse());

    private static final int EMBER = 0xFF1E32;
    private static final int STONE = 0x1A1216;
    /** Share of its time that the last light takes to close: that of the data. */
    private static final float CLOSES = 0.75f;
    private static final int GOLD = 0xFFC878;
    /** In blocks from the eye: where a flame is hardly seen, and how much farther it is seen whole. */
    private static final float TOO_NEAR = 2;
    private static final float FAR_ENOUGH = 6;
    private static final float LEAST = 0.12f;

    private DemonWonders() {
    }

    // ------------------------------------------------------------------ what they share

    /** How much of a flame is seen from here: right before the eye, it would hide the one they fight. */
    private static float seen(ArtLight light, Vec3 foot) {
        return Mth.clamp((float) (light.eye().distanceTo(foot) - TOO_NEAR) / FAR_ENOUGH, LEAST, 1);
    }

    /** A tongue of night with a red edge. */
    private static void tongue(ArtScene scene, ArtLight light, Vec3 foot, float half, float high, float shown, int seed) {
        if (shown > 0.02f && high > 0.05f) {
            light.upright(Light.NIGHTFIRE, foot, half * 1.8f, high * 1.3f, scene.deep(), shown * seen(light, foot), seed);
        }
    }

    /** Black fire on a round place. */
    private static void fire(ArtScene scene, ArtLight light, Vec3 at, float radius, float high, float time, float shown, int seed) {
        light.ground(Light.SCORCH, up(at, 0.05), radius * 1.3f, seed, scene.deep(), 0.9f * shown, seed);
        light.ground(Light.GROUND, up(at, 0.07), radius * 1.15f, 0.4f * seed, scene.deep(), shown, seed);
        light.ring(up(at, 0.08), radius, 0.07f, scene.bright(), 0.7f * shown);
        // one fire, that breathes: several would hide each other
        light.upright(Light.PYRE, at, radius * 1.35f, 1.6f * high * shown * (0.9f + 0.1f * Mth.sin(time * 0.3f + seed)), scene.deep(), shown * seen(light, at), seed);
    }

    /** A pillar of black stone. @param out how much of it is out of the ground, 0 to 1 */
    private static void pillar(ArtLight light, Vec3 foot, float half, float high, float out, float shown) {
        if (out < 0.01f || shown < 0.01f) {
            return;
        }
        Vec3 low = up(foot, -high * (1 - out));
        light.bar(IronBrush.Matter.IRON, low, up(low, high), half, half * 0.82f, 8, STONE, shown);
        light.bar(IronBrush.Matter.IRON, up(low, high * 0.96), up(low, high * 1.02), half * 1.25f, half * 1.1f, 8, STONE, shown);
        light.bar(IronBrush.Matter.IRON, low, up(low, 0.5), half * 1.3f, half * 1.2f, 8, STONE, shown);
        for (int i = 1; i <= 3; i++) {
            light.ring(up(low, high * i / 4.2), half * 1.02f, 0.05f, EMBER, 0.8f * shown);
        }
    }

    /** Pieces of one that crumbles. @param since ticks */
    private static void crumbles(ArtLight light, Vec3 foot, float half, float high, float since, int seed) {
        float shown = 1 - ramp(since, 8, 12);
        for (int i = 0; i < 9 && since >= 0 && shown > 0.01f; i++) {
            float angle = i * 2.4f + seed;
            float from = high * (i + 0.5f) / 9;
            float falls = Math.max(0.2f, from - 0.045f * since * since);
            Vec3 at = foot.add(Mth.cos(angle) * 0.13 * since, falls, Mth.sin(angle) * 0.13 * since);
            Vec3 lies = new Vec3(Mth.cos(angle + since * 0.2f), Mth.sin(since * 0.25f + i), Mth.sin(angle)).normalize().scale(0.45 + 0.1 * (i % 3));
            light.bar(IronBrush.Matter.IRON, at.subtract(lies), at.add(lies), half * 0.6f, half * 0.45f, 5, STONE, shown);
        }
    }

    /** Where one is spared: the only place where some light is left. */
    private static void shelter(ArtLight light, Vec3 foot, Vec3 way, float half, float length, float shown, int seed) {
        light.lying(Light.VEIL, foot, way, length, half, 0.06f, GOLD, 0.9f * shown, seed);
        for (int side = -1; side <= 1; side += 2) {
            light.lying(Light.CUT, foot.add(Touches.aside(way).scale(side * half)), way, length, 0.09f, 0.08f, GOLD, shown, seed + side);
        }
    }

    private static void blackSun(ArtScene scene, ArtLight light, Vec3 at, float size, float time, float shown) {
        light.facing(Light.ECLIPSE, at, size, 0.008f * time, scene.deep(), shown, 1);
        light.facing(Light.ECLIPSE, at, size * 1.05f, -0.015f * time, scene.bright(), 0.4f * shown, 2);
    }

    // ------------------------------------------------------------------ the arts

    private static final class Soot implements ArtPainter {
        private static final float APART = 1.1f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.25f * during(time, 0, scene.length(), 8);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                float runs = mark.length() * ramp(time, mark.from(), Math.max(2, mark.at() - mark.from() - 3));
                float gone = 1 - ramp(time, mark.until() - 8, 8);
                light.lying(Light.INK, mark.place(), mark.way(), runs, mark.size() * 1.1f, 0.05f, scene.deep(), gone, mark.index());
                scene.announceStrip(light, mark, time);
                float since = time - mark.at();
                if (since < 0) {
                    light.facing(Light.STAR, up(mark.place().add(mark.way().scale(runs)), 0.3), 0.8f, time, scene.deep(), ramp(time, mark.from(), 3), 1);
                    continue;
                }
                light.lying(Light.GROUND, mark.place(), mark.way(), mark.length(), mark.size() * 1.4f, 0.06f, scene.deep(), gone, mark.index());
                int many = Math.round(mark.length() / APART);
                for (int i = 0; i < many; i++) {
                    float lit = ramp(since, 0.25f * i, 2) * gone;
                    float leaps = 1 + 1.6f * fade(since, 0.25f * i, 9);
                    Vec3 at = mark.place().add(mark.way().scale((i + 0.5) * APART)).add(Touches.aside(mark.way()).scale(mark.size() * 0.55 * Mth.sin(i * 2.7f)));
                    tongue(scene, light, at, 0.6f, (1.5f + 0.4f * Mth.sin(time * 0.33f + i * 1.7f)) * leaps * lit, lit, i);
                }
                light.lying(Light.CUT, mark.place(), mark.way(), mark.length(), mark.size(), 0.1f, scene.bright(), fade(since, 0, 7), 4);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark mark = scene.marks().getFirst();
            if (time == mark.from()) {
                scene.sound(mark.place(), SoundEvents.SOUL_ESCAPE.value(), 2, 0.6f);
            }
            if (time == mark.at()) {
                scene.tremble(0.45f);
                scene.sound(mark.place().add(mark.way().scale(5)), SoundEvents.FIRECHARGE_USE, 2, 0.5f);
                scene.sound(mark.place().add(mark.way().scale(5)), SoundEvents.WITHER_SHOOT, 0.7f, 0.5f);
            }
        }
    }

    private static final class BlackSun implements ArtPainter {
        private static final double HIGH = 15;
        private static final float SIZE = 6;
        private static final float PILLAR = 5.5f;
        private static final int RAYS = 14;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.8f * during(time, 0, scene.length(), 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark all = scene.marks().getFirst();
            Track course = scene.tracks().getFirst();
            float burns = during(time, all.at(), course.until(), 4);
            float shown = during(time, all.from(), course.until() + 4, 8);
            float grows = ramp(time, all.from(), all.at() - all.from());
            Vec3 under = course.at(time);
            Vec3 sun = up(under, HIGH * (0.35 + 0.65 * grows));
            blackSun(scene, light, sun, SIZE * (0.3f + 0.7f * grows) * (1 + 0.04f * Mth.sin(time * 0.6f)), time, shown);
            drawnIn(scene, light, sun, 11, time * 1.3f, shown * (1 - burns), 30);
            // all the ground burns with a light that is not one
            light.ground(Light.GROUND, up(all.place(), 0.05), all.size(), 0.004f * time, scene.deep(), 0.35f * grows * shown + 0.65f * burns, 3);
            light.ring(up(all.place(), 0.1), all.size(), 0.16f, scene.bright(), shown);
            for (int i = 0; i < RAYS; i++) {
                float angle = i * 2.4f;
                float off = all.size() * Mth.sqrt((i + 0.5f) / RAYS);
                Vec3 foot = all.place().add(off * Mth.cos(angle), 0, off * Mth.sin(angle));
                light.line(Light.CUT, sun, foot, 0.5f, scene.deep(), 0.45f * burns * (0.6f + 0.4f * Mth.sin(time * 0.8f + i)), i);
            }
            for (Mark pillar : scene.marks()) {
                if (pillar.index() < BlackSunShape.PILLARS) {
                    continue;
                }
                float out = ramp(time, pillar.from(), pillar.at() - pillar.from()) * (1 - ramp(time, pillar.until() - 10, 10));
                pillar(light, pillar.place(), pillar.size() * 0.75f, PILLAR, out, 1);
                Vec3 way = pillar.place().subtract(under).multiply(1, 0, 1).normalize();
                shelter(light, pillar.place(), way, pillar.size(), pillar.length(), shown * ramp(time, pillar.at(), 4), pillar.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark all = scene.marks().getFirst();
            Track course = scene.tracks().getFirst();
            if (time == all.from()) {
                scene.sound(all.place(), SoundEvents.WITHER_SPAWN, 1.2f, 0.5f);
                scene.tremble(0.5f);
            }
            for (Mark pillar : scene.marks()) {
                if (pillar.index() >= BlackSunShape.PILLARS && time == pillar.at()) {
                    scene.sound(pillar.place(), SoundEvents.DEEPSLATE_BREAK, 2, 0.5f);
                    scene.quake(pillar.place(), 1.4f);
                }
            }
            if (time >= all.at() && time <= course.until() && (time - all.at()) % 12 == 0) {
                scene.tremble(0.35f);
                scene.sound(course.at(time), SoundEvents.WARDEN_HEARTBEAT, 4, 0.5f);
                scene.sound(all.place(), SoundEvents.BLAZE_SHOOT, 1.5f, 0.4f);
            }
        }
    }

    /** All the fire on the ground belongs to him. */
    private static final class Throne implements ArtPainter {
        private static final float RUNS = 5;
        private static final float HIGH = 1.9f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.45f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            int claimed = 0;
            for (Mark mark : scene.marks()) {
                if (mark.index() < ThroneShape.WAYS) {
                    scene.announce(light, mark, time);
                    burst(scene, light, mark.place(), mark.size(), time - mark.at(), mark.index());
                    float shown = ramp(time, mark.at(), 4) * (1 - ramp(time, mark.until() - 4, 5));
                    fire(scene, light, mark.place(), mark.size(), HIGH, time, shown, mark.index());
                } else {
                    claimed = mark.at();
                    back(scene, light, mark, time);
                }
            }
            Vec3 master = scene.author();
            float told = during(time, 0, claimed, 8);
            light.ground(Light.SIGIL, up(master, 0.07), 3.2f, -0.03f * time, scene.deep(), told, 5);
            drawnIn(scene, light, up(master, 1.3), 7, time * 1.6f, told, 26);
            float since = time - claimed - RUNS + 1;
            burst(scene, light, master, 4, since, 3);
            light.pillar(master, 18, 1.1f, scene.deep(), fade(since, 0, 12));
        }

        private static void back(ArtScene scene, ArtLight light, Mark way, float time) {
            scene.announceStrip(light, way, time);
            float since = time - way.at() + 2;
            float head = way.length() * ramp(since, 0, RUNS);
            float tail = way.length() * ramp(since, 5, 7);
            if (since < 0 || tail >= way.length() - 0.05f) {
                return;
            }
            Vec3 from = way.place().add(way.way().scale(tail));
            light.lying(Light.INK, from, way.way(), head - tail, way.size() * 1.2f, 0.06f, scene.deep(), 1, way.index());
            light.lying(Light.CUT, from, way.way(), head - tail, way.size(), 0.1f, scene.bright(), 0.9f, way.index());
            for (float on = tail; on < head; on += 1.0f) {
                tongue(scene, light, way.place().add(way.way().scale(on)), 0.75f, 2.6f + 0.8f * Mth.sin(on * 2.1f + time), 1, (int) on);
            }
            Vec3 front = way.place().add(way.way().scale(head));
            light.facing(Light.NIGHTFIRE, up(front, 1.1), 1.7f, 0, scene.deep(), 1, way.index());
            light.facing(Light.STAR, up(front, 1.0), 1.6f, time, scene.bright(), 1, way.index());
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark fire = scene.marks().getFirst();
            Mark way = scene.marks().getLast();
            if (time == fire.at()) {
                scene.sound(fire.place(), SoundEvents.FIRECHARGE_USE, 2, 0.5f);
                scene.tremble(0.3f);
            }
            if (time == way.from() + 2) {
                scene.sound(scene.author(), SoundEvents.WITHER_AMBIENT, 2, 0.5f);
            }
            if (time == way.at()) {
                scene.tremble(0.8f);
                scene.sound(scene.author(), SoundEvents.WARDEN_SONIC_BOOM, 1.6f, 0.6f);
                scatter(scene, scene.author(), 3, 40, 0.5);
            }
        }
    }

    private static final class LastLight implements ArtPainter {
        private static final float WALL = 5;
        /** Ticks that its mark goes on after its last touch: see the shape. */
        private static final int STAYS = 12;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.9f * during(time, 0, scene.length(), 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark all = scene.marks().stream().filter(mark -> mark.index() == LastLightShape.LIGHT).findFirst().orElseThrow();
            float shown = during(time, 0, all.until() - 4, 10);
            float closes = Math.max(1, (all.until() - all.at() - STAYS) * CLOSES);
            float edge = Mth.lerp(Mth.clamp((time - all.at()) / closes, 0, 1), all.size(), all.length());
            // a round of warm light, and a wall of night that comes nearer
            light.ground(Light.SHOCK, up(all.place(), 0.06), edge * 1.1f, 0, GOLD, 0.55f * shown, 2);
            light.ring(up(all.place(), 0.1), edge, 0.22f, GOLD, shown);
            light.ring(up(all.place(), 0.12), edge + 0.5f, 0.35f, scene.deep(), shown);
            light.round(Light.NIGHT, all.place(), WALL, up -> edge + 0.9f + 0.8f * up, scene.deep(), 0.9f * shown, 4);
            int tongues = Math.round(edge * 4);
            for (int i = 0; i < tongues; i++) {
                float angle = i * Mth.TWO_PI / tongues + 0.004f * time;
                float off = edge + 0.9f + 0.4f * Mth.sin(i * 2.7f);
                tongue(scene, light, all.place().add(off * Mth.cos(angle), 0, off * Mth.sin(angle)), 0.8f, 2.4f + 0.9f * Mth.sin(time * 0.25f + i * 1.3f), shown, i);
            }
            for (Mark mark : scene.marks()) {
                if (mark != all) {
                    scene.announce(light, mark, time);
                    burst(scene, light, mark.place(), mark.size(), time - mark.at(), mark.index());
                    fire(scene, light, mark.place(), mark.size(), 1.8f, time, ramp(time, mark.at(), 4) * (1 - ramp(time, mark.until() - 10, 10)), mark.index());
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.sound(mark.place(), SoundEvents.FIRECHARGE_USE, 1.6f, 0.5f);
                }
            }
            if (time % 30 == 0) {
                scene.sound(scene.origin(), SoundEvents.WARDEN_HEARTBEAT, 4, 0.5f);
            }
        }
    }

    /** Each step is that of a giant. */
    private static final class Steps implements ArtPainter {
        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.55f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float since = time - mark.at();
                if (since < 0) {
                    continue;
                }
                float shown = 1 - ramp(since, 6, 10);
                float size = mark.size();
                // the sole of a giant, driven into the ground
                Vec3 heel = mark.place().subtract(mark.way().scale(size * 0.8));
                light.lying(Light.INK, heel, mark.way(), size * 1.6f, size * 0.42f, 0.06f, scene.deep(), shown, mark.index());
                light.lying(Light.GROUND, heel, mark.way(), size * 1.6f, size * 0.5f, 0.07f, scene.bright(), shown, mark.index());
                light.ground(Light.GROUND, up(mark.place(), 0.05), size * 1.25f, mark.index(), scene.deep(), shown, mark.index());
                light.ground(Light.RIFT, up(mark.place(), 0.08), size * 1.1f, 1.3f * mark.index(), scene.deep(), shown, mark.index());
                burst(scene, light, mark.place(), size, since, mark.index());
                float far = size * ramp(since, 0, 4);
                light.round(Light.GUST, mark.place(), 1.8f + 0.5f * mark.index(), up -> far + 0.8f * up, scene.deep(), fade(since, 0, 10), mark.index());
                int tongues = Math.round(size * 4);
                for (int i = 0; i < tongues; i++) {
                    float angle = i * Mth.TWO_PI / tongues;
                    tongue(scene, light, mark.place().add(far * Mth.cos(angle), 0, far * Mth.sin(angle)), 0.6f, (1.6f + 0.35f * mark.index()) * fade(since, 0, 13), fade(since, 0, 13), i);
                }
            }
            Track last = scene.tracks().getLast();
            float walks = during(time, scene.tracks().getFirst().from(), last.until(), 5);
            // his shadow, as high as a house, walks with him
            light.hologram(scene.body(), "martial", 0.2f, 0.3f, scene.author().subtract(scene.heading().scale(1.4)), scene.heading(), 7.5f, scene.deep(), 0.5f * walks);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.tremble(0.4f + 0.13f * mark.index());
                    scene.quake(mark.place(), mark.size() * 0.7f);
                    scatter(scene, mark.place(), mark.size(), 14 + 6 * mark.index(), 0.35);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 2, 0.75f - 0.05f * mark.index());
                    scene.sound(mark.place(), SoundEvents.RAVAGER_STEP, 3, 0.5f);
                }
            }
        }
    }

    /** Night falls; the pillars go one after the other; and then all of it burns. */
    private static final class TotalEclipse implements ArtPainter {
        private static final float PILLAR = 9;
        private static final double HIGH = 34;
        private static final float RUNS = 5;

        @Override
        public float gloom(ArtScene scene, float time) {
            Mark blaze = scene.marks().getFirst();
            return Math.max(during(time, 0, blaze.at(), 16), 0.6f * during(time, blaze.at(), scene.length(), 8));
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark blaze = scene.marks().getFirst();
            float told = during(time, blaze.from(), blaze.at(), 8);
            float since = time - blaze.at();
            float comes = ramp(time, 0, blaze.at());
            Vec3 sun = up(blaze.place(), HIGH - 14 * comes);
            float after = 1 - ramp(since, 8, 14);
            blackSun(scene, light, sun, 7 + 9 * comes * comes, time, ramp(time, 0, 12) * after);
            drawnIn(scene, light, up(sun, -3), 24, time * 1.5f, ramp(time, 10, 20) * (since < 0 ? 1 : 0), 50);
            light.ground(Light.GROUND, up(blaze.place(), 0.05), blaze.size(), 0, scene.deep(), 0.8f * told, 3);
            for (Mark pillar : scene.marks()) {
                if (pillar.index() < EclipseShape.PILLARS) {
                    continue;
                }
                boolean last = pillar.until() > blaze.at();
                if (time < pillar.until()) {
                    pillar(light, pillar.place(), pillar.size() * 0.75f, PILLAR, ramp(time, pillar.from(), pillar.at() - pillar.from()) * (last ? 1 - ramp(time, pillar.until() - 10, 10) : 1), 1);
                } else {
                    crumbles(light, pillar.place(), pillar.size() * 0.75f, PILLAR, time - pillar.until(), pillar.index());
                }
                if (last) {
                    shelter(light, pillar.place(), pillar.way(), pillar.size(), pillar.length(), Math.max(told, during(time, blaze.at(), blaze.at() + 14, 4)), pillar.index());
                    light.pillar(pillar.place().add(pillar.way().scale(pillar.length() / 2)), 14, 0.5f, GOLD, 0.8f * told);
                }
            }
            if (since >= 0) {
                blazes(scene, light, blaze, since);
            }
        }

        /** One wall of fire from the middle to the edge, and nothing else. */
        private static void blazes(ArtScene scene, ArtLight light, Mark blaze, float since) {
            float shown = 1 - ramp(since, 10, 13);
            float far = Math.min(blaze.size(), 1 + RUNS * since);
            light.ground(Light.GROUND, up(blaze.place(), 0.06), far, 0, scene.deep(), shown, 6);
            light.round(Light.FLAME, blaze.place(), 11, up -> far + 2.0f * up, scene.deep(), shown, 7);
            light.round(Light.PILLAR, blaze.place(), 7, up -> far, scene.bright(), 0.7f * shown, 8);
            light.ring(up(blaze.place(), 0.2), far, 0.5f, scene.bright(), shown);
            int tongues = 46;
            for (int i = 0; i < tongues; i++) {
                float angle = i * 2.4f;
                float off = blaze.size() * Mth.sqrt((i + 0.5f) / tongues);
                float lit = off < far ? fade(since, off / RUNS, 15) : 0;
                tongue(scene, light, blaze.place().add(off * Mth.cos(angle), 0, off * Mth.sin(angle)), 1.5f, 6.5f * lit, lit, i);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark blaze = scene.marks().getFirst();
            if (time == 0) {
                scene.sound(blaze.place(), SoundEvents.WITHER_SPAWN, 4, 0.5f);
            }
            for (Mark pillar : scene.marks()) {
                if (pillar.index() >= EclipseShape.PILLARS && (time == pillar.at() || time == pillar.until() && pillar.until() < blaze.at())) {
                    scene.sound(pillar.place(), SoundEvents.DEEPSLATE_BREAK, 3, 0.5f);
                    scene.sound(pillar.place(), SoundEvents.GENERIC_EXPLODE.value(), time == pillar.at() ? 0.6f : 1.6f, 0.6f);
                    scene.quake(pillar.place(), 2);
                    scene.tremble(0.4f);
                }
            }
            if (time < blaze.at() && (blaze.at() - time) % 14 == 0) {
                scene.sound(blaze.place(), SoundEvents.WARDEN_HEARTBEAT, 4, 0.5f + 0.4f * time / blaze.at());
            }
            if (time == blaze.at()) {
                scene.tremble(1);
                scene.quake(blaze.place(), 6);
                scatter(scene, blaze.place(), 12, 90, 0.7);
                scene.sound(blaze.place(), SoundEvents.GENERIC_EXPLODE.value(), 4, 0.5f);
                scene.sound(blaze.place(), SoundEvents.WARDEN_SONIC_BOOM, 3, 0.5f);
            }
        }
    }
}
