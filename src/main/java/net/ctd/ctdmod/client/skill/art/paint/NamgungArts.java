package net.ctd.ctdmod.client.skill.art.paint;

import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static net.ctd.ctdmod.client.skill.art.ArtLight.*;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.*;

/** Namgung: the azure of the sky, and the sword of an emperor. */
public final class NamgungArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "azure_columns", new Columns(),
            "azure_decree", new Decree(),
            "sky_divided", new GiantStroke(16, 17, 16, Light.SHARD));

    private NamgungArts() {
    }

    /** Pillars of azure light, a sword in each, run ahead. */
    private static final class Columns implements ArtPainter {
        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float since = time - mark.at();
                float shown = since < 0 ? 0 : 1 - ramp(since, 7, 9);
                if (shown > 0.01f) {
                    float rise = ramp(since, 0, 3);
                    float high = 8 * rise;
                    light.pillar(mark.place(), high, mark.size() * 0.9f, scene.deep(), shown);
                    light.pillar(mark.place(), high * 0.8f, mark.size() * 0.35f, scene.bright(), shown);
                    light.line(Light.BLADE, up(mark.place(), high - 5.5), up(mark.place(), high), 0.8f, scene.bright(), shown, mark.index());
                    light.ring(up(mark.place(), high * 0.45), mark.size() * (0.8f + 0.05f * since), 0.10f, scene.bright(), shown);
                    burst(scene, light, mark.place(), mark.size() * 1.2f, since, mark.index());
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            soundAt(scene, time, SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.6f, 1);
            soundAt(scene, time, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.8f, 0.7f);
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scatter(scene, mark.place(), mark.size(), 9, 0.32);
                }
            }
        }
    }

    /** A sword as high as a tower falls, and stays there: nothing around it dares to move. */
    private static final class Decree implements ArtPainter {
        private static final float LONG = 13;

        @Override
        public int stays() {
            return 26;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.3f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float come = Mth.clamp((time - mark.from()) / (mark.at() - mark.from()), 0, 1);
                float shown = ramp(time, mark.from(), 8) * (1 - ramp(time, mark.until() + 6, 16));
                double high = 18 * (1 - come * come * come * come) - 1.2;
                light.line(Light.BLADE, up(mark.place(), high + LONG), up(mark.place(), high), 1.9f, scene.bright(), shown, 1);
                light.line(Light.BLADE, up(mark.place(), high + LONG), up(mark.place(), high), 2.5f, scene.deep(), 0.7f * shown, 2);
                light.ground(Light.SIGIL, mark.place(), mark.size() * 1.3f, 0.015f * time, scene.deep(), shown, 3);
                light.facing(Light.SIGIL, up(mark.place(), high + LONG + 1.5), 2.6f, 0.02f * time, scene.deep(), 0.7f * shown, 3);
                float after = time - mark.at();
                if (after > 0) {                                   // its weight comes down again and again
                    float ring = Mth.frac(after / 11);
                    light.ring(up(mark.place(), 5 * (1 - ring)), mark.size() * (0.3f + 0.75f * ring), 0.12f, scene.bright(), shown * Mth.sin(ring * Mth.PI));
                }
                light.pillar(mark.place(), 20, mark.size() * 0.8f, scene.deep(), fade(time, mark.at(), 12));
                burst(scene, light, mark.place(), mark.size() * 1.5f, after, 2);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.tremble(0.8f);
                    scene.quake(mark.place(), mark.size());
                    scatter(scene, mark.place(), mark.size(), 30, 0.4);
                    scene.sound(mark.place(), SoundEvents.ANVIL_LAND, 2, 0.5f);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_THUNDER.value(), 2, 0.8f);
                }
            }
        }
    }
}
