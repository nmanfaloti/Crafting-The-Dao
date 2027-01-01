package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.aside;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.shape.HighTideShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What the lord of the tide does: the blade is not seen, only what it leaves, and that opens later. */
public final class DongyingWonders {
    private static final float CLEAR = 1.2f;
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "sheathe", new Sheathe(),
            "rain_cuts", new RainCuts(),
            "sea_parted", new Sea(),
            "reflection", new Reflection(),
            "high_tide", new HighTide(),
            "moon_cut", new MoonCut());

    private static final int WHITE = 0xFFFFFF;
    private static final int FOAM = 0xEAF6FF;

    private DongyingWonders() {
    }

    /** A hair of light that waits in the air. */
    /** 0 when the eye is right on a sheet of light that lies at this height, 1 from {@link #CLEAR} on: seen along itself, it would fill the screen. */
    private static float clear(ArtLight light, double height) {
        return Mth.clamp((float) Math.abs(light.eye().y - height) / CLEAR, 0, 1);
    }

    private static void thread(ArtLight light, Vec3 from, Vec3 to, float shown, int rgb, int seed) {
        light.line(Light.CUT, from, to, 0.10f, WHITE, shown, seed);
        light.line(Light.CUT, from, to, 0.38f, rgb, 0.60f * shown, seed + 1);
    }

    /** The cut opens: a lens of light over the ground, water thrown on both sides. @param since ticks since it opened */
    private static void opens(ArtScene scene, ArtLight light, Mark mark, float since, float high) {
        float shown = since < 0 ? 0 : 1 - ramp(since, 4, 8);
        if (shown < 0.01f) {
            return;
        }
        float wide = mark.size() * (0.5f + 0.9f * ramp(since, 0, 4));
        Vec3 along = mark.way().scale(mark.length() / 2);
        Vec3 middle = mark.place().add(along);
        light.lying(Light.CUT, mark.place(), mark.way(), mark.length(), wide, 0.10f, scene.bright(), shown, mark.index());
        light.lying(Light.RIFT, mark.place(), mark.way(), mark.length(), wide * 1.2f, 0.05f, scene.deep(), shown, mark.index());
        light.quad(Light.CUT, up(middle, 1.1), aside(mark.way()).scale(wide), along, scene.bright(), shown, mark.index() + 1);
        // it stands over the ground as a blade would, and is brightest where it began
        light.quad(Light.SLASH, up(middle, high / 2), UP.scale(high / 2), along, scene.deep(), shown, mark.index() + 2);
        light.line(Light.CUT, up(mark.place(), 1.1), up(mark.place().add(along.scale(2)), 1.1), 0.55f * (1 - 0.6f * ramp(since, 0, 6)), WHITE, shown, mark.index() + 3);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 out = aside(mark.way()).scale(side * (wide + 0.12 * since));
            light.quad(Light.SURF, up(middle.add(out), 0.7), out.normalize().scale(0.4).add(0, 0.7, 0), along, FOAM, 0.55f * shown, mark.index() + 5 + side);
        }
    }

    private static void splash(ArtScene scene, Mark mark) {
        for (int i = 0; i < 9; i++) {
            scene.petals().fling(up(mark.place().add(mark.way().scale(mark.length() * (i + 0.5) / 9)), 0.4), UP.scale(0.22), 0.16);
        }
    }

    // ------------------------------------------------------------------ the blade goes home

    /** They pass, and nothing is seen but a hair of light. The click of the guard, and all of it opens. */
    private static final class Sheathe implements ArtPainter {
        private static final float HIGH = 4;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.45f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                for (int i = 0; i < 3; i++) {                       // what is left of them on the way
                    float left = fade(time, track.from() + i, 9);
                    if (time >= track.from() + i && left > 0) {
                        light.hologram(scene.body(), "martial", 1, 1, track.at(track.from() + i * (track.until() - track.from()) / 3f), track.way(), ArtLight.BODY_HIGH, scene.deep(), 0.55f * left);
                    }
                }
            }
            for (Mark mark : scene.marks()) {
                if (time < mark.from() || scene.isVague(mark)) {
                    continue;
                }
                float drawn = ramp(time, mark.from(), 4);
                float waits = during(time, mark.from(), mark.at() + 2, 2);
                float beats = 0.75f + 0.25f * Mth.sin(time * 0.6f + mark.index());
                Vec3 to = mark.place().add(mark.way().scale(mark.length() * drawn));
                thread(light, up(mark.place(), 1.15), up(to, 1.0), waits, scene.bright(), mark.index());
                // where it will open, for who looks at the ground
                Vec3 edge = aside(mark.way()).scale(mark.size());
                float told = waits * beats;
                light.line(Light.CUT, up(mark.place().add(edge), 0.08), up(to.add(edge), 0.08), 0.07f, scene.bright(), told, 1);
                light.line(Light.CUT, up(mark.place().subtract(edge), 0.08), up(to.subtract(edge), 0.08), 0.07f, scene.bright(), told, 2);
                light.lying(Light.GROUND, mark.place(), mark.way(), mark.length() * drawn, mark.size() * 1.2f, 0.04f, scene.deep(), 0.8f * told, 3);
                opens(scene, light, mark, time - mark.at(), HIGH);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Track track : scene.tracks()) {
                if (time == track.from()) {
                    scene.sound(track.at(time), SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, 1.8f);
                }
            }
            Mark last = scene.marks().getLast();
            if (time == last.at() - 4) {
                scene.sound(scene.author(), SoundEvents.IRON_TRAPDOOR_CLOSE, 2, 1.9f);
            }
            if (time == last.at()) {
                scene.marks().forEach(mark -> splash(scene, mark));
                scene.tremble(0.7f);
                scene.sound(last.place(), SoundEvents.AMETHYST_CLUSTER_BREAK, 3, 1.3f);
                scene.sound(last.place(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, 1.2f);
                scene.sound(last.place(), SoundEvents.PLAYER_ATTACK_CRIT, 2.5f, 0.6f);
            }
        }
    }

    // ------------------------------------------------------------------ the rain

    /** Rain falls, and each cut stops some of it in the air, until all of them open. */
    private static final class RainCuts implements ArtPainter {
        private static final int DROPS = 60;
        private static final float HIGH = 4.6f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.5f * during(time, 0, scene.length(), 8);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark first = scene.marks().getFirst();
            float radius = first.length() / 2;
            Vec3 middle = first.place().add(first.way().scale(radius));
            float all = scene.isVague(first) ? 0 : during(time, 0, scene.length(), 7);
            light.ground(Light.GROUND, middle, radius, 0, scene.deep(), 0.5f * all, 2);
            for (int i = 0; i < DROPS; i++) {
                // the drops hang still once the cuts are about to open
                float way = Mth.frac(Math.min(time, first.at() - 8) * 0.085f + i * 0.618f);
                float angle = i * 2.4f;
                float far = radius * Mth.sqrt((i + 0.5f) / DROPS);
                Vec3 at = middle.add(far * Mth.cos(angle), 9 * (1 - way), far * Mth.sin(angle));
                light.line(Light.SPARK, up(at, 1.1), at, 0.035f, scene.bright(), 0.7f * all, i);
                light.ground(Light.SHOCK, middle.add(far * Mth.cos(angle), 0, far * Mth.sin(angle)), 0.5f * way, 0, scene.deep(), 0.6f * all * (1 - way), i);
            }
            for (Mark mark : scene.marks()) {
                if (time < mark.from() || scene.isVague(mark)) {
                    continue;
                }
                float waits = during(time, mark.from(), mark.at() + 2, 2);
                float tilt = 0.8f * Mth.sin(mark.index() * 2.6f);
                Vec3 to = mark.place().add(mark.way().scale(mark.length() * ramp(time, mark.from(), 3)));
                thread(light, up(mark.place(), 1.4 - tilt), up(to, 1.4 + tilt), waits, scene.bright(), mark.index());
                light.lying(Light.CUT, mark.place(), mark.way(), mark.length(), mark.size(), 0.06f, scene.deep(), 0.75f * waits, mark.index());
                opens(scene, light, mark, time - mark.at(), HIGH);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from()) {
                    scene.sound(mark.place(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 1.5f + 0.05f * mark.index());
                }
            }
            Mark last = scene.marks().getLast();
            if (time % 5 == 0 && time < last.at() - 8) {
                scene.sound(last.place(), SoundEvents.WEATHER_RAIN, 0.8f, 1.2f);
            }
            if (time == last.at()) {
                scene.marks().forEach(mark -> splash(scene, mark));
                scene.tremble(0.6f);
                scene.sound(last.place(), SoundEvents.AMETHYST_CLUSTER_BREAK, 3, 1.5f);
                scene.sound(last.place(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, 1);
            }
        }
    }

    // ------------------------------------------------------------------ the sea

    /** The sea stands up, and is cut from its foot to its crest: a lane of moonlight goes through it. */
    private static final class Sea implements ArtPainter {
        private static final float HIGH = 8.5f;
        private static final float OPENS = 0.35f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.6f * during(time, 0, scene.length() + 8, 14);
        }

        @Override
        public int stays() {
            return 12;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                Mark lane = scene.marks().stream().filter(mark -> mark.index() == track.index()).findFirst().orElseThrow();
                if (scene.isVague(lane) || time < lane.from()) {
                    continue;
                }
                float told = during(time, lane.from(), lane.until(), 5);
                light.lying(Light.GROUND, lane.place(), lane.way(), lane.length(), lane.size() * 1.3f, 0.03f, FOAM, 0.7f * told, 1);
                for (int side = -1; side <= 1; side += 2) {
                    light.lying(Light.CUT, lane.place().add(aside(lane.way()).scale(side * lane.size())), lane.way(), lane.length(), 0.09f, 0.06f, WHITE, told, 2);
                }
                float speed = lane.length() / Math.max(1, lane.until() - lane.at());
                float rise = ramp(time, lane.from(), Math.max(4, track.from() - lane.from()));
                float falls = ramp(time, lane.until() - 3, 10);
                float shown = Math.min(1, rise * 2) * (1 - falls);
                if (shown < 0.01f) {
                    continue;
                }
                Vec3 at = track.points().getFirst().add(track.way().scale(Mth.clamp((time - lane.at()) * speed, 0, lane.length())));
                Vec3 aside = Touches.aside(track.way());
                double on = lane.place().subtract(track.points().getFirst()).dot(aside);
                float high = HIGH * rise * (1 - 0.75f * falls);
                half(scene, light, at, track, aside, -track.size(), on - lane.size(), high, shown, time);
                half(scene, light, at, track, aside, on + lane.size(), track.size(), high, shown, time);
                // the blade that went through it
                float cut = fade(time, track.from(), 8);
                light.quad(Light.CUT, up(at.add(aside.scale(on)), HIGH / 2), aside.scale(lane.size() * OPENS), UP.scale(HIGH * 0.8), WHITE, cut, 3);
            }
        }

        private static void half(ArtScene scene, ArtLight light, Vec3 at, Track track, Vec3 aside, double from, double to, float high, float shown, float time) {
            double wide = (to - from) / 2;
            if (wide < 0.2) {
                return;
            }
            Vec3 middle = at.add(aside.scale((from + to) / 2));
            for (int i = 2; i >= 0; i--) {
                float own = high * (1 - 0.16f * i) * (1 + 0.06f * Mth.sin(time * 0.3f + i));
                Vec3 slope = UP.scale(own / 2).add(track.way().scale(own * (0.10 + 0.14 * (2 - i))));
                light.quad(Light.SURF, middle.subtract(track.way().scale(1.5 * i)).add(slope), aside.scale(wide * 1.05), slope, scene.deep(), shown, i * 3);
            }
            int claws = Math.max(2, (int) (wide * 1.2));
            for (int i = 0; i < claws; i++) {
                double off = (2.0 * i / (claws - 1) - 1) * wide;
                Vec3 top = up(middle, high * (0.96 - 0.10 * Math.abs(Mth.sin(i * 1.7f)))).add(track.way().scale(high * 0.72)).add(aside.scale(off));
                float curl = 0.9f + 0.35f * Mth.sin(time * 0.35f + i * 1.3f);
                light.line(Light.SPARK, top, top.add(track.way().scale(1.1 * curl)).add(0, -1.1 * curl, 0), 0.5f, FOAM, shown, i);
            }
            light.lying(Light.SHOCK, middle.subtract(track.way().scale(2)), track.way(), 6, (float) wide * 1.1f, 0, scene.bright(), 0.7f * shown, 1);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark lane : scene.marks()) {
                Vec3 heart = scene.origin().lerp(lane.place(), 0.5);
                if (time == lane.from()) {
                    scene.sound(heart, SoundEvents.CONDUIT_ACTIVATE, 3, 0.5f);
                }
                if (time == lane.at()) {
                    scene.sound(heart, SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.7f);
                }
                if (time >= lane.at() && time <= lane.until() && (time - lane.at()) % 7 == 0) {
                    scene.tremble(0.35f);
                    scene.sound(lane.place().add(lane.way().scale(lane.length() * (time - lane.at()) / Math.max(1, lane.until() - lane.at()))), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.4f, 0.5f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the reflection

    /** Their own image stands head down under the water, and draws while they do not move. */
    private static final class Reflection implements ArtPainter {
        private static final float HIGH = 2.4f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.4f * during(time, 0, scene.length(), 8);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (time < mark.from() || scene.isVague(mark)) {
                    continue;
                }
                float shown = during(time, mark.from(), mark.until(), 3);
                float wind = ramp(time, mark.from(), mark.at() - mark.from());
                float cut = ramp(time, mark.at() - 1, 3);
                // it stands on the ground as they would, paler than them, over a disc of still water
                light.ground(Light.FULLMOON, up(mark.place(), 0.04), 2.2f * ramp(time, mark.from(), 6), 0, scene.deep(), 0.8f * shown, mark.index());
                for (int i = 0; i < 3; i++) {
                    float out = Mth.frac(time * 0.05f + i / 3f);
                    light.ring(up(mark.place(), 0.05), 0.4f + 3 * out, 0.05f, scene.bright(), shown * (1 - out));
                }
                light.hologram(scene.body(), "martial", wind, cut, mark.place(), mark.way(), ArtLight.BODY_HIGH * 1.15f, scene.bright(), 0.9f * shown);
                scene.announceStrip(light, mark, time);
                opens(scene, light, mark, time - mark.at(), HIGH);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from()) {
                    scene.sound(mark.place(), SoundEvents.AMETHYST_BLOCK_RESONATE, 2.5f, 0.7f);
                }
                if (time == mark.at()) {
                    splash(scene, mark);
                    scene.sound(mark.place(), SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.9f);
                    scene.sound(mark.place(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, 1.3f);
                    scene.tremble(0.35f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the tide

    /** Water over all the ground, mist on it, rocks that shine, and a cut that runs from one side to the other. */
    private static final class HighTide implements ArtPainter {
        private static final float LEVEL = 0.15f;
        /** Ticks that the light of a cut takes to go through the whole of it. */
        private static final float GOES = 5;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.55f * during(time, 0, scene.length(), 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark any = scene.marks().stream().filter(mark -> mark.index() < HighTideShape.ROCKS).findFirst().orElseThrow();
            Vec3 middle = any.place().add(any.way().scale(any.size()));
            float comes = during(time, 0, scene.length(), 12);
            float level = LEVEL * comes;
            light.ground(Light.GROUND, up(middle, level), any.size() * 1.1f, 0.004f * time, scene.deep(), 0.8f * comes * clear(light, middle.y + level), 1);
            for (int i = 0; i < 6; i++) {
                float in = 1 - Mth.frac(time * 0.012f + i / 6f);
                light.ring(up(middle, level + 0.02), any.size() * in, 0.10f, FOAM, 0.55f * comes * Mth.sin(in * Mth.PI));
            }
            for (Mark mark : scene.marks()) {
                if (mark.index() >= HighTideShape.ROCKS) {
                    rock(scene, light, mark, time);
                } else {
                    cut(scene, light, mark, time, level);
                }
            }
        }

        private static void rock(ArtScene scene, ArtLight light, Mark mark, float time) {
            float out = ramp(time, mark.from(), 12) * (1 - ramp(time, mark.until() - 6, 8));
            if (out < 0.01f) {
                return;
            }
            boolean sinks = mark.until() < scene.length();
            float trembles = sinks && time > mark.until() - 14 ? 0.5f + 0.5f * Mth.sin(time * 2.2f) : 1;
            light.ring(up(mark.place(), LEVEL + 0.05), mark.size(), 0.12f, 0xFFD98A, out * trembles);
            light.ground(Light.FULLMOON, up(mark.place(), LEVEL + 0.04), mark.size() * 1.1f, 0, 0xFFE6B0, 0.9f * out * trembles, mark.index());
            light.pillar(mark.place(), 3.2f, mark.size() * 0.7f, 0xFFD98A, 0.30f * out * trembles);
        }

        private static void cut(ArtScene scene, ArtLight light, Mark mark, float time, float level) {
            float told = during(time, mark.from(), mark.at() + 2, 4);
            Vec3 side = aside(mark.way());
            // it comes out of the mist on that side
            for (int i = -3; i <= 3 && told > 0.01f; i++) {
                Vec3 from = up(mark.place().add(side.scale(i * mark.size() * 0.28)), level + 0.5);
                light.line(Light.SPARK, from, from.add(mark.way().scale(5 + 2 * Mth.sin(time * 0.3f + i))), 0.22f, FOAM, 0.8f * told, i);
            }
            float since = time - mark.at() + GOES / 2;
            float shown = since < 0 ? 0 : 1 - ramp(since, GOES, 8);
            if (shown > 0.01f) {
                Vec3 on = up(mark.place().add(mark.way().scale(mark.length() * Math.min(1, since / GOES))), level + 0.35);
                light.line(Light.CUT, on.subtract(side.scale(mark.size())), on.add(side.scale(mark.size())), 0.35f, WHITE, shown, 1);
                light.line(Light.CUT, on.subtract(side.scale(mark.size())), on.add(side.scale(mark.size())), 1.1f, scene.bright(), 0.6f * shown, 2);
                light.quad(Light.CUT, up(mark.place().add(mark.way().scale(mark.length() / 2)), level + 0.3), side.scale(mark.size()), mark.way().scale(mark.length() / 2), scene.deep(), 0.7f * shown * clear(light, mark.place().y + level + 0.3), 3);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (mark.index() >= HighTideShape.ROCKS) {
                    if (time == mark.until() - 6 && mark.until() < scene.length()) {
                        scene.sound(mark.place(), SoundEvents.PLAYER_SPLASH, 2, 0.5f);
                        scatter(scene, mark.place(), mark.size(), 14, 0.25);
                    }
                    continue;
                }
                Vec3 middle = mark.place().add(mark.way().scale(mark.size()));
                if (time == mark.from()) {
                    scene.sound(middle, SoundEvents.CONDUIT_AMBIENT, 3, 0.6f);
                }
                if (time == mark.at()) {
                    scene.tremble(0.5f);
                    scene.sound(middle, SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.6f);
                    scene.sound(middle, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.5f, 0.8f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the moon

    /** A moon rises before all, one line goes through the world, high or low; then the moon is in two halves that slide apart. */
    private static final class MoonCut implements ArtPainter {
        private static final float MOON = 11;
        private static final float FAR = 34;
        private static final float UP_THERE = 17;
        /** Over that, a line goes over whoever crouches. */
        private static final float WAIST = 1;
        private static final int LOW = 0xFF6A5C;
        private static final float ARENA = 25;
        private static final int SIGNS = 18;
        /** Share of its light a cut keeps for who has it before their very eyes. */
        private static final float LEAST = 0.35f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.75f * during(time, 0, scene.length(), 16);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            List<Mark> marks = scene.marks();
            Mark last = marks.getLast();
            float shown = during(time, 0, scene.length(), 14);
            Vec3 heart = up(scene.origin().add(scene.heading().scale(FAR)), UP_THERE);
            float halves = ramp(time, last.at() + 4, 18);
            if (halves <= 0) {
                light.facing(Light.FULLMOON, heart, MOON, 0, scene.bright(), shown, 1);
            } else {
                // two moons, each fading where the other is left: they slide along the cut
                Vec3 slides = scene.aside().add(0, 0.25, 0).normalize().scale(3.2 * halves);
                light.facing(Light.FULLMOON, heart.add(slides).add(0, 1.2 * halves, 0), MOON * 0.94f, 0, scene.bright(), 0.6f * shown, 1);
                light.facing(Light.FULLMOON, heart.subtract(slides).subtract(0, 1.2 * halves, 0), MOON * 0.94f, 0, scene.deep(), 0.6f * shown, 2);
            }
            Vec3 across = scene.aside().add(0, 0.25, 0).normalize().scale(MOON * 1.7);
            light.line(Light.CUT, heart.subtract(across), heart.add(across), 0.35f, WHITE, during(time, last.at(), last.until(), 3), 3);
            marks.forEach(mark -> line(scene, light, mark, time));
        }

        private static void line(ArtScene scene, ArtLight light, Mark mark, float time) {
            if (time < mark.from()) {
                return;
            }
            boolean high = mark.length() > WAIST;
            int rgb = high ? scene.bright() : LOW;
            float told = during(time, mark.from(), mark.at() + 2, 4);
            float come = ramp(time, mark.from(), mark.at() - mark.from());
            // the height it will go at, all around: blue over the heads, red at the feet
            for (int i = 0; i < 5; i++) {
                float far = 3 + 5 * i;
                light.ring(up(mark.place(), mark.length()), far, 0.16f + 0.12f * come, rgb, told * (0.55f + 0.45f * come));
            }
            light.ground(Light.GROUND, up(mark.place(), 0.05), ARENA, 0, rgb, told * (0.3f + 0.5f * come), 4);
            for (int i = 0; i < SIGNS; i++) {
                Vec3 on = up(mark.place().add(mark.way().yRot(i * Mth.TWO_PI / SIGNS).scale(5 + 6 * (i % 3))), mark.length());
                double points = high ? -1 : 1;                      // down to crouch, up to jump
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 foot = on.subtract(0, points * 0.9, 0).add(aside(mark.way().yRot(i * Mth.TWO_PI / SIGNS)).scale(0.65 * side));
                    light.line(Light.CUT, foot, on, 0.20f, rgb, told, i);
                }
            }
            float since = time - mark.at();
            float shown = since < 0 ? 0 : 1 - ramp(since, 5, 12);
            if (shown > 0.01f) {
                float far = mark.size() * ramp(since, -1, 4);
                float seen = shown * Math.max(LEAST, clear(light, mark.place().y + mark.length()));
                light.ground(Light.SHOCK, up(mark.place(), mark.length()), far * 1.1f, 0, WHITE, seen, 1);
                light.ring(up(mark.place(), mark.length()), far, 0.35f, WHITE, shown);
                // one blade that goes round all of it, at that height and no other
                float turned = Mth.TWO_PI * ramp(since, -1, 4);
                light.sweep(up(mark.place(), mark.length()), mark.way(), aside(mark.way()), 1, ARENA, 0, turned, rgb, seen, 2);
                light.sweep(up(mark.place(), mark.length() + 0.04), mark.way(), aside(mark.way()), ARENA * 0.6f, ARENA, 0, turned, WHITE, seen, 3);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                boolean high = mark.length() > WAIST;
                if (time == mark.from()) {
                    // one also hears which it is
                    scene.sound(mark.place(), high ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.BELL_BLOCK, 4, high ? 1.8f : 0.5f);
                }
                if (time == mark.at()) {
                    scene.tremble(1);
                    scene.sound(mark.place(), SoundEvents.PLAYER_ATTACK_SWEEP, 4, 0.5f);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_THUNDER.value(), 3, 1.6f);
                    scatter(scene, mark.place(), 14, 40, 0.3);
                }
                if (mark == scene.marks().getLast() && time == mark.at() + 5) {
                    scene.sound(mark.place(), SoundEvents.AMETHYST_CLUSTER_BREAK, 4, 0.5f);
                }
            }
        }
    }
}
