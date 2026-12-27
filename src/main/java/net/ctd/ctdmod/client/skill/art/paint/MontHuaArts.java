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

/** Mount Hua: plum blossoms, pink and purple. */
public final class MontHuaArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "plum_gale", new PlumGale(),
            "twenty_four_blossoms", new Blossoms(),
            "petal_burst", new PetalBurst(),
            "crimson_dawn", new CrimsonDawn(),
            "ten_thousand_trees", new Forest(),
            "plum_immortal", new GiantStroke(25, 40, 13, Light.PETAL));

    private MontHuaArts() {
    }

    /** A whirlwind of petals that walks. */
    private static final class PlumGale implements ArtPainter {
        private static final float HIGH = 6.5f;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                float shown = isUnderWay(track, time, 10) ? shown(track, time, 10) : 0;
                if (shown > 0.01f) {
                    Vec3 at = track.at(time);
                    float size = track.size();
                    light.ground(Light.GROUND, at, size * 1.5f, time * 0.05f, scene.deep(), 0.8f * shown, 1);
                    light.ground(Light.SHOCK, at, size * (1.6f - 0.7f * Mth.frac(time * 0.09f)), 0, scene.bright(), 0.6f * shown, 2);
                    for (int i = 0; i < 3; i++) {
                        float own = 1 - 0.27f * i;
                        int which = i;
                        light.leaning(Light.GUST, at, HIGH * (0.8f + 0.2f * own) * (0.4f + 0.6f * shown), up -> size * own * (0.55f + 1.15f * up * up),
                                up -> new org.joml.Vector3f(0.55f * up * Mth.sin(time * 0.21f + 3 * up + which), 0, 0.55f * up * Mth.cos(time * 0.17f + 3 * up + which)),
                                i == 1 ? scene.bright() : scene.deep(), 0.85f * shown, i);
                    }
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Track track : scene.tracks()) {
                if (time >= track.from() && time <= track.until()) {
                    Vec3 at = track.at(time);
                    for (int i = 0; i < 9; i++) {
                        double angle = scene.petals().draw() * Mth.TWO_PI;
                        double up = scene.petals().draw();
                        double far = track.size() * (0.4 + 0.9 * up * up);
                        scene.petals().fling(at.add(Math.cos(angle) * far, up * HIGH, Math.sin(angle) * far), new Vec3(-Math.sin(angle), 0.35, Math.cos(angle)).scale(0.32), 0.05);
                    }
                    if ((time - track.from()) % 8 == 0) {
                        scene.sound(at, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 0.55f);
                        scene.sound(at, SoundEvents.CHERRY_LEAVES_BREAK, 2, 0.7f);
                    }
                }
                if (time == track.until()) {
                    scene.petals().burst(up(track.at(time), 3), 90, 0.5);
                    scene.sound(track.at(time), SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.4f, 1.2f);
                }
            }
        }
    }

    /** Flowers as wide as a cart open one after the other, and each is a blow. */
    private static final class Blossoms implements ArtPainter {
        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.35f * during(time, 0, scene.length(), 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float bud = ramp(time, mark.from(), mark.at() - mark.from());
                float open = ramp(time, mark.at(), 3);
                float shown = 1 - ramp(time, mark.at() + 7, 11);
                if (bud > 0 && shown > 0) {
                    float turn = mark.index() * 1.3f + 0.02f * time;
                    Vec3 at = up(mark.place(), 0.15 + 0.9 * open);
                    light.ground(Light.FLOWER, at, mark.size() * (0.45f * bud + 0.95f * open), turn, scene.deep(), shown * (0.5f * bud + 0.5f * open), mark.index());
                    light.ground(Light.FLOWER, up(at, 0.45 * open), mark.size() * 0.8f * open, turn + 0.63f, scene.bright(), shown * open, mark.index());
                    light.pillar(mark.place(), 7 * open, 0.6f, scene.bright(), fade(time, mark.at(), 9));
                    burst(scene, light, mark.place(), mark.size(), time - mark.at(), mark.index());
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (mark.at() == time) {
                    scatter(scene, mark.place(), mark.size(), 14, 0.22);
                    scene.sound(mark.place(), SoundEvents.CHERRY_LEAVES_BREAK, 2, 0.6f);
                    scene.sound(mark.place(), SoundEvents.AMETHYST_BLOCK_CHIME, 2, 0.7f + 0.035f * mark.index());
                    if (mark.index() % 3 == 0) {
                        scene.quake(mark.place(), mark.size());
                    }
                }
            }
        }
    }

    /** What sends everyone away when the head of the sect goes on to another phase. */
    private static final class PetalBurst implements ArtPainter {
        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                wave(scene, light, mark, time, 3.5f);
                float shown = during(time, 0, scene.length() + 10, 8);
                light.pillar(scene.author(), 18, 1.8f, scene.deep(), shown);
                light.ground(Light.FLOWER, scene.author(), 5 * ramp(time, 0, 10), 0.03f * time, scene.deep(), shown, 1);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            if (time == 0) {
                scene.tremble(0.8f);
                scene.petals().burst(up(scene.author(), 1.5), 90, 0.9);
                scene.sound(scene.author(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 3, 0.6f);
            }
        }
    }

    /** The light of dawn in one ray, that sweeps from one side to the other. */
    private static final class CrimsonDawn implements ArtPainter {
        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.6f * during(time, 0, scene.length(), 14);
        }

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark first = scene.marks().getFirst();
            Mark last = scene.marks().getLast();
            scene.announceStrip(light, first, time);
            Vec3 heart = up(first.place(), 1.5);
            float gather = ramp(time, 0, first.at());
            light.facing(Light.ECLIPSE, heart, 1.6f * gather, 0.05f * time, scene.deep(), gather * (1 - ramp(time, last.at() + 2, 8)), 1);
            drawnIn(scene, light, heart, 5, time * 1.5f, 1 - ramp(time, last.at(), 4), 30);
            for (Mark mark : scene.marks()) {                        // where it was
                float since = time - mark.at();
                if (since >= 0) {
                    light.lying(Light.RIFT, mark.place(), mark.way(), mark.length(), mark.size() * 0.8f, 0.03f, scene.deep(), 0.8f * (1 - ramp(since, 6, 14)), mark.index());
                }
            }
            if (time >= first.at() && time < last.at() + 5) {
                float along = Mth.clamp((time - first.at()) / Math.max(1, last.at() - first.at()), 0, 1) * (scene.marks().size() - 1);
                Mark from = scene.marks().get((int) along);
                Mark to = scene.marks().get(Math.min((int) along + 1, scene.marks().size() - 1));
                Vec3 way = from.way().lerp(to.way(), along - (int) along).normalize();
                float shown = 1 - ramp(time, last.at(), 5);
                Vec3 end = heart.add(way.scale(first.length())).add(0, -0.8, 0);
                light.line(Light.PILLAR, heart, end, 2.4f, scene.deep(), shown, 1);
                light.line(Light.SPARK, end, heart, 1.7f, scene.deep(), shown, 2);
                light.line(Light.CUT, heart, end, 1.1f, scene.bright(), shown, 3);
                for (int i = 1; i < 8; i++) {
                    Vec3 on = heart.lerp(end, i / 8.0);
                    float size = 1.3f + 0.4f * Mth.sin(time + i);
                    light.quad(Light.SHOCK, on, aside(way).scale(size), UP.scale(size), scene.bright(), 0.7f * shown, i);
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            if (time == 0) {
                scene.sound(scene.origin(), SoundEvents.BEACON_ACTIVATE, 4, 0.5f);
            }
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.tremble(0.5f);
                    scatter(scene, mark.place().add(mark.way().scale(5 + 20 * scene.petals().draw())), 3, 10, 0.3);
                    scene.sound(mark.place().add(mark.way().scale(8)), SoundEvents.BLAZE_SHOOT, 2, 0.4f);
                    if (mark.index() % 4 == 0) {
                        scene.quake(mark.place().add(mark.way().scale(10)), 2.5f);
                    }
                }
            }
        }
    }

    /** Trees of light as high as a tower close a ring; their flowers fall as blades. */
    private static final class Forest implements ArtPainter {
        private static final float HIGH = 10;
        private static final int CROWN = 7;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.55f * during(time, 0, scene.length(), 16);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks(0)) {
                float grown = ramp(time, mark.from() + mark.index() % 4, Math.max(6, mark.at() - mark.from() - 3));
                float shown = grown * (1 - ramp(time, mark.until() - 14, 14));
                float high = HIGH * (0.85f + 0.15f * Mth.sin(mark.index() * 2.3f)) * grown;
                Vec3 side = aside(mark.way());
                Vec3 bend = up(mark.place(), high * 0.45).add(side.scale(0.5 * Mth.sin(mark.index() * 1.9f)));
                Vec3 top = up(mark.place(), high * 0.8).add(mark.way().scale(0.8));
                light.line(Light.INK, mark.place(), bend, 0.75f, scene.deep(), shown, mark.index());
                light.line(Light.INK, bend, top, 0.55f, scene.deep(), shown, mark.index() + 1);
                light.line(Light.CUT, mark.place(), bend, 0.14f, scene.bright(), shown, 1);
                light.line(Light.CUT, bend, top, 0.10f, scene.bright(), shown, 2);
                for (int i = 0; i < CROWN; i++) {
                    float angle = i * 2.4f + mark.index();
                    Vec3 at = top.add(side.scale(1.9 * Mth.cos(angle) * grown)).add(0, 1.3 * Mth.sin(angle) + 0.6, 0).add(mark.way().scale(0.7 * Mth.sin(i * 1.7f)));
                    light.line(Light.INK, top, at, 0.16f, scene.deep(), shown, i);
                    light.facing(Light.FLOWER, at, 1.25f * grown, angle + 0.05f * Mth.sin(time * 0.1f + i), i % 3 == 0 ? scene.bright() : scene.deep(), 0.95f * shown, i);
                }
                light.ground(Light.GROUND, mark.place(), 1.8f, mark.index(), scene.deep(), shown, mark.index());
                light.quad(Light.VEIL, up(mark.place(), 1.6), side.scale(mark.size()), UP.scale(1.6), scene.deep(), 0.7f * shown, 1);
            }
            for (Mark mark : scene.marks(1)) {
                scene.announce(light, mark, time);
                float come = Mth.clamp((time - mark.from()) / (mark.at() - mark.from()), 0, 1);
                float shown = ramp(time, mark.from(), 5) * (1 - ramp(time, mark.at() + 2, 8));
                Vec3 at = up(mark.place(), 9 * (1 - come * come) + 0.2);
                light.facing(Light.FLOWER, up(at, 0.6), 1.2f * (1 - come * 0.6f), 0.4f * time, scene.bright(), shown * (1 - come), mark.index());
                light.line(Light.BLADE, up(at, 3.2), at, 0.6f, scene.bright(), shown * come, mark.index());
                burst(scene, light, mark.place(), mark.size(), time - mark.at(), mark.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks(0)) {
                if (time < mark.until() - 14 && (time + 3 * mark.index()) % 9 == 0) {
                    scatter(scene, up(mark.place(), 6.5), 2, 2, 0.05);
                }
            }
            for (Mark mark : scene.marks(1)) {
                if (time == mark.at()) {
                    scatter(scene, mark.place(), mark.size(), 6, 0.18);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_HIT_GROUND, 1.4f, 1.1f);
                }
            }
            if (time == 1) {
                scene.sound(scene.place(), SoundEvents.CHERRY_LEAVES_BREAK, 4, 0.4f);
                scene.sound(scene.place(), SoundEvents.WARDEN_EMERGE, 1.5f, 1.2f);
            }
        }
    }
}
