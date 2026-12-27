package net.ctd.ctdmod.client.skill.art.paint;

import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

import static net.ctd.ctdmod.client.skill.art.ArtLight.*;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.*;

/** The Yang: one spear, red tassels, white pear blossoms and the banners of a family. */
public final class YangArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "breakthrough", new Breakthrough(),
            "pear_blossoms", new PearBlossoms(),
            "seven_banners", new SevenBanners());

    private YangArts() {
    }

    /** The spear that crosses the field: it leaves with the thrust, and rings of air open on its way. */
    private static void thrust(ArtScene scene, ArtLight light, Mark mark, float time, float half, double high, int rings) {
        float since = time - mark.at();
        float shown = since < 0 ? 0 : 1 - ramp(since, 4, 7);
        if (shown < 0.01f) {
            return;
        }
        float reach = mark.length() * ramp(since, -1, 3);
        Vec3 from = up(mark.place(), high);
        Vec3 tip = from.add(mark.way().scale(reach));
        light.line(Light.SPEAR, from.add(mark.way().scale(Math.max(0, reach - 9))), tip, half, scene.deep(), shown, mark.index());
        light.line(Light.CUT, from, tip, half * 0.55f, scene.bright(), 0.9f * shown, mark.index());
        Vec3 side = aside(mark.way());
        for (int i = 1; i <= rings; i++) {
            float along = mark.length() * i / (rings + 0.5f);
            if (along <= reach) {
                float size = (0.5f + 0.16f * since) * (0.6f + 0.6f * i / rings);
                light.quad(Light.SHOCK, from.add(mark.way().scale(along)), side.scale(size), UP.scale(size), i % 2 == 0 ? scene.deep() : scene.bright(), shown, i);
            }
        }
        light.lying(Light.GROUND, mark.place(), mark.way(), Math.max(0.1f, reach), mark.size() * 1.6f, 0, scene.deep(), 0.7f * shown, 3);
    }

    private static final class Breakthrough implements ArtPainter {
        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            scene.marks().forEach(mark -> thrust(scene, light, mark, time, 0.95f, 1.15, 5));
        }

        @Override
        public void tick(ArtScene scene, int time) {
            soundAt(scene, time, SoundEvents.TRIDENT_THROW.value(), 2, 0.7f);
            soundAt(scene, time, SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.4f, 1.3f);
        }
    }

    /** Seven thrusts in a fan; a white pear blossom opens at the point of each. */
    private static final class PearBlossoms implements ArtPainter {
        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announceStrip(light, mark, time);
                thrust(scene, light, mark, time, 0.6f, 1.2, 2);
                float open = ramp(time, mark.at() + 1, 4);
                float shown = open * (1 - ramp(time, mark.at() + 9, 9));
                Vec3 tip = up(mark.place().add(mark.way().scale(mark.length())), 1.3);
                Vec3 side = aside(mark.way());
                light.quad(Light.FLOWER, tip, side.scale(1.5 * open), UP.scale(1.5 * open), 0xFFF3EE, shown, mark.index());
                light.quad(Light.FLOWER, tip.subtract(mark.way().scale(0.2)), side.scale(0.8 * open), UP.scale(-0.8 * open), scene.deep(), 0.7f * shown, mark.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            soundAt(scene, time, SoundEvents.TRIDENT_THROW.value(), 1.8f, 1);
            for (Mark mark : scene.marks()) {
                if (time == mark.at() + 2) {
                    scene.petals().burst(up(mark.place().add(mark.way().scale(mark.length())), 1.3), 12, 0.2);
                    scene.sound(mark.place(), SoundEvents.CHERRY_LEAVES_BREAK, 1.8f, 1.2f);
                }
            }
        }
    }

    /** Seven banners are planted around the field, and a spear comes from each. */
    private static final class SevenBanners implements ArtPainter {
        private static final float HIGH = 7;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.35f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            float all = 1 - ramp(time, scene.length() - 8, 14);
            for (Mark mark : scene.marks()) {
                scene.announceStrip(light, mark, time);
                float planted = ramp(time, 2 * mark.index(), 6);
                Vec3 foot = up(mark.place(), 9 * (1 - planted) * (1 - planted));
                float half = HIGH / 2;
                Vec3 side = aside(mark.way());
                // its pole is on the left of the drawing
                light.quad(Light.BANNER, up(foot, half).add(side.scale(half * 0.6)), side.scale(half * 0.62), UP.scale(half), scene.deep(), planted * all, mark.index());
                light.ground(Light.GROUND, mark.place(), 1.3f, mark.index(), scene.deep(), 0.8f * planted * all, mark.index());
                thrust(scene, light, mark, time, 1.2f, 1.3, 5);
                float far = 9;
                burst(scene, light, mark.place().add(mark.way().scale(far)), 1.8f, time - mark.at() - 1, mark.index());
            }
            light.ring(scene.place(), 9, 0.10f, scene.deep(), ramp(time, 4, 10) * all);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == 2 * mark.index() + 5) {
                    scene.sound(mark.place(), SoundEvents.ANVIL_LAND, 0.8f, 1.2f);
                }
                if (time == mark.at()) {
                    scene.sound(mark.place(), SoundEvents.TRIDENT_THROW.value(), 2.4f, 0.7f);
                    scene.sound(scene.place(), SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.6f, 0.9f);
                    scatter(scene, scene.place(), 1.5f, 10, 0.3);
                }
            }
        }
    }
}
