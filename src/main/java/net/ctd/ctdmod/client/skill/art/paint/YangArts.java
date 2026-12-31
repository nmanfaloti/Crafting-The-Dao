package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.aside;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.burst;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.soundAt;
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
import net.ctd.ctdmod.skill.art.shape.PlantedShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Yang: long straight lines, spears planted in the ground that one goes back for, white pear blossoms and the banners of a family. */
public final class YangArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "breakthrough", new Breakthrough(),
            "pear_blossoms", new PearBlossoms(),
            "seven_banners", new SevenBanners());
    /** Those of their head alone. */
    public static final Map<String, ArtPainter> TRIALS = YangTrials.LOOKS;
    public static final Map<String, ArtPainter> WONDERS = YangWonders.LOOKS;
    static final int BLOSSOM = 0xFFF3EE;

    private YangArts() {
    }

    /** Someone who is only a line: their image behind their point, and the air that opens on their way. @param high of the point */
    static void dash(ArtScene scene, ArtLight light, Track run, float time, String movement, double high, float half, int seed) {
        Vec3 from = run.points().getFirst();
        Vec3 now = run.at(time);
        float far = (float) now.subtract(from).horizontalDistance();
        float gone = ramp(time, run.until() + 1, 8);
        float shown = time < run.from() ? 0 : 1 - gone;
        if (shown < 0.01f || far < 0.1f) {
            return;
        }
        Vec3 tip = up(now, high).add(run.way().scale(2.6));
        // the line closes from where it began
        Vec3 tail = up(from, high).add(run.way().scale(far * gone * gone));
        light.line(Light.CUT, tail, tip, half * (1 - 0.6f * gone), scene.deep(), 0.85f * shown, seed);
        light.line(Light.CUT, tail, tip, half * 0.42f * (1 - gone), scene.bright(), shown, seed + 1);
        Vec3 side = aside(run.way());
        int rings = Math.max(2, Math.round(far / 3.5f));
        float whole = (float) run.points().getLast().subtract(from).horizontalDistance();
        for (int i = 1; i <= rings; i++) {
            float along = whole * i / (rings + 0.4f);
            float since = time - run.from() - along / whole * (run.until() - run.from());
            if (since > 0 && since < 9) {
                float size = 0.5f + 1.2f * (float) Math.sqrt(since / 9);
                light.quad(Light.SHOCK, up(from, high).add(run.way().scale(along)), side.scale(size), UP.scale(size), i % 2 == 0 ? scene.deep() : scene.bright(), 1 - since / 9, i);
            }
        }
        light.lying(Light.GROUND, from, run.way(), Math.max(0.1f, far), run.size() * 1.5f, 0, scene.deep(), 0.65f * shown, 3);
        float body = during(time, run.from(), run.until() + 5, 2);
        light.pikes(Model.PIKE, up(now, high).subtract(run.way().scale(0.4)), run.way(), UP, 0.9f, scene.deep(), 1, body);
        light.hologram(scene.body(), movement, 1, 1, now, run.way(), ArtLight.BODY_HIGH, scene.deep(), 0.85f * body);
    }

    /** The charge: the way is told, then they are at its other end. */
    private static final class Breakthrough implements ArtPainter {
        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark mark = scene.marks().getFirst();
            if (scene.isVague(mark)) {
                return;
            }
            scene.announceStrip(light, mark, time);
            Track run = scene.tracks().getFirst();
            dash(scene, light, run, time, "strike_5", 1.15, 0.6f, 1);
            burst(scene, light, run.points().getLast(), 1.6f, time - run.until(), 2);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Track run = scene.tracks().getFirst();
            if (time == run.from()) {
                scene.sound(run.points().getFirst(), SoundEvents.TRIDENT_THROW.value(), 2, 0.7f);
                scene.sound(run.points().getFirst(), SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.6f, 1.2f);
                scene.tremble(0.35f);
            }
            if (time > run.from() && time <= run.until()) {
                scatter(scene, run.at(time), 0.6f, 5, 0.18);
            }
        }
    }

    /** The spear flies high, stands in the ground, and they come down on it: a white pear blossom as wide as the blow opens under them. */
    private static final class PearBlossoms implements ArtPainter {
        private static final float ARC = 6;
        private static final float LEAP = 4.5f;
        /** How far it leans once it is planted, and how deep its point is, in blocks. */
        private static final double LEANS = 0.34;
        private static final double DEEP = 0.55;
        private static final int PETALS = 5;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark spear = scene.marks().get(PlantedShape.WEAPON);
            Mark mark = scene.marks().get(PlantedShape.BURST);
            if (scene.isVague(mark)) {
                return;
            }
            scene.announce(light, mark, time);
            spear(scene, light, spear, mark, time);
            Track leap = scene.tracks().get(PlantedShape.BURST);
            float air = Mth.clamp((time - leap.from()) / (leap.until() - leap.from()), 0, 1);
            Vec3 feet = up(leap.at(time), LEAP * 4 * air * (1 - air));
            light.hologram(scene.body(), "air_slam", 1, ramp(air, 0.6f, 0.4f), feet, mark.way(), ArtLight.BODY_HIGH, scene.bright(), during(time, leap.from(), leap.until() + 4, 2));
            blossom(scene, light, mark, time);
        }

        private static void spear(ArtScene scene, ArtLight light, Mark spear, Mark mark, float time) {
            float flown = Mth.clamp(time / spear.at(), 0, 1);
            Vec3 stands = spear.way().scale(LEANS).add(0, -1, 0).normalize();
            Vec3 along = stands;
            Vec3 tip = spear.place().add(stands.scale(DEEP));
            if (flown < 1) {
                Vec3 from = up(scene.origin(), 1.6);
                tip = from.lerp(spear.place(), flown).add(0, ARC * 4 * flown * (1 - flown), 0);
                Vec3 next = from.lerp(spear.place(), flown + 0.02).add(0, ARC * 4 * (flown + 0.02) * (0.98 - flown), 0);
                along = next.subtract(tip).normalize();
                light.line(Light.CUT, tip.subtract(along.scale(7)), tip, 0.32f, scene.deep(), 0.9f, 1);
                light.line(Light.CUT, tip.subtract(along.scale(5)), tip, 0.12f, scene.bright(), 1, 2);
            } else {
                // it still quivers
                float shaken = 0.10f * Mth.sin(2.2f * time) * fade(time, spear.at(), 9);
                along = along.add(aside(spear.way()).scale(shaken)).normalize();
                burst(scene, light, spear.place(), 1.1f, time - spear.at(), 5);
            }
            float taken = ramp(time, mark.at(), 7);
            light.pikes(Model.PIKE, tip.subtract(along.scale(WarPikes.HIGH)).add(0, 3 * taken, 0), along, spear.way(), 1, scene.deep(), 0.5f, ramp(time, 0, 2) * (1 - taken));
        }

        /** Five petals of light rise around the place and fall back open. */
        private static void blossom(ArtScene scene, ArtLight light, Mark mark, float time) {
            float since = time - mark.at();
            if (since < 0) {
                return;
            }
            float open = 1 - (float) Math.pow(1 - Math.min(1, since / 7), 3);
            float shown = 1 - ramp(since, 7, 9);
            float size = mark.size();
            light.ground(Light.FLOWER, up(mark.place(), 0.06), size * open, 0.3f, BLOSSOM, shown, 1);
            light.ground(Light.SHOCK, mark.place(), size * (0.5f + 0.75f * open), 0, scene.deep(), shown, 2);
            light.facing(Light.STAR, up(mark.place(), 1), size * 0.6f, 0, scene.bright(), fade(since, 0, 5), 3);
            for (int i = 0; i < PETALS; i++) {
                float angle = 0.3f + Mth.TWO_PI * (i + 0.25f) / PETALS;
                Vec3 out = new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
                float falls = Mth.lerp(open, 1.35f, 0.42f);
                Vec3 up = out.scale(Mth.cos(falls)).add(0, Mth.sin(falls), 0);
                float half = size * 0.40f * (0.4f + 0.6f * open);
                light.quad(Light.PETAL, mark.place().add(out.scale(size * 0.16)).add(up.scale(half)), aside(out).scale(half * 0.62), up.scale(half), BLOSSOM, 0.85f * shown, i);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark spear = scene.marks().get(PlantedShape.WEAPON);
            Mark mark = scene.marks().get(PlantedShape.BURST);
            if (time == 0) {
                scene.sound(scene.origin(), SoundEvents.TRIDENT_THROW.value(), 2, 0.8f);
            }
            if (time == spear.at()) {
                scene.sound(spear.place(), SoundEvents.TRIDENT_HIT_GROUND, 2.4f, 0.8f);
                scene.quake(spear.place(), 1.2f);
            }
            if (time == scene.tracks().get(PlantedShape.BURST).from()) {
                scene.sound(scene.author(), SoundEvents.WIND_CHARGE_BURST.value(), 1.4f, 1.2f);
            }
            if (time == mark.at()) {
                scene.quake(mark.place(), mark.size() * 0.8f);
                scene.tremble(0.6f);
                scatter(scene, mark.place(), mark.size(), 40, 0.35);
                scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 1.1f);
                scene.sound(mark.place(), SoundEvents.CHERRY_LEAVES_BREAK, 3, 0.9f);
            }
        }
    }

    /** Seven spears with their banners fall around the field; they run from one to the next, and take each as they pass. */
    private static final class SevenBanners implements ArtPainter {
        /** Ticks between two that fall, and how long each takes. */
        private static final int NEXT = 2;
        private static final int FALLS = 6;
        private static final float FROM = 14;
        private static final float SIZE = 1.45f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.35f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            List<Track> runs = scene.tracks();
            if (scene.isVague(scene.marks().getFirst())) {
                return;
            }
            for (int i = 0; i < runs.size(); i++) {
                Track run = runs.get(i);
                Vec3 foot = run.points().getLast();
                float planted = Mth.clamp((time - NEXT * i) / FALLS, 0, 1);
                // the last one stays a little longer with them
                float taken = ramp(time, run.until() + (i == runs.size() - 1 ? 8 : 0), 7);
                Vec3 along = UP.add(run.way().scale(0.10)).normalize();
                light.pikes(Model.BANNER, up(foot, FROM * (1 - planted * planted) - 0.4 + 5 * taken * taken), along, aside(run.way()), SIZE, scene.deep(), 0.4f + 0.6f * taken,
                        ramp(planted, 0, 0.3f) * (1 - taken));
                burst(scene, light, foot, 1.1f, time - NEXT * i - FALLS, i);
                scene.announceStrip(light, scene.marks().get(i), time);
                dash(scene, light, run, time, i % 2 == 0 ? "strike_5" : "strike_1", 1.2, 0.55f, i);
                burst(scene, light, foot, 1.5f, time - run.until(), i + 7);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (int i = 0; i < scene.tracks().size(); i++) {
                Track run = scene.tracks().get(i);
                Vec3 foot = run.points().getLast();
                if (time == NEXT * i + FALLS) {
                    scene.sound(foot, SoundEvents.TRIDENT_HIT_GROUND, 2, 0.7f + 0.05f * i);
                    scene.quake(foot, 0.9f);
                }
                if (time == run.from()) {
                    scene.sound(run.points().getFirst(), SoundEvents.TRIDENT_THROW.value(), 2.4f, 0.8f + 0.05f * i);
                    scene.sound(foot, SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.4f, 1.2f);
                    scene.tremble(0.3f);
                }
                if (time == run.until()) {
                    scatter(scene, foot, 0.8f, 8, 0.25);
                }
            }
        }
    }
}
