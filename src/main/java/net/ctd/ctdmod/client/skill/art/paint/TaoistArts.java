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

/** The Taoists: thunder that obeys what is written. */
public final class TaoistArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "thunder_talisman", new Talismans(),
            "five_thunders", new Talismans(),
            "dipper_altar", new DipperAltar());

    private TaoistArts() {
    }

    private static final double SKY = 26;

    private static void thunder(ArtScene scene, ArtLight light, Mark mark, float time) {
        float since = time - mark.at();
        float shown = since < 0 ? 0 : 1 - ramp(since, 3, 7);
        if (shown > 0.01f) {
            Vec3 from = up(mark.place(), SKY).add(3 * Mth.sin(mark.index() * 2), 0, 3 * Mth.cos(mark.index() * 3));
            light.bolt(from, mark.place(), 0.55f + 0.25f * mark.size(), 1.6f, scene.deep(), shown, mark.index() + 1);
            light.bolt(from, mark.place().add(1.2, 0, 0.7), 0.4f, 2.6f, scene.bright(), 0.8f * shown, mark.index() + 9);
            for (int i = 0; i < 6; i++) {                        // it runs over the ground
                float angle = mark.index() + i * Mth.TWO_PI / 6;
                light.bolt(up(mark.place(), 0.15), mark.place().add(mark.size() * 1.3 * Mth.cos(angle), 0.15, mark.size() * 1.3 * Mth.sin(angle)), 0.25f, 0.4f, scene.bright(), shown, i);
            }
        }
        burst(scene, light, mark.place(), mark.size() * 1.2f, since, mark.index());
    }

    private static void rumble(ArtScene scene, Mark mark, int time) {
        if (time == mark.at()) {
            scene.sound(mark.place(), SoundEvents.LIGHTNING_BOLT_IMPACT, 2.4f, 0.8f + 0.05f * mark.index());
            scene.sound(mark.place(), SoundEvents.TRIDENT_THUNDER.value(), 1.6f, 1.1f);
            scatter(scene, mark.place(), mark.size(), 12, 0.3);
            scene.quake(mark.place(), mark.size());
        }
    }

    /** Paper hangs over each place that will be struck; the last one calls the greatest bolt. */
    private static final class Talismans implements ArtPainter {
        @Override
        public float gloom(ArtScene scene, float time) {
            return (scene.marks().size() > 1 ? 0.45f : 0.2f) * during(time, 0, scene.length(), 8);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float flown = ramp(time, 0, 9);
                float shown = flown * (1 - ramp(time, mark.at(), 4));
                float half = 0.8f + 0.25f * mark.size();
                Vec3 hangs = up(mark.place(), 2.2 + 0.15 * Mth.sin(time * 0.3f + mark.index()));
                Vec3 at = up(scene.origin(), 1.2).lerp(hangs, flown);
                float turn = time * 0.10f * (1 - flown * 0.7f) + mark.index();
                Vec3 u = new Vec3(Mth.cos(turn), 0, Mth.sin(turn));
                light.quad(Light.TALISMAN, up(at, half), u.scale(half), UP.scale(half), 0xC4161C, shown, mark.index());
                light.ground(Light.SEAL, mark.place(), mark.size() * 1.05f, 0.03f * time, scene.deep(), 0.6f * shown, 1);
                thunder(scene, light, mark, time);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                rumble(scene, mark, time);
            }
        }
    }

    /** Seven stars are lit, seven bolts come from them; then the general of the North lowers his sword. */
    private static final class DipperAltar implements ArtPainter {
        private static final double STARS = 15;
        private static final float GIANT = 19;
        private static final float SWORD = 17;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.75f * during(time, 0, scene.length(), 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark before = null;
            float sky = 1 - ramp(time, scene.length() - 12, 12);
            for (Mark mark : scene.marks(0)) {
                scene.announce(light, mark, time);
                float lit = ramp(time, 2 + 2 * mark.index(), 5) * sky;
                Vec3 star = up(mark.place(), STARS);
                light.facing(Light.STAR, star, 2.2f + 1.5f * fade(time, mark.at(), 6), 0, scene.bright(), lit, mark.index());
                if (before != null) {
                    light.line(Light.CUT, up(before.place(), STARS), star, 0.14f, scene.deep(), lit, 1);
                    light.line(Light.CUT, up(before.place(), 0.1), up(mark.place(), 0.1), 0.12f, scene.deep(), 0.8f * lit, 2);
                }
                before = mark;
                thunder(scene, light, mark, time);
            }
            for (Mark mark : scene.marks(1)) {
                scene.announce(light, mark, time);
                float come = Mth.clamp((time - mark.from()) / (mark.at() - mark.from()), 0, 1);
                float shown = ramp(time, mark.from() - 8, 10) * (1 - ramp(time, mark.at() + 9, 11));
                Vec3 behind = mark.place().add(mark.way().scale(7));
                light.hologram(scene.body(), "air_slam", Math.min(1, 1.2f * come), ramp(time, mark.at() - 3, 3), behind, mark.way().reverse(), GIANT, scene.deep(), 0.9f * shown);
                light.facing(Light.SEAL, up(behind, GIANT * 0.8), 6, 0.01f * time, scene.deep(), 0.55f * shown, 1);
                double high = 16 * (1 - come * come * come);
                light.line(Light.BLADE, up(mark.place(), high + SWORD), up(mark.place(), high - 0.8), 2.4f, scene.bright(), shown, 1);
                light.line(Light.BLADE, up(mark.place(), high + SWORD), up(mark.place(), high - 0.8), 3, scene.deep(), 0.6f * shown, 2);
                light.pillar(mark.place(), 22, mark.size(), scene.deep(), fade(time, mark.at(), 12));
                burst(scene, light, mark.place(), mark.size() * 1.5f, time - mark.at(), 4);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                rumble(scene, mark, time);
            }
            if (time < 16 && time % 2 == 0) {
                scene.sound(scene.place(), SoundEvents.AMETHYST_BLOCK_CHIME, 3, 0.6f + 0.08f * time);
            }
            for (Mark mark : scene.marks(1)) {
                if (time == mark.at()) {
                    scene.tremble(1);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 3, 0.7f);
                }
            }
        }
    }
}
