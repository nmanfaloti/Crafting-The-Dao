package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.arc;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.flicker;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.isTalisman;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.paper;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.rumble;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.talisman;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.thunder;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.LightningTint;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.shape.RelayShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Taoists: thunder that obeys what is written, on paper or between the stars. */
public final class TaoistArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "thunder_talisman", new OneTalisman(),
            "five_thunders", new Relay(),
            "dipper_altar", new Constellation());
    public static final Map<String, ArtPainter> TRIALS = Map.of("sky_turns", new Constellation());
    /** Those of their head alone. */
    public static final Map<String, ArtPainter> WONDERS = TaoistWonders.LOOKS;
    public static final Map<String, ArtPainter> PHASES = TaoistPhases.LOOKS;
    private static final double SKY = 26;

    private TaoistArts() {
    }

    /** Paper hangs over the place that will be struck. */
    private static final class OneTalisman implements ArtPainter {
        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.2f * during(time, 0, scene.length(), 8);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float flown = ramp(time, 0, 9);
                float shown = flown * (1 - ramp(time, mark.at(), 4));
                float half = 0.8f + 0.25f * mark.size();
                Vec3 at = up(scene.origin(), 1.2).lerp(up(mark.place(), 2.2 + 0.15 * Mth.sin(time * 0.3f)), flown);
                float turn = time * 0.10f * (1 - flown * 0.7f);
                light.quad(Light.TALISMAN, up(at, half), new Vec3(Mth.cos(turn), 0, Mth.sin(turn)).scale(half), UP.scale(half), LightningTint.CINNABAR, shown, mark.index());
                light.ground(Light.SEAL, mark.place(), mark.size() * 1.05f, 0.03f * time, scene.deep(), 0.6f * shown, 1);
                thunder(scene, light, up(mark.place(), SKY).add(2, 0, 2), mark.place(), mark.size(), time - mark.at(), mark.index() + 1);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    rumble(scene, mark.place(), mark.size(), 0.8f);
                }
            }
        }
    }

    /** Lightning goes from one sheet of paper to another; the way it went stays drawn on the ground, and in the end they all strike the middle. */
    private static final class Relay implements ArtPainter {
        private static final int CHARGES = 8;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.45f * during(time, 0, scene.length(), 8);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark middle = middle(scene);
            for (Mark mark : scene.marks()) {
                if (isTalisman(mark)) {
                    float charge = middle == null ? 0 : ramp(time, middle.from(), middle.at() - middle.from());
                    talisman(scene, light, mark, time, charge);
                    if (middle != null) {
                        converge(scene, light, mark, middle, time);
                    }
                } else if (mark.index() == RelayShape.MIDDLE) {
                    scene.announce(light, mark, time);
                    light.ground(Light.SEAL, mark.place(), mark.size(), 0.03f * time, scene.deep(), 0.8f * during(time, mark.from(), mark.at(), 4), 2);
                    thunder(scene, light, up(mark.place(), SKY), mark.place(), mark.size(), time - mark.at(), 5);
                } else {
                    way(scene, light, mark, time);
                }
            }
        }

        private static Mark middle(ArtScene scene) {
            return scene.marks().stream().filter(mark -> mark.index() == RelayShape.MIDDLE).findFirst().orElse(null);
        }

        private static void way(ArtScene scene, ArtLight light, Mark mark, float time) {
            scene.announceStrip(light, mark, time);
            Vec3 to = mark.place().add(mark.way().scale(mark.length()));
            Vec3 high = UP.scale(TaoistSigns.HANGS);
            float since = time - mark.at();
            float told = during(time, mark.from(), mark.at(), 3);
            if (told > 0) {
                // a spark goes ahead of the bolt
                float on = Mth.clamp((time - mark.from()) / (mark.at() - mark.from()), 0, 1);
                light.line(Light.SPARK, mark.place().add(high), mark.place().lerp(to, on).add(high), 0.12f, scene.bright(), told, mark.index());
            }
            float shown = since < 0 ? 0 : 1 - ramp(since, 3, 6);
            if (shown > 0.01f) {
                arc(scene, light, mark.place().add(high), to.add(high), 0.55f, 0.7f, time, shown, mark.index() + 1);
                arc(scene, light, up(mark.place(), 0.5), up(to, 0.5), 0.40f, 0.8f, time, 0.8f * shown, mark.index() + 21);
                Vec3 on = mark.place().lerp(to, 0.5);
                light.quad(Light.VEIL, up(on, 1.5), mark.way().scale(mark.length() / 2), UP.scale(1.7), scene.deep(), 0.5f * shown, mark.index());
                light.lying(Light.CUT, mark.place(), mark.way(), mark.length(), mark.size() * 1.2f, 0.05f, scene.deep(), shown, mark.index());
            }
        }

        private static void converge(ArtScene scene, ArtLight light, Mark from, Mark middle, float time) {
            float shown = during(time, middle.at() - CHARGES, middle.at() + 3, 2);
            if (shown > 0 && middle.at() <= from.until()) {
                arc(scene, light, paper(from, time), up(middle.place(), 0.4), 0.35f, 0.6f, time, shown, from.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (isTalisman(mark)) {
                    if (time == mark.from() + 2 * (mark.index() % 100)) {
                        scene.sound(mark.place(), SoundEvents.BOOK_PAGE_TURN, 1.6f, 0.9f + 0.08f * (mark.index() % 100));
                    }
                } else if (time == mark.at()) {
                    boolean last = mark.index() == RelayShape.MIDDLE;
                    Vec3 at = last ? mark.place() : mark.place().add(mark.way().scale(mark.length() / 2));
                    if (last) {
                        rumble(scene, at, mark.size(), 0.65f);
                        scene.tremble(0.5f);
                    } else {
                        scene.sound(at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.8f, 1.2f + 0.08f * mark.index());
                    }
                }
            }
        }

        @Override
        public void lost(ArtScene scene, int part) {
            TaoistSigns.torn(scene, part);
        }
    }

    /** A constellation is drawn in the sky and on the ground at once; then what ties its stars becomes walls of lightning. */
    private static final class Constellation implements ArtPainter {
        private static final double STARS = 15;
        private static final double HIGH = 3.4;
        private static final float RISES = 3;
        private static final float FALLS = 5;
        /** One post of lightning each so many blocks of a wall. */
        private static final float POST = 2.4f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.55f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (!scene.isVague(mark) && time >= mark.from()) {
                    line(scene, light, mark, time);
                }
            }
        }

        private static void line(ArtScene scene, ArtLight light, Mark mark, float time) {
            Vec3 to = mark.place().add(mark.way().scale(mark.length()));
            float order = mark.index() % 100;
            // drawn star after star
            float drawn = ramp(time, mark.from() + order, 3);
            float left = drawn * (1 - ramp(time, mark.until() - 4, 5));
            if (left < 0.01f) {
                return;
            }
            Vec3 end = mark.place().lerp(to, drawn);
            float struck = fade(time, mark.at(), 8);
            for (double high : new double[] {STARS, 0.12}) {
                boolean sky = high == STARS;
                light.line(Light.CUT, up(mark.place(), high), up(end, high), sky ? 0.16f : 0.13f, sky ? LightningTint.PALE : scene.deep(), left, 1);
                light.facing(Light.STAR, up(mark.place(), high), sky ? 1.7f + 1.6f * struck : 0.8f, 0, scene.bright(), left, mark.index());
                light.facing(Light.STAR, up(to, high), sky ? 1.7f + 1.6f * struck : 0.8f, 0, scene.bright(), left * drawn, mark.index() + 1);
            }
            scene.announceStrip(light, mark, time);
            float stands = ramp(time, mark.at(), RISES) * (1 - ramp(time, mark.until() - 6, FALLS));
            if (stands > 0.01f) {
                wall(scene, light, mark, to, time, stands);
            }
            if (struck > 0) {
                arc(scene, light, up(mark.place(), STARS), mark.place(), 0.4f, 0.9f, time, struck, mark.index());
            }
        }

        private static void wall(ArtScene scene, ArtLight light, Mark mark, Vec3 to, float time, float stands) {
            double high = HIGH * stands;
            Vec3 middle = mark.place().lerp(to, 0.5);
            Vec3 half = mark.way().scale(mark.length() / 2);
            light.quad(Light.VEIL, up(middle, high / 2), half, UP.scale(high / 2), scene.deep(), 0.22f * stands, mark.index());
            light.lying(Light.CUT, mark.place(), mark.way(), mark.length(), mark.size() * 1.4f, 0.05f, scene.bright(), 0.8f * stands, mark.index());
            for (int i = 0; i < 3; i++) {
                double at = high * (0.12 + 0.42 * i);
                arc(scene, light, up(mark.place(), at), up(to, at), 0.26f, 0.45f, time + i, stands, mark.index() * 3 + i);
            }
            int posts = Math.max(1, Math.round(mark.length() / POST));
            for (int i = 0; i <= posts; i++) {
                Vec3 foot = mark.place().lerp(to, (double) i / posts);
                light.bolt(foot, up(foot, high * (0.8 + 0.4 * Mth.sin(i * 2.3f + time * 0.4f))), 0.22f, 0.25f, scene.bright(), 0.8f * stands, flicker(mark.index() + i, time));
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                int order = mark.index() % 100;
                if (time == mark.from() + order) {
                    scene.sound(mark.place(), SoundEvents.AMETHYST_BLOCK_CHIME, 3, 0.6f + 0.1f * order);
                }
                if (time == mark.at()) {
                    Vec3 middle = mark.place().add(mark.way().scale(mark.length() / 2));
                    if (order % 3 == 0) {
                        rumble(scene, middle, 1.4f, 0.8f + 0.05f * order);
                    }
                    if (order == 0) {
                        scene.tremble(0.45f);
                    }
                }
            }
        }
    }
}
