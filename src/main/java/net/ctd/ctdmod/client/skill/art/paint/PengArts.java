package net.ctd.ctdmod.client.skill.art.paint;

import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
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

    /** A tiger that charges, its jaws open. It bounds over the ground, and its claws leave their mark. */
    private static final class Tigers implements ArtPainter {
        private static final int BODY = 5;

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
                float waits = time < track.from() ? ramp(time, track.from() - 12, 10) : 0;
                if (waits <= 0 && !isUnderWay(track, time, 7)) {
                    continue;
                }
                float shown = waits > 0 ? waits : 1 - ramp(time, track.until(), 7);
                Vec3 at = track.at(time);
                float on = Math.max(0, time - track.from());
                double leap = 0.55 * Math.abs(Mth.sin(on * 0.42f));
                float half = track.size() * 1.35f * (1 + 0.35f * ramp(time, track.until(), 6)) * (0.6f + 0.4f * Math.max(waits, Math.min(1, on)));
                Vec3 side = aside(track.way());
                for (int i = BODY; i >= 1; i--) {                    // its body, a fire that follows
                    if (on * 0.8 > i * 0.6) {
                        Vec3 back = at.subtract(track.way().scale(0.75 * i));
                        light.quad(Light.FLAME, up(back, leap + half * 0.75), side.scale(half * (1 - 0.09f * i)), UP.scale(half * (1 - 0.09f * i)), i % 2 == 0 ? scene.bright() : scene.deep(), shown * 0.6f * (1 - (float) i / (BODY + 1)), i);
                    }
                }
                light.quad(Light.TIGER, up(at, leap + half), side.scale(half), UP.scale(half), scene.deep(), shown, track.index());
                for (int claw = -1; claw <= 1; claw++) {
                    Vec3 from = at.add(side.scale(claw * 0.55 * track.size()));
                    light.line(Light.CUT, up(from.subtract(track.way().scale(Math.min(6, on * 0.8))), 0.08), up(from, 0.08), 0.16f, scene.bright(), waits > 0 ? 0 : shown, claw + 2);
                }
                burst(scene, light, at, track.size() * 1.4f, time - track.until(), track.index());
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
