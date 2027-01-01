package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.burst;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.shape.AvenueShape;
import net.ctd.ctdmod.skill.art.shape.EdictShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What only the emperor of the Namgung does: all kneel before him, towers fall, and an avenue of swords that he goes through in one cut. */
public final class NamgungWonders {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "kneel", new Edict(false),
            "sky_tower", new Edict(true),
            "imperial_avenue", new Avenue());

    private static final int GOLD = 0xFFD27A;

    private NamgungWonders() {
    }

    /**
     * Swords are planted, then something sweeps all the ground: only what is behind one of them is spared.
     *
     * @param towers whether it comes from swords as high as towers, and not from its author
     */
    private record Edict(boolean towers) implements ArtPainter {
        private static final float SIZE = 1.55f;
        private static final float FROM = 34;
        private static final float TOWER = 9;
        private static final float TOWER_FROM = 70;
        private static final float TOWER_FALLS = 9;
        /** Blocks that the blast goes through in a tick. */
        private static final float RUNS = 5.5f;
        private static final float HIGH = 9;
        private static final int GOES = 9;
        private static final float CURTAIN = 1.4f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return (towers ? 0.55f : 0.4f) * during(time, 0, scene.length(), 14);
        }

        private static List<Mark> swords(ArtScene scene) {
            return scene.marks().stream().filter(mark -> mark.index() >= EdictShape.SWORDS).toList();
        }

        private static List<Mark> waves(ArtScene scene) {
            return scene.marks().stream().filter(mark -> mark.index() < EdictShape.SWORDS).toList();
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            List<Mark> waves = waves(scene);
            Mark next = waves.stream().filter(wave -> time < wave.at() + 4).findFirst().orElse(waves.getLast());
            float told = during(time, next.from(), next.at() + 2, 5);
            for (Mark sword : swords(scene)) {
                float since = time - sword.at();
                if (since < 0) {
                    SkySwords.falls(scene, light, sword, time, SIZE, FROM);
                } else if (time < sword.until()) {
                    boolean stays = sword.until() == scene.length();
                    SkySwords.stands(scene, light, sword.place(), sword.way(), SIZE, since, 0.15f + 0.35f * told, stays ? 1 - ramp(time, sword.until() - GOES, GOES) : 1);
                    shelter(scene, light, sword, next, told, time);
                    burst(scene, light, sword.place(), 2, since, sword.index());
                } else {
                    Mark broke = waves.stream().filter(wave -> wave.at() <= sword.until()).reduce((a, b) -> b).orElse(next);
                    SkySwords.breaks(scene, light, sword.place(), away(broke, sword), SIZE, time - sword.until(), sword.index());
                }
            }
            for (Mark wave : waves) {
                if (towers) {
                    tower(scene, light, wave, time);
                } else {
                    presence(scene, light, wave, time);
                }
                blast(scene, light, wave, time);
            }
        }

        private static Vec3 away(Mark wave, Mark sword) {
            return sword.place().subtract(wave.place()).multiply(1, 0, 1).normalize();
        }

        /** Gold where one is spared, for the next wave. */
        private static void shelter(ArtScene scene, ArtLight light, Mark sword, Mark wave, float told, float time) {
            if (sword.until() <= wave.at() || told <= 0) {
                return;
            }
            Vec3 way = away(wave, sword);
            float beats = 0.75f + 0.25f * Mth.sin(time * 0.5f);
            light.lying(Light.GROUND, sword.place(), way, sword.length(), sword.size() * 1.25f, 0.05f, GOLD, 0.9f * told * beats, sword.index());
            for (int side = -1; side <= 1; side += 2) {
                Vec3 edge = sword.place().add(Touches.aside(way).scale(side * sword.size()));
                light.lying(Light.CUT, edge, way, sword.length(), 0.10f, 0.07f, GOLD, told, sword.index());
                // a low curtain as well: seen from afar, and by who does not look down
                light.quad(Light.VEIL, up(edge.add(way.scale(sword.length() / 2)), CURTAIN / 2), way.scale(sword.length() / 2), UP.scale(CURTAIN / 2), GOLD, 0.8f * told * beats, sword.index() + side);
            }
        }

        /** What comes out of the one before whom all kneel. */
        private static void presence(ArtScene scene, ArtLight light, Mark wave, float time) {
            float told = during(time, wave.from(), wave.at(), 4);
            float grows = ramp(time, wave.from(), wave.at() - wave.from());
            for (int i = 0; i < 4; i++) {
                float in = Mth.frac(-time * 0.055f + i * 0.25f);
                light.ring(up(wave.place(), 0.12), 12 * in + 0.4f, 0.12f, scene.deep(), told * Mth.sin(in * Mth.PI));
            }
            light.ground(Light.SIGIL, up(wave.place(), 0.06), 5 * grows, 0.03f * time, scene.deep(), told, 3);
            light.pillar(wave.place(), 26 * grows, 1.1f, scene.deep(), 0.8f * told);
            // the sword of the sky appears over them, and does not even need to fall
            light.greatSword(up(wave.place(), 5.5), UP, wave.way(), 2.4f, scene.deep(), 0.4f + 0.6f * grows, during(time, wave.from(), wave.at() + 10, 6));
        }

        private static void tower(ArtScene scene, ArtLight light, Mark wave, float time) {
            float left = wave.at() - time;
            float shown = ramp(time, wave.from(), 6);
            float since = -left;
            if (since < 0) {
                float down = Mth.clamp(1 - left / TOWER_FALLS, 0, 1);
                double high = TOWER_FROM * (1 - down * down * down) - SkySwords.DEEP * TOWER * down;
                light.greatSword(up(wave.place(), high), UP, Touches.aside(wave.way()), TOWER, scene.deep(), 0.7f, shown);
                light.pillar(wave.place(), TOWER_FROM, wave.length() * 0.8f, scene.deep(), 0.45f * shown);
                light.ground(Light.SIGIL, up(wave.place(), 0.08), wave.length() * 1.4f, 0.02f * time, scene.deep(), shown, 3);
            } else if (time < wave.until()) {
                SkySwords.stands(scene, light, wave.place(), Touches.aside(wave.way()), TOWER, since, 0.25f, 1 - ramp(time, wave.until() - GOES, GOES));
                burst(scene, light, wave.place(), wave.length() * 1.8f, since, 4);
                light.pillar(wave.place(), 46, wave.length() * 0.8f, scene.bright(), fade(since, 0, 8));
            }
        }

        /** A wall of wind and light that goes over all the ground. */
        private static void blast(ArtScene scene, ArtLight light, Mark wave, float time) {
            float since = time - wave.at();
            float shown = since < 0 ? 0 : 1 - ramp(since, 5, 9);
            if (shown < 0.01f) {
                return;
            }
            float far = 1 + RUNS * since;
            light.round(Light.GUST, wave.place(), HIGH, up -> far + 1.6f * up, scene.deep(), shown, 6);
            light.round(Light.PILLAR, wave.place(), HIGH * 0.55f, up -> far, scene.bright(), 0.65f * shown, 7);
            for (int i = 0; i < 3; i++) {
                light.ring(up(wave.place(), 0.15 + 1.4 * i), Math.max(0.2f, far - 0.8f * i), 0.35f - 0.08f * i, i == 0 ? scene.bright() : scene.deep(), shown);
            }
            light.ground(Light.SHOCK, up(wave.place(), 0.1), far * 1.1f, 0, scene.bright(), shown, 8);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark sword : swords(scene)) {
                if (time == sword.at()) {
                    SkySwords.strikes(scene, sword.place(), SIZE * 0.8f);
                }
                if (time == sword.until() && time < scene.length()) {
                    scene.sound(sword.place(), SoundEvents.TRIDENT_HIT_GROUND, 2, 0.5f);
                    scene.sound(sword.place(), SoundEvents.AMETHYST_CLUSTER_BREAK, 2, 0.6f);
                    scatter(scene, up(sword.place(), 2), 1.5f, 12, 0.4);
                }
            }
            for (Mark wave : waves(scene)) {
                if (time == wave.from()) {
                    scene.sound(wave.place(), SoundEvents.BEACON_POWER_SELECT, 3, 0.5f);
                }
                if (time > wave.from() && time < wave.at() && (wave.at() - time) % 10 == 0) {
                    scene.sound(wave.place(), SoundEvents.WARDEN_HEARTBEAT, 3, 0.6f);
                    scene.tremble(0.2f);
                }
                if (time == wave.at()) {
                    scene.tremble(1);
                    scene.sound(wave.place(), SoundEvents.TRIDENT_THUNDER.value(), 4, 0.5f);
                    scene.sound(wave.place(), SoundEvents.GENERIC_EXPLODE.value(), 3, 0.6f);
                    if (towers) {
                        scene.quake(wave.place(), wave.length());
                        scatter(scene, wave.place(), wave.length(), 40, 0.5);
                    }
                }
            }
        }
    }

    /** Two ranks of swords fall pair after pair; then a single cut goes from one end to the other. */
    private static final class Avenue implements ArtPainter {
        private static final float SIZE = 1.5f;
        private static final float FROM = 34;
        private static final float HIGH = 7;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.4f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (mark.index() == AvenueShape.CUT) {
                    cut(scene, light, mark, time);
                    continue;
                }
                float since = time - mark.at();
                if (since >= 0) {
                    SkySwords.stands(scene, light, mark.place(), mark.way(), SIZE, since, 0.2f, 1 - ramp(time, mark.until() - 8, 8));
                    burst(scene, light, mark.place(), mark.size() * 1.3f, since, mark.index());
                } else if (time >= mark.from()) {
                    scene.announce(light, mark, time);
                    SkySwords.falls(scene, light, mark, time, SIZE, FROM);
                }
            }
        }

        private static void cut(ArtScene scene, ArtLight light, Mark mark, float time) {
            scene.announceStrip(light, mark, time);
            float since = time - mark.at() + 2;
            if (since < 0) {
                return;
            }
            float shown = 1 - ramp(since, 7, 12);
            float reach = mark.length() * ramp(since, 0, 4);
            light.lying(Light.CUT, mark.place(), mark.way(), reach, mark.size() * 1.3f, 0.10f, scene.bright(), shown, 1);
            light.lying(Light.RIFT, mark.place(), mark.way(), reach, mark.size() * 1.5f, 0.05f, scene.deep(), shown, 2);
            Vec3 middle = mark.place().add(mark.way().scale(reach / 2));
            // the cut itself, thin and as high as the swords
            light.quad(Light.CUT, up(middle, HIGH * 0.5), UP.scale(0.5), mark.way().scale(reach / 2), scene.bright(), shown, 3);
            light.quad(Light.SLASH, up(middle, HIGH * 0.5), UP.scale(HIGH * 0.5), mark.way().scale(reach / 2), scene.deep(), 0.7f * shown, 4);
            for (int i = 0; i * 2.2 < reach; i++) {
                light.pillar(mark.place().add(mark.way().scale(i * 2.2)), HIGH * (0.8f + 0.3f * Mth.sin(i * 1.9f)), mark.size() * 0.5f, scene.deep(), 0.7f * fade(since, 0.4f * i, 9));
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time != mark.at()) {
                    continue;
                }
                if (mark.index() != AvenueShape.CUT) {
                    if (mark.index() % 2 == 0) {
                        SkySwords.strikes(scene, mark.place(), SIZE * 0.8f);
                    }
                    continue;
                }
                scene.tremble(1);
                scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 3, 0.7f);
                scene.sound(mark.place(), SoundEvents.TRIDENT_THUNDER.value(), 3, 0.8f);
                for (int i = 1; i * 5 < mark.length(); i++) {
                    Vec3 on = mark.place().add(mark.way().scale(i * 5));
                    scene.quake(on, mark.size() * 1.2f);
                    scatter(scene, on, mark.size(), 10, 0.4);
                }
            }
        }
    }
}
