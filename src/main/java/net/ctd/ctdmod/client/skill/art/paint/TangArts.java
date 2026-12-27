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

/** The Tang: needles, poison and hidden things, green and violet. */
public final class TangArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "needle_fan", new NeedleFan(),
            "nest_wakes", new Nest(),
            "flower_rain", new FlowerRain());

    private TangArts() {
    }

    private static void needle(ArtLight light, Vec3 tail, Vec3 head, int glow, int edge, float strength, int seed) {
        light.line(Light.SPARK, tail, head, 0.16f, glow, strength, seed);
        light.line(Light.CUT, tail.lerp(head, 0.45), head, 0.05f, edge, strength, seed);
    }

    /** Five sprays of needles that can hardly be seen; the poison hangs behind them. */
    private static final class NeedleFan implements ArtPainter {
        private static final int EACH = 5;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                float since = time - mark.at();
                float shown = since < 0 ? 0 : 1 - ramp(since, 6, 8);
                if (shown < 0.01f) {
                    continue;
                }
                Vec3 side = aside(mark.way());
                for (int i = 0; i < EACH; i++) {
                    float reach = Math.min(mark.length(), 3.2f * since - 0.7f * i);
                    if (reach > 0) {
                        Vec3 from = up(mark.place(), 1.1 + 0.16 * Mth.sin(i * 2.7f)).add(side.scale(0.28 * (i - 2)));
                        Vec3 head = from.add(mark.way().scale(reach));
                        needle(light, from.add(mark.way().scale(Math.max(0, reach - 3))), head, scene.deep(), scene.bright(), shown, i);
                    }
                }
                float reach = Math.min(mark.length(), 3.2f * since);
                light.lying(Light.VEIL, mark.place(), mark.way(), reach, 0.7f, 1.0f, scene.deep(), 0.5f * shown, 2);
                for (int i = 1; i < reach / 2; i++) {
                    light.facing(Light.SMOKE, up(mark.place().add(mark.way().scale(2 * i)), 1), 0.8f + 0.05f * since, i, scene.deep(), 0.5f * shown, i + mark.index());
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            soundAt(scene, time, SoundEvents.CROSSBOW_SHOOT, 1.2f, 1.5f);
            soundAt(scene, time, SoundEvents.SPIDER_STEP, 1.5f, 1.4f);
        }
    }

    /** Iron thorns come out of the ground, threads tie them, and the web closes. */
    private static final class Nest implements ArtPainter {
        private static final int RAYS = 12;
        private static final int RINGS = 4;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                float ends = mark.at() + mark.length();
                float shown = ramp(time, mark.from(), 9) * (1 - ramp(time, ends, 10));
                float size = mark.size() * (0.4f + 0.6f * shown);
                scene.announce(light, mark, time);
                light.ground(Light.GROUND, mark.place(), size * 1.1f, 0.3f, scene.deep(), 0.9f * shown, 1);
                float pulse = 0.6f + 0.4f * Mth.sin(time * 0.45f);
                for (int i = 0; i < RAYS; i++) {
                    Vec3 rim = around(mark.place(), size, i);
                    light.line(Light.CUT, up(mark.place(), 0.12), up(rim, 0.12), 0.07f, scene.bright(), shown, i);
                    for (int ring = 1; ring <= RINGS; ring++) {
                        float far = size * ring / RINGS;
                        light.line(Light.CUT, up(around(mark.place(), far, i), 0.12), up(around(mark.place(), far, i + 1), 0.12), 0.055f, ring % 2 == 0 ? scene.bright() : scene.deep(), shown * pulse, ring);
                    }
                    double thorn = 1.3 * shown * (0.7 + 0.3 * Mth.sin(i * 2.2f));
                    Vec3 foot = around(mark.place(), size * (i % 2 == 0 ? 0.95f : 0.55f), i + 0.5f);
                    light.upright(Light.SHARD, foot, 0.28f, (float) thorn, scene.deep(), shown, i);
                }
                for (int i = 0; i < 9; i++) {
                    float way = Mth.frac(time * 0.02f + i * 0.31f);
                    light.facing(Light.SMOKE, up(around(mark.place(), size * (0.2f + 0.08f * i), i * 1.7f), 0.3 + 2.2 * way), 1.3f, i, scene.deep(), 0.75f * shown * Mth.sin(way * Mth.PI), i);
                }
            }
        }

        private static Vec3 around(Vec3 at, float far, float which) {
            float angle = Mth.TWO_PI * which / RAYS;
            return at.add(far * Mth.cos(angle), 0, far * Mth.sin(angle));
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.sound(mark.place(), SoundEvents.TRIPWIRE_CLICK_ON, 2, 0.7f);
                    scene.sound(mark.place(), SoundEvents.EVOKER_FANGS_ATTACK, 1.6f, 1.2f);
                } else if (time > mark.at() && time < mark.at() + mark.length() && time % 14 == 0) {
                    scene.sound(mark.place(), SoundEvents.SPIDER_AMBIENT, 1.2f, 0.6f);
                }
            }
        }
    }

    /** The whole sky lets go of its flowers, and each hides its needles. */
    private static final class FlowerRain implements ArtPainter {
        private static final float FROM = 15;
        private static final float FALLS = 9;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.55f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float since = time - mark.at();
                float come = Mth.clamp(1 + since / FALLS, 0, 1);
                float shown = ramp(time, mark.at() - FALLS - 8, 6) * (1 - ramp(since, 1, 7));
                if (shown > 0.01f) {
                    // the flower opens in the sky, then lets go
                    float open = ramp(time, mark.at() - FALLS - 8, 8);
                    light.ground(Light.FLOWER, up(mark.place(), FROM), 1.5f * open, mark.index() + 0.05f * time, mark.index() % 2 == 0 ? scene.deep() : scene.bright(), shown, mark.index());
                    for (int i = 0; i < 6; i++) {
                        float angle = i * 1.05f + mark.index();
                        float far = i == 0 ? 0 : 0.7f * mark.size();
                        Vec3 head = mark.place().add(far * Mth.cos(angle), FROM * (1 - come * come) + 0.2, far * Mth.sin(angle));
                        needle(light, up(head, 2.6), head, i % 2 == 0 ? scene.deep() : scene.bright(), 0xFFFFFF, come <= 0 ? 0 : shown, i);
                    }
                }
                burst(scene, light, mark.place(), mark.size() * 0.8f, since, mark.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scatter(scene, mark.place(), mark.size(), 7, 0.16);
                    scene.sound(mark.place(), SoundEvents.ARROW_HIT, 1.3f, 1.3f);
                    scene.sound(mark.place(), SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 1.3f);
                }
            }
        }
    }
}
