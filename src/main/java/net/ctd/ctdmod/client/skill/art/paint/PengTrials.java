package net.ctd.ctdmod.client.skill.art.paint;

import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.skill.art.paint.PengArts.Leap;
import net.ctd.ctdmod.client.skill.art.paint.PengArts.Tigers;
import net.ctd.ctdmod.client.vfx.TigerBody;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Track;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static net.ctd.ctdmod.client.skill.art.ArtLight.*;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.*;

/** What the head of the Peng does, alone: the forest hunts for them. */
final class PengTrials {
    static final Map<String, ArtPainter> LOOKS = Map.of(
            "split_mountain", new Clefts(),
            "eyes_in_the_dark", new Ambush(),
            "white_tiger", new WhiteTiger(),
            "falling_bamboo", new FallingBamboo(),
            "tiger_roar", new Roar());

    private PengTrials() {
    }

    // ------------------------------------------------------------------ the ground

    /** Long clefts that run from the caster, with fire at the bottom: one jumps over them. */
    private static final class Clefts implements ArtPainter {
        private static final float STAYS = 16;
        private static final int FLAMES = 7;

        @Override
        public int stays() {
            return (int) STAYS;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                Vec3 from = track.points().getFirst();
                float all = (float) from.distanceTo(track.points().getLast());
                float warns = ramp(time, 0, 4) * (1 - ramp(time, track.from(), 3));
                light.line(Light.CUT, up(from, 0.07), up(track.points().getLast(), 0.07), 0.10f, scene.bright(), warns, track.index());
                float gone = (float) from.distanceTo(track.at(time));
                float shown = 1 - ramp(time, track.until() + 4, STAYS - 4);
                if (time < track.from() || shown <= 0) {
                    continue;
                }
                light.lying(Light.RIFT, from, track.way(), gone + 0.8f, 0.85f * track.size() * (0.4f + 0.6f * shown), 0.03f, scene.deep(), 1, track.index() + 1);
                light.lying(Light.MOLTEN, from, track.way(), gone + 0.4f, 0.40f * track.size(), 0.04f, scene.deep(), shown, track.index() + 1);
                for (int i = 0; i < FLAMES; i++) {                    // the fire comes out right behind the head
                    float far = gone - i * 0.9f;
                    if (far > 0 && far < all) {
                        light.upright(Light.FLAME, from.add(track.way().scale(far)), 0.55f, 1.5f - 0.17f * i, i % 2 == 0 ? scene.bright() : scene.deep(), 0.75f * shown * (1 - i / (float) FLAMES), i + track.index());
                    }
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Track track : scene.tracks()) {
                if (time == track.from() && track.index() == 0) {
                    scene.tremble(0.5f);
                    scene.sound(track.at(time), SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 0.6f);
                }
                if (time >= track.from() && time <= track.until()) {
                    scatter(scene, track.at(time), 0.5f, 2, 0.22);
                    if ((time - track.from()) % 5 == 0) {
                        scene.quake(track.at(time), 1.1f);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ the hunt

    /** Tigers of night: nothing but their eyes is seen until they spring. */
    private static final class Ambush extends Tigers {
        /** Ticks their eyes are seen before that, and those of a blink. */
        private static final float WATCHES = 18;
        private static final float BLINKS = 3;
        /** They are seen whole this long before they leave. */
        private static final float SPRINGS = 4;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.35f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                float size = SIZE * track.size();
                float seen = ramp(time, track.from() - SPRINGS, SPRINGS);
                if (time < track.from()) {
                    Vec3 feet = stands(track, track.from(), size);
                    float open = ramp(time, track.from() - WATCHES, 4) * (0.12f + 0.88f * Math.min(1, Math.abs(time - track.from() + WATCHES * 0.5f) / BLINKS));
                    if (time > track.from() - WATCHES) {
                        light.eyes(feet, track.way(), size * (1.35f + 0.25f * seen), open, scene.bright(), 1);
                        light.line(Light.CUT, up(track.at(track.from()), 0.06), up(track.points().getLast(), 0.06), 0.12f, scene.bright(), 0.7f * seen, track.index());
                    }
                    if (seen > 0) {
                        light.tiger(feet, track.way(), size, new TigerBody.Gait(0, 0, 1), scene.deep(), scene.bright(), seen, track.index());
                    }
                } else if (time < track.until() + FADES) {
                    run(scene, light, track, time, 1 - ramp(time, track.until(), FADES));
                }
                burst(scene, light, track.at(time), track.size() * 1.3f, time - track.until(), track.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            super.tick(scene, time);
            for (Track track : scene.tracks()) {
                if (time == Math.round(track.from() - WATCHES)) {
                    scene.sound(track.at(time), SoundEvents.BAMBOO_BREAK, 2, 0.6f);
                    scene.sound(track.at(time), SoundEvents.RAVAGER_AMBIENT, 1.6f, 0.6f);
                }
            }
        }
    }

    /** The king of them all, as high as a house. */
    private static final class WhiteTiger extends Leap {
        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.65f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Track track : scene.tracks()) {
                float comes = ramp(time, track.from() - GATHERS, GATHERS) * (1 - ramp(time, track.from(), 4));
                if (comes > 0) {                                      // how wide it will pass
                    light.lying(Light.GROUND, track.at(track.from()), track.way(), (float) track.at(track.from()).distanceTo(track.points().getLast()), track.size(), 0.03f, scene.deep(), 0.6f * comes, track.index());
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 off = up(aside(track.way()).scale(s * track.size()), 0.07);
                        light.line(Light.CUT, track.at(track.from()).add(off), track.points().getLast().add(off), 0.14f, scene.bright(), comes, s + 2);
                    }
                }
            }
            super.paint(scene, light, time);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            super.tick(scene, time);
            for (Track track : scene.tracks()) {
                if (time == Math.max(0, Math.round(track.from() - GATHERS))) {
                    scene.sound(track.at(time), SoundEvents.ENDER_DRAGON_GROWL, 2, 0.7f);
                }
                if (time > track.from() && time < track.until() && (time - track.from()) % 6 == 0) {
                    scene.tremble(0.45f);                             // each time its paws meet the ground
                    scene.quake(track.at(time), track.size() * 0.7f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the forest

    /** Great stalks, cut at the foot, that come down across the clearing. */
    private static final class FallingBamboo implements ArtPainter {
        /** Ticks it takes to grow where it falls from, and that it lies there. */
        private static final float GROWS = 5;
        private static final float LIES = 12;
        private static final float WIDE = 5;

        @Override
        public int stays() {
            return (int) LIES;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                scene.announceStrip(light, mark, time);
                float since = time - mark.at();
                if (time <= mark.from() || since > LIES || scene.isVague(mark)) {
                    continue;
                }
                float come = Mth.clamp((time - mark.from() - GROWS) / Math.max(1, mark.at() - mark.from() - GROWS), 0, 1);
                float bounce = since > 0 && since < 5 ? 0.07f * Mth.sin(Mth.PI * since / 5) : 0;
                float sinks = ramp(since, LIES - 5, 5);
                float grown = ramp(time, mark.from(), GROWS);
                light.stalk(up(mark.place(), 0.2 - 0.6 * sinks), mark.way(), Mth.HALF_PI * come * come * come - bounce, Math.max(1, Math.round(mark.length() * grown)), WIDE);
                if (since >= 0) {
                    light.lying(Light.SHOCK, mark.place(), mark.way(), mark.length(), mark.size() * 1.8f, 0.04f, scene.bright(), 1 - ramp(since, 0, 8), mark.index());
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from() + 1) {
                    scene.sound(mark.place(), SoundEvents.BAMBOO_BREAK, 2, 0.5f);
                }
                if (time == mark.at()) {
                    scene.tremble(0.3f);
                    scene.sound(mark.place(), SoundEvents.BAMBOO_FALL, 2, 0.5f);
                    for (int i = 0; i < 4; i++) {
                        scatter(scene, mark.place().add(mark.way().scale(mark.length() * (i + 0.5) / 4)), 1.5f, 6, 0.2);
                    }
                }
            }
        }
    }

    /** A roar that everyone feels, from a tiger that stands over the one who calls it. */
    private static final class Roar implements ArtPainter {
        private static final float SIZE = 3.2f;
        private static final float LASTS = 22;

        @Override
        public int stays() {
            return (int) LASTS;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark mark = scene.marks().getFirst();
            wave(scene, light, mark, time, 1.8f);
            float shown = 0.9f * ramp(time, 0, 4) * (1 - ramp(time, LASTS - 8, 8));
            if (shown > 0.01f) {
                Vec3 way = scene.heading();
                light.tiger(scene.origin().subtract(way.scale(1.5 * SIZE)), way.add(0, 0.12, 0).normalize(), SIZE, new TigerBody.Gait(0.05f * Mth.sin(time), 0, 0.35f * (1 - ramp(time, 0, 6))), scene.deep(), scene.bright(), shown, 1);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            if (time == 0) {
                scene.tremble(0.8f);
                scene.sound(scene.origin(), SoundEvents.RAVAGER_ROAR, 3, 0.5f);
                scatter(scene, scene.origin(), 2.5f, 50, 0.45);
            }
        }
    }
}
