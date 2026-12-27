package net.ctd.ctdmod.client.skill.art.paint;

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

/**
 * A giant of light stands behind them and lowers a sword: a wall of light goes through all that is ahead.
 *
 * @param giant how high they are, in blocks
 * @param sword how long it is
 * @param high  the wall
 */
record GiantStroke(float giant, float sword, float high, Light motes) implements ArtPainter {
    /** Between two pillars of the wall, as a share of its width: closer, it is but white. */
    private static final double APART = 0.6;

    @Override
    public float gloom(ArtScene scene, float time) {
        return 0.6f * during(time, 0, scene.length(), 14);
    }

    @Override
    public void paint(ArtScene scene, ArtLight light, float time) {
        for (Mark mark : scene.marks()) {
            scene.announceStrip(light, mark, time);
            float since = time - mark.at();
            float seen = ramp(time, mark.from(), 12) * (1 - ramp(since, 6, 12));
            Vec3 behind = mark.place().subtract(mark.way().scale(0.22 * giant));
            light.standing(Light.FIGURE, behind, mark.way(), giant / 2, giant, scene.deep(), seen, 0);
            // from over his head down to the ground, in three ticks
            float fall = Mth.HALF_PI * ramp(since, -3, 3) + 0.25f * ramp(time, mark.from(), 14) - 0.25f;
            Vec3 edge = mark.way().scale(Mth.sin(fall)).add(0, Mth.cos(fall), 0);
            Vec3 hands = up(behind, giant * 0.92 * (1 - 0.75 * ramp(since, -3, 3)));
            light.line(Light.BLADE, hands, hands.add(edge.scale(sword)), 0.13f * sword, scene.bright(), seen, 1);
            if (since >= 0) {
                float shown = 1 - ramp(since, 7, 12);
                float reach = mark.length() * ramp(since, 0, 5);
                double apart = APART * mark.size();
                for (int i = 0; i * apart < reach; i++) {
                    Vec3 on = mark.place().add(mark.way().scale(i * apart));
                    light.pillar(on, high * (0.75f + 0.25f * Mth.sin(i * 1.9f)), mark.size() * 0.85f, i % 3 == 0 ? scene.bright() : scene.deep(), 0.75f * shown);
                }
                light.lying(Light.CUT, mark.place(), mark.way(), reach, mark.size() * 0.8f, 0.05f, scene.bright(), shown, 1);
                light.lying(Light.RIFT, mark.place(), mark.way(), reach, mark.size() * 1.3f, 0.02f, scene.deep(), shown, 2);
                Vec3 middle = mark.place().add(mark.way().scale(reach / 2));
                light.quad(Light.CUT, up(middle, high / 2), UP.scale(0.9), mark.way().scale(reach / 2), scene.bright(), shown, 3);
            }
        }
    }

    @Override
    public void tick(ArtScene scene, int time) {
        for (Mark mark : scene.marks()) {
            if (time == mark.from()) {
                scene.sound(mark.place(), SoundEvents.BEACON_ACTIVATE, 3, 0.6f);
            }
            if (time == mark.at()) {
                scene.tremble(1);
                scene.sound(mark.place(), SoundEvents.TRIDENT_THUNDER.value(), 3, 0.6f);
                scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 3, 0.7f);
            }
            int along = 5 * (time - mark.at());
            if (along > 0 && along < mark.length()) {
                scene.quake(mark.place().add(mark.way().scale(along)), mark.size() * 1.3f);
                scatter(scene, mark.place().add(mark.way().scale(along)), mark.size(), 14, 0.4);
            }
        }
    }
}
