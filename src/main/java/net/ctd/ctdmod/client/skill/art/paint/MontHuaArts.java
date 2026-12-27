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
            "petal_crossing", new PetalCrossing(),
            "twenty_four_blossoms", new Blossoms(),
            "petal_burst", new PetalBurst(),
            "crimson_dawn", new CrimsonDawn(),
            "ten_thousand_trees", new Forest(),
            "plum_immortal", new GiantStroke(25, 13, Light.PETAL));

    /** Those of its head. */
    public static final Map<String, ArtPainter> TRIALS = MontHuaTrials.LOOKS;

    private MontHuaArts() {
    }

    /** Someone becomes a stream of petals; the way they went opens an instant after. */
    private static final class PetalCrossing implements ArtPainter {
        private static final int CUTS = 5;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark mark = scene.marks().getFirst();
            Track track = scene.tracks().getFirst();
            scene.announceStrip(light, mark, time);
            float gone = ramp(time, track.from(), 1) * (1 - ramp(time, track.until() + 3, 4));
            if (gone > 0) {                                          // the stream, thick at its head
                Vec3 tail = up(track.at(time - 5), 1.1);
                Vec3 head = up(track.at(time + 0.5f), 1.1);
                light.line(Light.VEIL, tail, head, 1.1f, scene.deep(), gone, 1);
                light.line(Light.CUT, tail, head, 0.4f, scene.bright(), gone, 2);
                light.facing(Light.FLOWER, head, 1.5f, time * 0.6f, scene.bright(), gone * (1 - ramp(time, track.until(), 3)), 3);
            }
            float since = time - mark.at();
            // a hair of light tells that the cut is already there
            light.line(Light.CUT, up(mark.place(), 1.1), up(mark.place().add(mark.way().scale(mark.length())), 1.1), 0.05f, scene.bright(), during(time, track.until(), mark.at(), 1), 4);
            if (since >= 0) {
                float left = 1 - ramp(since, 3, 9);
                Vec3 side = aside(mark.way());
                for (int i = 0; i < CUTS; i++) {
                    Vec3 on = up(mark.place().add(mark.way().scale(mark.length() * (i + 0.7) / CUTS)), 1.1);
                    double lean = i % 2 == 0 ? 0.8 : -0.8;
                    Vec3 across = side.scale(mark.size() * 1.5 * Math.cos(lean)).add(0, mark.size() * 1.5 * Math.sin(lean), 0);
                    light.line(Light.CUT, on.subtract(across), on.add(across), 0.32f, i % 2 == 0 ? scene.bright() : scene.deep(), fade(since, 0, 7), i);
                    float open = ramp(since, 0.4f * i, 3);
                    light.quad(Light.FLOWER, on, side.scale(1.3 * open), UP.scale(1.3 * open), scene.deep(), left, i);
                    light.quad(Light.FLOWER, on, side.scale(0.7 * open), UP.scale(0.7 * open), scene.bright(), left, i + 1);
                }
                light.lying(Light.RIFT, mark.place(), mark.way(), mark.length(), mark.size() * 0.8f, 0.03f, scene.deep(), left, 7);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark mark = scene.marks().getFirst();
            Track track = scene.tracks().getFirst();
            if (time == track.from()) {
                scene.sound(track.at(time), SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.4f, 1.3f);
            }
            if (time >= track.from() && time <= track.until()) {
                for (int i = 0; i < 26; i++) {
                    Vec3 at = up(track.at((float) (time - scene.petals().draw())), 0.2 + 1.8 * scene.petals().draw());
                    scene.petals().fling(at, track.way().scale(0.35), 0.16);
                }
            }
            if (time == mark.at()) {
                scene.tremble(0.45f);
                scene.sound(mark.place().add(mark.way().scale(mark.length() * 0.7)), SoundEvents.PLAYER_ATTACK_CRIT, 1.6f, 0.6f);
                scene.sound(mark.place().add(mark.way().scale(mark.length() * 0.7)), SoundEvents.CHERRY_LEAVES_BREAK, 2, 0.6f);
                for (int i = 1; i <= CUTS; i++) {
                    scene.petals().burst(up(mark.place().add(mark.way().scale(mark.length() * (i - 0.3) / CUTS)), 1.1), 14, 0.3);
                }
            }
        }
    }

    /** Blows of a sword from afar: each cuts the air over someone, and a flower opens where it fell. The last one is as wide as a house. */
    private static final class Blossoms implements ArtPainter {
        private static final double GOLDEN = 2.39996;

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
                    double lean = mark.index() * GOLDEN;
                    Vec3 cut = new Vec3(Math.cos(lean), 0.75 * Math.sin(lean * 1.7), Math.sin(lean)).scale(mark.size() * 1.5);
                    float blade = fade(time, mark.at() - 1, 6);
                    light.line(Light.CUT, up(mark.place(), 1.1).subtract(cut), up(mark.place(), 1.1).add(cut), 0.30f + 0.08f * mark.size(), scene.deep(), blade, mark.index());
                    light.line(Light.CUT, up(mark.place(), 1.1).subtract(cut), up(mark.place(), 1.1).add(cut), 0.11f, scene.bright(), blade, mark.index());
                    burst(scene, light, mark.place(), mark.size(), time - mark.at(), mark.index());
                    boolean last = mark.index() == scene.marks().size() - 1;
                    // it opens in the air too, a little aside from the one before: soon there are flowers all around them
                    double round = mark.index() * GOLDEN;
                    Vec3 heart = up(mark.place(), last ? 2.6 : 1.2 + 0.7 * Math.sin(mark.index() * 1.9)).add(last ? Vec3.ZERO : new Vec3(1.5 * Math.cos(round), 0, 1.5 * Math.sin(round)));
                    float wide = (last ? 1.5f : 0.9f) * mark.size() * open;
                    light.facing(Light.FLOWER, heart, wide, turn, scene.deep(), shown * open, mark.index());
                    light.facing(Light.FLOWER, heart, 0.6f * wide, turn + 0.63f, scene.bright(), shown * open, mark.index() + 1);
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
                    if (mark.index() == scene.marks().size() - 1) {
                        scene.tremble(0.8f);
                        scene.petals().burst(up(mark.place(), 1), 110, 0.6);
                        scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, 0.8f);
                    }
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
