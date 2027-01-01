package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.burst;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.shape.SwordsShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/** Namgung: the azure of the sky, and the swords of an emperor. */
public final class NamgungArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "azure_columns", new Swords(),
            "sky_divided", new Swords(),
            "azure_decree", new Decree());

    private NamgungArts() {
    }

    /** Swords as high as a house fall, stay planted, and may topple. */
    private static final class Swords implements ArtPainter {
        /** For one block of what it crushes. */
        private static final float SIZE = 0.72f;
        private static final float FROM = 30;
        private static final float GOES = 9;

        private static float size(Mark mark) {
            return SIZE * mark.size();
        }

        /** The one that topples from there, if they do. */
        private static Mark after(List<Mark> marks, Mark fall) {
            return marks.stream().filter(one -> one.index() == SwordsShape.TOPPLES + fall.index()).findFirst().orElse(null);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (mark.index() >= SwordsShape.TOPPLES || scene.isVague(mark)) {
                    continue;
                }
                float since = time - mark.at();
                if (since < 0) {
                    scene.announce(light, mark, time);
                    if (time >= mark.from()) {
                        SkySwords.falls(scene, light, mark, time, size(mark), FROM);
                    }
                    continue;
                }
                burst(scene, light, mark.place(), mark.size() * 1.25f, since, mark.index());
                light.pillar(mark.place(), 16, mark.size() * 0.5f, scene.deep(), fade(since, 0, 7));
                Mark topple = after(scene.marks(), mark);
                boolean known = topple != null && !scene.isVague(topple);
                if (known && time >= topple.from()) {
                    scene.announceStrip(light, topple, time);
                    SkySwords.topples(scene, light, topple, mark.way(), time, size(mark), 1 - ramp(time, topple.at() + 5, GOES));
                    continue;
                }
                float shown = topple == null ? 1 - ramp(time, mark.until() - GOES, GOES) : 1;
                if (shown > 0.01f) {
                    SkySwords.stands(scene, light, mark.place(), mark.way(), size(mark), since, 0.12f, shown);
                    light.ground(Light.GROUND, mark.place(), mark.size() * 1.1f, mark.index(), scene.deep(), 0.45f * shown, mark.index());
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark)) {
                    continue;
                }
                boolean lies = mark.index() >= SwordsShape.TOPPLES;
                if (time == mark.from()) {
                    scene.sound(mark.place(), lies ? SoundEvents.GRINDSTONE_USE : SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.2f, lies ? 0.5f : 1.5f);
                }
                if (time == mark.at()) {
                    if (lies) {
                        for (int i = 1; i <= 2; i++) {
                            SkySwords.strikes(scene, mark.place().add(mark.way().scale(mark.length() * i / 2.5)), mark.size() * 1.2f);
                        }
                    } else {
                        SkySwords.strikes(scene, mark.place(), size(mark));
                    }
                }
            }
        }
    }

    /** A sword hangs over them, and the sky comes down from it again and again, until it falls as well. */
    private static final class Decree implements ArtPainter {
        private static final float SIZE = 2.6f;
        private static final float HANGS = 13;
        private static final int COMES = 8;
        private static final float FALLS = 5;
        private static final int BANDS = 4;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.35f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark mark = scene.marks().getFirst();
            if (scene.isVague(mark)) {
                return;
            }
            scene.announce(light, mark, time);
            float ends = mark.at() + mark.length();
            float since = time - ends;
            float shown = ramp(time, mark.from(), COMES) * (1 - ramp(time, mark.until() - 9, 9));
            float weighs = during(time, mark.at() - 3, ends, 4);
            float down = Mth.clamp((time - ends + FALLS) / FALLS, 0, 1);
            if (since < 0) {
                float slips = 2.5f * Mth.clamp((time - mark.at()) / mark.length(), 0, 1);
                light.greatSword(up(mark.place(), (HANGS - slips) * (1 - down * down) - SkySwords.DEEP * SIZE * down), Touches.UP, mark.way(), SIZE, scene.deep(), 0.5f + 0.5f * down, shown);
            } else {
                SkySwords.stands(scene, light, mark.place(), mark.way(), SIZE, since, 0.2f, shown);
                burst(scene, light, mark.place(), mark.size() * 1.3f, since, 2);
                light.pillar(mark.place(), 22, mark.size() * 0.8f, scene.deep(), fade(since, 0, 9));
            }
            light.ground(Light.SIGIL, up(mark.place(), HANGS - 1.5), mark.size() * 1.05f, 0.02f * time, scene.deep(), shown * (1 - down), 3);
            light.ground(Light.SIGIL, up(mark.place(), 0.08), mark.size() * 1.05f, -0.015f * time, scene.deep(), 0.7f * weighs, 3);
            // the sky, sheet after sheet
            for (int i = 0; i < BANDS; i++) {
                float on = Mth.frac(time / (BANDS * 5f) + (float) i / BANDS);
                double high = (HANGS - 2) * (1 - on * on);
                light.ring(up(mark.place(), high), mark.size(), 0.16f, scene.bright(), weighs * Mth.sin(on * Mth.PI));
                light.ground(Light.VEIL, up(mark.place(), high), mark.size(), i, scene.deep(), 0.35f * weighs * Mth.sin(on * Mth.PI), i);
            }
            light.round(Light.PILLAR, mark.place(), HANGS - 1.5f, up -> mark.size(), scene.deep(), 0.30f * weighs, 5);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark mark = scene.marks().getFirst();
            if (scene.isVague(mark)) {
                return;
            }
            int since = time - mark.at();
            if (since == 0) {
                scene.sound(mark.place(), SoundEvents.BEACON_ACTIVATE, 2, 0.6f);
            }
            if (since >= 0 && since < mark.length() && since % 10 == 0) {
                scene.sound(mark.place(), SoundEvents.WARDEN_HEARTBEAT, 2, 0.6f);
                scene.tremble(0.25f);
            }
            if (since == mark.length()) {
                SkySwords.strikes(scene, mark.place(), SIZE);
            }
        }
    }
}
