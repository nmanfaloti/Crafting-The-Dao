package net.ctd.ctdmod.client.skill.art.paint;

import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.TigerBody;
import net.ctd.ctdmod.skill.art.score.Track;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static net.ctd.ctdmod.client.skill.art.ArtLight.*;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.*;

/** The Peng: tigers of Qi, orange and black. */
public final class PengArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "tiger_leap", new Tigers(),
            "five_tigers", new Tigers());

    private PengArts() {
    }

    /** A tiger gathers itself, gallops, and leaps at the end with its fore paws out. Its claws leave their mark on the ground. */
    private static final class Tigers implements ArtPainter {
        /** Size of the model for one block of width of the path, and blocks of a bound for one of size. */
        private static final float SIZE = 0.88f;
        private static final float BOUND = 4.2f;
        /** Ticks it gathers itself, and those of its last leap. */
        private static final float GATHERS = 12;
        private static final float LEAPS = 7;
        private static final float JUMPS = 1.1f;
        private static final int EYES = 0xFFE27A;

        @Override
        public float gloom(ArtScene scene, float time) {
            return scene.tracks().size() > 1 ? 0.5f * during(time, 0, scene.length(), 12) : 0;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            if (scene.tracks().size() > 1) {
                float shown = during(time, 0, scene.length(), 8);
                light.ground(Light.GROUND, scene.place(), 4, 0.02f * time, scene.deep(), 0.8f * shown, 1);
                light.ring(scene.place(), 3, 0.10f, scene.bright(), shown);
            }
            for (Track track : scene.tracks()) {
                float waits = time < track.from() ? ramp(time, track.from() - GATHERS, GATHERS - 2) : 0;
                if (waits <= 0 && !isUnderWay(track, time, 8)) {
                    continue;
                }
                float shown = waits > 0 ? waits : 1 - ramp(time, track.until(), 8);
                float size = SIZE * track.size();
                float on = Mth.clamp(time - track.from(), 0, track.until() - track.from());
                float leap = waits > 0 ? 0 : ramp(time, track.until() - LEAPS, LEAPS * 0.6f);
                float air = Mth.sin(Mth.PI * Mth.clamp((time - track.until() + LEAPS) / (LEAPS + 3), 0, 1));
                float crouch = waits > 0 ? waits : 1 - ramp(time, track.from(), 3);
                double run = track.at(track.from()).distanceTo(track.at(track.from() + on));
                float stride = (float) (run / (BOUND * size)) + 0.31f * track.index();
                Vec3 at = track.at(time).subtract(track.way().scale(TigerBody.JAWS * size * 0.6));
                Vec3 side = aside(track.way());
                for (int s = -1; s <= 1; s += 2) {                    // what its claws tear open
                    for (int claw = 0; claw < 3; claw++) {
                        Vec3 from = at.add(side.scale((s * 0.24 + (claw - 1) * 0.07) * size));
                        light.line(Light.CUT, up(from.subtract(track.way().scale(Math.min(7, run))), 0.06), up(from, 0.06), 0.10f * size, scene.bright(), waits > 0 ? 0 : shown * 0.9f, claw + 2);
                    }
                }
                for (int i = 1; i <= 3 && waits <= 0; i++) {          // the fire it leaves in the air
                    Vec3 back = at.subtract(track.way().scale((0.9 + 0.8 * i) * size));
                    light.quad(Light.FLAME, up(back, (0.85 + JUMPS * air) * size), track.way().scale(1.1 * size), UP.scale(0.75 * size), i % 2 == 0 ? scene.bright() : scene.deep(),
                            shown * 0.38f * Math.min(1, on / (3f * i)), i);
                }
                Vec3 way = track.way().add(0, 0.45 * leap * Mth.cos(Mth.PI * Mth.clamp((time - track.until() + LEAPS) / (LEAPS + 3), 0, 1)), 0).normalize();
                light.tiger(up(at, JUMPS * air * size), way, size, new TigerBody.Gait(stride, leap, crouch), scene.deep(), EYES, shown, track.index());
                burst(scene, light, track.at(time), track.size() * 1.4f, time - track.until(), track.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Track track : scene.tracks()) {
                if (time == track.from()) {
                    scene.sound(track.at(time), SoundEvents.RAVAGER_ROAR, 1.6f, 0.9f + 0.05f * track.index());
                }
                if (time >= track.from() && time <= track.until() && time % 2 == 0) {
                    scatter(scene, track.at(time), track.size(), 4, 0.15);
                }
                if (time == track.until()) {
                    scene.tremble(0.5f);
                    scene.quake(track.at(time), track.size());
                    scatter(scene, track.at(time), track.size(), 24, 0.35);
                    scene.sound(track.at(time), SoundEvents.RAVAGER_ATTACK, 2, 0.7f);
                }
            }
        }
    }
}
