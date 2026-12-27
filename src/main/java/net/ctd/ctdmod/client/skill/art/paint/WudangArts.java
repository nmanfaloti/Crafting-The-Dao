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

/** Wudang: ink and paper, yin and yang. */
public final class WudangArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "endless_circle", new EndlessCircle(),
            "two_into_one", new TwoIntoOne());

    private WudangArts() {
    }

    /** Two strokes of a brush that turn around each other. */
    private static void taiji(ArtScene scene, ArtLight light, Mark mark, float time, float shown) {
        float turn = -0.10f * (time - mark.from());
        float size = mark.size() * (0.3f + 0.7f * shown);
        light.ground(Light.TAIJI, mark.place(), size, turn, scene.bright(), 0.92f * shown, 1);
        light.ring(mark.place(), size, 0.12f, scene.bright(), shown);
        for (int i = 0; i < 6; i++) {
            float high = 0.5f + 0.45f * i;
            float from = turn * 1.7f + i * 2.1f;
            float far = size * (0.95f - 0.10f * i);
            if (i % 2 == 0) {
                light.sweep(up(mark.place(), high), new Vec3(1, 0, 0), new Vec3(0, 0, 1), far * 0.72f, far, from, from - 2.4f, scene.bright(), 0.8f * shown, i);
            } else {
                ink(scene, light, up(mark.place(), high), far, from, 0.9f * shown, i);
            }
        }
    }

    private static void ink(ArtScene scene, ArtLight light, Vec3 at, float far, float from, float strength, int seed) {
        Vec3[] inner = new Vec3[13];
        Vec3[] outer = new Vec3[13];
        for (int i = 0; i < 13; i++) {
            float angle = from - 2.4f * i / 12;
            Vec3 out = new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
            outer[i] = at.add(out.scale(far));
            inner[i] = at.add(out.scale(far * 0.68));
        }
        light.sheet(Light.INK, inner, outer, scene.deep(), strength, seed);
    }

    private static final class EndlessCircle implements ArtPainter {
        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float ends = mark.at() + mark.length();
                float shown = ramp(time, mark.from(), 10) * (1 - ramp(time, ends, 6));
                taiji(scene, light, mark, time, shown);
                drawnIn(scene, light, up(mark.place(), 1), mark.size() * 1.3f, time, 0.8f * shown, 22);
                burst(scene, light, mark.place(), mark.size() * 1.4f, time - ends, 3);
                light.round(Light.PILLAR, mark.place(), 5, up -> mark.size() * (0.4f + 0.12f * (time - ends)), scene.bright(), fade(time, ends, 9), 2);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at() + (int) mark.length()) {
                    scene.tremble(0.5f);
                    scatter(scene, mark.place(), mark.size(), 40, 0.4);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, 0.7f);
                } else if (time % 12 == 0 && time < mark.at() + mark.length()) {
                    scene.sound(mark.place(), SoundEvents.BREEZE_IDLE_AIR, 1.5f, 0.6f);
                }
            }
        }
    }

    /** Yin and yang turn ever faster, then are one: a single grey stroke, straight through all. */
    private static final class TwoIntoOne implements ArtPainter {
        private static final float HIGH = 7;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.45f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks(0)) {
                float ends = mark.at() + mark.length();
                float shown = ramp(time, mark.from(), 12) * (1 - ramp(time, ends - 6, 12));
                taiji(scene, light, mark, time * (1 + 0.012f * time), shown);
                drawnIn(scene, light, up(scene.author(), 1.2), mark.size() * 1.2f, time * 1.5f, 0.9f * shown, 34);
            }
            for (Mark mark : scene.marks(1)) {
                scene.announceStrip(light, mark, time);
                float since = time - mark.at();
                if (since >= 0) {
                    float reach = mark.length() * ramp(since, 0, 3);
                    float shown = 1 - ramp(since, 8, 12);
                    Vec3 middle = mark.place().add(mark.way().scale(reach / 2));
                    light.quad(Light.INK, up(middle, HIGH / 2), UP.scale(HIGH / 2), mark.way().scale(reach / 2), scene.deep(), shown, 1);
                    light.lying(Light.INK, mark.place(), mark.way(), reach, mark.size() * 1.2f, 0.1f, scene.bright(), shown, 2);
                    light.line(Light.CUT, up(mark.place(), 1.4), up(mark.place().add(mark.way().scale(reach)), 1.4), 0.5f, scene.bright(), shown, 3);
                    light.line(Light.CUT, up(mark.place(), HIGH), up(mark.place().add(mark.way().scale(reach)), HIGH), 0.25f, scene.bright(), shown, 3);
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks(1)) {
                if (time == mark.at()) {
                    scene.tremble(0.9f);
                    scene.sound(mark.place(), SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.4f);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_THUNDER.value(), 2, 0.7f);
                    for (int i = 1; i < mark.length() / 4; i++) {
                        scene.quake(mark.place().add(mark.way().scale(4 * i)), 2);
                        scatter(scene, mark.place().add(mark.way().scale(4 * i)), 2, 10, 0.3);
                    }
                }
            }
        }
    }
}
