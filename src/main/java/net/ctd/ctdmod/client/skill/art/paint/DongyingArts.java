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

/** Dongying: a blade that is not seen. The rest is in {@link DongyingWonders}. */
public final class DongyingArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "silent_lightning", new Silent());

    private DongyingArts() {
    }

    /** A single thread of light. Only then does the air open. */
    private static final class Silent implements ArtPainter {
        private static final float LATER = 4;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                float since = time - mark.at();
                if (since < 0) {
                    continue;
                }
                Vec3 side = aside(mark.way());
                Vec3 far = mark.place().add(mark.way().scale(mark.length()));
                light.line(Light.CUT, up(mark.place(), 1.25), up(far, 1.05), 0.12f, 0xFFFFFF, 1 - ramp(since, 5, 6), 1);
                float open = ramp(since, LATER, 3) * (1 - ramp(since, LATER + 4, 8));
                Vec3 middle = up(mark.place().add(mark.way().scale(mark.length() / 2)), 1.15);
                light.quad(Light.VEIL, middle, side.scale(mark.size() * 1.3).add(0, 0.2, 0), mark.way().scale(mark.length() / 2), scene.deep(), open, 1);
                light.quad(Light.CUT, middle, side.scale(mark.size() * 0.8).add(0, 0.12, 0), mark.way().scale(mark.length() / 2), scene.bright(), open, 2);
                for (int i = -2; i <= 2; i++) {
                    Vec3 off = side.scale(0.35 * i * (1 + 0.15 * since));
                    light.line(Light.CUT, up(mark.place(), 1.2 + 0.1 * i).add(off), up(far, 1.05 + 0.1 * i).add(off), 0.06f, scene.bright(), 0.8f * open, i + 3);
                }
                light.lying(Light.GROUND, mark.place(), mark.way(), mark.length(), mark.size(), 0, scene.deep(), open, 1);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at() + LATER) {
                    Vec3 on = mark.place().add(mark.way().scale(mark.length() / 2));
                    scene.sound(on, SoundEvents.PLAYER_ATTACK_SWEEP, 2, 1.6f);
                    scene.sound(on, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4f, 1.5f);
                    for (int i = 0; i < 12; i++) {
                        scene.petals().fling(up(mark.place().add(mark.way().scale(mark.length() * i / 12)), 1.1), mark.way().scale(0.1), 0.12);
                    }
                }
            }
        }
    }
}
