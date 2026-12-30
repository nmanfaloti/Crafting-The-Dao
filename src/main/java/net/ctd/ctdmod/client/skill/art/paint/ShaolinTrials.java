package net.ctd.ctdmod.client.skill.art.paint;

import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.skill.art.paint.ShaolinArts.BuddhaPalm;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.shape.PrintShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static net.ctd.ctdmod.client.skill.art.ArtLight.*;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.*;

/** What the head of Shaolin does, alone: his hands are as large as the court. */
final class ShaolinTrials {
    static final Map<String, ArtPainter> LOOKS = Map.of(
            "wall_of_hands", new Wall(),
            "joining_hands", new Wall(),
            "rising_hand", new Rising(),
            "lotus_of_hands", new Lotus(),
            "sky_covering_hand", new Covering(),
            "opening_hands", new Opening());

    private ShaolinTrials() {
    }

    // ------------------------------------------------------------------ those that cross the court

    /** They stand up out of the ground, then all go at once. */
    private static final class Wall implements ArtPainter {
        /** Of a hand, as a share of its height. */
        private static final float WIDE = 1.24f;
        private static final int RISES = 7;
        private static final int GOES = 8;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (int i = 0; i < scene.tracks().size(); i++) {
                Track track = scene.tracks().get(i);
                Mark mark = scene.marks().get(i);
                float shown = ramp(time, mark.from(), 4) * (1 - ramp(time, track.until(), GOES));
                if (shown < 0.01f || scene.isVague(mark)) {
                    continue;
                }
                float half = 2 * track.size() / WIDE;
                float out = ramp(time, mark.from(), RISES);
                // it draws back before it goes
                float back = 0.9f * during(time, track.from() - 7, track.from() + 2, 4);
                Vec3 foot = track.at(Math.max(time, track.from())).subtract(track.way().scale(back));
                light.hand(up(foot, half * (2 * out - 1.05)), track.way(), UP, half, i % 2 == 0, scene.deep(), shown);
                light.ground(Light.GROUND, foot, track.size() * 1.5f, i, scene.deep(), 0.8f * shown, i);
                Vec3 aside = aside(track.way()).scale(track.size());
                light.line(Light.CUT, up(foot, 0.08).subtract(aside), up(foot, 0.08).add(aside), 0.10f, scene.bright(), shown, i);
                float runs = during(time, track.from(), track.until() + 3, 3);
                for (int k = 0; k < 4 && runs > 0.01f; k++) {
                    Vec3 tip = up(foot, half * (0.4 + 0.42 * k)).add(aside.scale(k % 2 == 0 ? -0.7 : 0.7));
                    light.line(Light.CUT, tip.subtract(track.way().scale(4)), tip, 0.08f, scene.bright(), 0.55f * runs * shown, k);
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            int last = -1;
            for (Mark mark : scene.marks()) {
                if (mark.index() == last) {
                    continue;                                        // the whole row makes one sound
                }
                last = mark.index();
                Vec3 middle = mark.place().add(mark.way().scale(mark.length()));
                if (time == mark.from()) {
                    scene.sound(middle, SoundEvents.BELL_RESONATE, 3, 0.6f);
                    scene.tremble(0.3f);
                }
                if (time == mark.at()) {
                    scene.sound(middle, SoundEvents.TRIDENT_RIPTIDE_3.value(), 3, 0.6f);
                    scene.sound(middle, SoundEvents.BELL_BLOCK, 3, 0.5f);
                    scene.tremble(0.5f);
                }
                if (time == mark.until()) {
                    scene.sound(middle, SoundEvents.GENERIC_EXPLODE.value(), 2, 0.8f);
                    scene.tremble(0.8f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ those that come out of the ground

    /** One, under someone. */
    private static final class Rising implements ArtPainter {
        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (!scene.isVague(mark)) {
                    scene.announce(light, mark, time);
                    BuddhaPalm.rises(scene, light, mark, time, Mth.clamp((time - mark.from()) / (mark.at() - mark.from()), 0, 1));
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.quake(mark.place(), mark.size());
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 1.6f, 0.8f);
                }
            }
        }
    }

    /** A circle of them opens as a flower, then the last one in its heart. */
    private static final class Lotus implements ArtPainter {
        private static final float LEANS = 0.62f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.35f * during(time, 0, scene.length(), 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            int all = scene.marks().size();
            Vec3 heart = scene.marks().getLast().place();
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark)) {
                    continue;
                }
                scene.announce(light, mark, time);
                float out = ramp(time, mark.at() - 2, 4);
                float shown = ramp(time, mark.at() - 3, 2) * (1 - ramp(time, mark.at() + 14, 10));
                boolean last = mark.index() == all - 1;
                Vec3 off = mark.place().subtract(scene.isVague(scene.marks().getLast()) ? mark.place().subtract(mark.way()) : heart).multiply(1, 0, 1);
                Vec3 out0 = off.lengthSqr() < 0.01 ? mark.way() : off.normalize();
                float half = mark.size() * (last ? 1.35f : 1.5f);
                float lean = last ? 0 : LEANS * out;
                // petals: they look at the heart and fall back
                Vec3 fingers = UP.scale(Mth.cos(lean)).add(out0.scale(Mth.sin(lean)));
                Vec3 palm = out0.scale(-Mth.cos(lean)).add(0, Mth.sin(lean), 0);
                light.hand(up(mark.place(), half * (1.7 * out - 1)), palm, fingers, half, mark.index() % 2 == 0, scene.deep(), shown);
                burst(scene, light, mark.place(), mark.size() * 1.4f, time - mark.at(), mark.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    boolean last = mark.index() == scene.marks().size() - 1;
                    scene.quake(mark.place(), mark.size());
                    scene.tremble(last ? 0.9f : 0.3f);
                    scene.sound(mark.place(), SoundEvents.BELL_BLOCK, 3, last ? 0.5f : 0.8f + 0.08f * mark.index());
                    scatter(scene, mark.place(), mark.size(), last ? 40 : 10, 0.4);
                }
            }
        }
    }

    // ------------------------------------------------------------------ those that come down

    /** As large as the court. Its shadow tells where the fingers will be. */
    private static final class Covering implements ArtPainter {
        private static final float FROM = 46;
        /** From the middle of the model to that of its palm, as a share of its size. */
        private static final float PALM_LOW = 0.30f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.7f * during(time, 0, scene.length(), 16);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark) || time < mark.from()) {
                    continue;
                }
                float size = mark.size();
                float come = Mth.clamp((time - mark.from()) / (mark.at() - mark.from()), 0, 1);
                print(scene, light, mark, time, come);
                float shown = ramp(time, mark.from(), 6) * (1 - ramp(time, mark.at() + 6, 11));
                Vec3 at = up(mark.place(), 0.13f * size + FROM * (1 - come * come * come)).add(mark.way().scale(PALM_LOW * size));
                light.spreadHand(at, new Vec3(0, -1, 0), mark.way(), size, true, scene.deep(), shown);
                float since = time - mark.at();
                if (since >= 0) {
                    float gone = Math.min(1, since / 14);
                    light.ground(Light.SHOCK, up(mark.place(), 0.1), size * (0.8f + 1.2f * (float) Math.sqrt(gone)), 0, scene.bright(), 1 - gone, 3);
                }
            }
        }

        private static void print(ArtScene scene, ArtLight light, Mark mark, float time, float come) {
            float shown = ramp(time, mark.from(), 4) * (1 - ramp(time, mark.at() + 1, 6));
            float palm = PrintShape.PALM * mark.size();
            light.ring(up(mark.place(), 0.04), palm, 0.16f, scene.bright(), shown);
            light.ground(Light.GROUND, up(mark.place(), 0.03), palm * 1.2f, 0, scene.deep(), shown * (0.4f + 0.6f * come), 1);
            for (PrintShape.Finger finger : PrintShape.FINGERS) {
                Vec3 way = Score.turned(mark.way(), finger.degrees());
                float half = finger.half() * mark.size();
                Vec3 aside = aside(way).scale(half);
                Vec3 from = up(finger.from(mark.place(), mark.way(), mark.size()), 0.10);
                Vec3 to = from.add(way.scale(finger.length() * mark.size()));
                light.line(Light.CUT, from.add(aside), to.add(aside), 0.13f, scene.bright(), shown, 1);
                light.line(Light.CUT, from.subtract(aside), to.subtract(aside), 0.13f, scene.bright(), shown, 2);
                light.line(Light.CUT, to.subtract(aside), to.add(aside), 0.13f, scene.bright(), shown, 3);
                light.lying(Light.VEIL, from, way, finger.length() * mark.size(), half, 0, scene.deep(), shown * (0.35f + 0.6f * come), 4);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from()) {
                    scene.sound(mark.place(), SoundEvents.BELL_RESONATE, 5, 0.4f);
                }
                if (time == mark.at()) {
                    scene.tremble(1);
                    scene.quake(mark.place(), 6);
                    scatter(scene, mark.place(), mark.size() * 0.8f, 90, 0.5);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 5, 0.4f);
                    scene.sound(mark.place(), SoundEvents.BELL_BLOCK, 5, 0.4f);
                }
            }
        }
    }

    /** All around him, hands open and drive everyone away. */
    private static final class Opening implements ArtPainter {
        private static final int HANDS = 8;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                float since = time - mark.at();
                float go = ramp(since, 0, 9);
                float shown = ramp(since, 0, 2) * (1 - ramp(since, 8, 9));
                for (int i = 0; i < HANDS; i++) {
                    Vec3 way = Score.turned(mark.way(), 360f * i / HANDS);
                    light.hand(up(mark.place().add(way.scale(1.2 + go * (mark.size() - 1.2))), 1.7), way, UP, 1.1f + 0.7f * go, i % 2 == 0, scene.deep(), shown);
                }
                burst(scene, light, mark.place(), mark.size(), since, 1);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            soundAt(scene, time, SoundEvents.BELL_BLOCK, 4, 0.4f);
            soundAt(scene, time, SoundEvents.GENERIC_EXPLODE.value(), 2, 0.6f);
        }
    }
}
