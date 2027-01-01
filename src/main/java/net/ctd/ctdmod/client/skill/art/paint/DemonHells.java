package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.burst;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.drawnIn;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What the Heavenly Demon opens: the ground behind them, the night in himself, and the hells below. */
public final class DemonHells {
    public static final Map<String, ArtPainter> LOOKS = Map.of("black_trail", new Trail(), "black_heart", new Heart(), "nine_hells", new Hells());

    private DemonHells() {
    }

    /** One long burn from step to step, and a fire on each. */
    private static final class Trail implements ArtPainter {
        private static final float HIGH = 2.6f;
        /** Farther than this from one step to the next, they did not walk there, in blocks. */
        private static final double APART = 6;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.35f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark before = null;
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float shown = ramp(time, mark.at(), 3) * (1 - ramp(time, mark.until() - 10, 10));
                if (shown > 0.01f) {
                    Vec3 at = mark.place();
                    if (before != null && before.place().distanceTo(at) < APART && before.place().distanceTo(at) > 0.3) {
                        Vec3 off = at.subtract(before.place());
                        light.lying(Light.INK, before.place(), off.normalize(), (float) off.length(), mark.size() * 0.9f, 0.04f, scene.deep(), shown, mark.index());
                    }
                    light.ground(Light.SCORCH, up(at, 0.05), mark.size() * 1.5f, mark.index(), scene.deep(), 0.9f * shown, mark.index());
                    float leaps = 1 + 0.9f * fade(time, mark.at(), 9);
                    light.upright(Light.PYRE, at, mark.size() * 1.3f, HIGH * leaps * shown, scene.deep(), shown * DemonWonders.seen(light, at), mark.index());
                }
                before = mark;
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.sound(mark.place(), SoundEvents.FIRECHARGE_USE, 1.2f, 0.5f + 0.03f * mark.index());
                    scene.tremble(0.12f);
                }
            }
        }
    }

    /** Arms of black fire turn in to a hole in the light. It shrinks to nothing; then all of it comes out. */
    private static final class Heart implements ArtPainter {
        private static final int ARMS = 5;
        private static final int KNOTS = 18;
        private static final float TURNS = 1.1f;
        private static final double HIGH = 2.6;
        private static final float SIZE = 2.6f;
        private static final float WALL = 7;
        private static final float RUNS = 6;
        private static final int SHUTS = 8;

        @Override
        public float gloom(ArtScene scene, float time) {
            Mark mark = scene.marks().getFirst();
            return 0.75f * during(time, 0, mark.at() + 6, 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark mark = scene.marks().getFirst();
            Vec3 foot = mark.place();
            float opens = ramp(time, mark.from(), 14);
            float shuts = ramp(time, mark.at() - SHUTS, SHUTS - 2);
            float since = time - mark.at();
            if (since < 0) {
                float shown = opens * (1 - shuts);
                light.ground(Light.SCORCH, up(foot, 0.04), mark.size() * 1.25f, 0.03f * time, scene.deep(), shown, 1);
                for (int arm = 0; arm < ARMS; arm++) {
                    arm(scene, light, mark, arm, time, shown);
                }
                // the edge of what will burst is always seen
                light.ring(up(foot, 0.1), mark.size(), 0.16f, scene.bright(), opens);
                drawnIn(scene, light, up(foot, HIGH), mark.length() * 0.8f, time * 2.2f, shown, 46);
                float size = SIZE * (0.3f + 0.7f * opens) * (1 - 0.9f * shuts) * (1 + 0.05f * Mth.sin(time * 0.9f));
                light.facing(Light.ECLIPSE, up(foot, HIGH), size, 0.05f * time, scene.deep(), opens, 1);
                light.facing(Light.STAR, up(foot, HIGH), 2.4f * shuts, time, scene.bright(), shuts, 2);
                return;
            }
            float far = Math.min(mark.size(), 1 + mark.size() * since / RUNS);
            float shown = 1 - ramp(since, 7, 10);
            light.round(Light.FIREWALL, foot, WALL, up -> far + 1.2f * up, scene.deep(), shown, 3);
            light.ground(Light.SCORCH, up(foot, 0.05), far * 1.2f, 0, scene.deep(), shown, 4);
            light.ring(up(foot, 0.15), far, 0.3f, scene.bright(), shown);
            light.pillar(foot, 20, 1.6f, scene.deep(), fade(since, 0, 12));
            burst(scene, light, foot, mark.size() * 0.6f, since, 5);
        }

        private static void arm(ArtScene scene, ArtLight light, Mark mark, int arm, float time, float shown) {
            Vec3[] inner = new Vec3[KNOTS];
            Vec3[] outer = new Vec3[KNOTS];
            for (int i = 0; i < KNOTS; i++) {
                float in = (float) i / (KNOTS - 1);
                float angle = Mth.TWO_PI * (arm / (float) ARMS + TURNS * in) + 0.11f * time;
                float off = Mth.lerp(in, mark.length() * 0.85f, 0.6f);
                float half = Mth.lerp(in, 1.5f, 0.3f);
                Vec3 way = new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
                // they rise as they come near
                Vec3 middle = mark.place().add(way.scale(off)).add(0, 0.1 + 1.9 * in * in, 0);
                inner[i] = middle.subtract(way.scale(half));
                outer[i] = middle.add(way.scale(half));
            }
            light.sheet(Light.NIGHTARC, inner, outer, scene.deep(), shown, arm);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark mark = scene.marks().getFirst();
            if (time == mark.from()) {
                scene.sound(mark.place(), SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.5f);
            }
            if (time > mark.from() && time < mark.at() - SHUTS && time % 10 == 0) {
                scene.sound(mark.place(), SoundEvents.WARDEN_HEARTBEAT, 3, 0.5f + 0.5f * time / mark.at());
                scene.tremble(0.2f);
            }
            if (time == mark.at()) {
                scene.tremble(1);
                scene.quake(mark.place(), mark.size() * 0.7f);
                scatter(scene, mark.place(), mark.size(), 60, 0.6);
                scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 3, 0.5f);
                scene.sound(mark.place(), SoundEvents.WARDEN_SONIC_BOOM, 2, 0.6f);
            }
        }
    }

    /** One wall of black fire as high as a house, all around, out of the ring that opens. */
    private static final class Hells implements ArtPainter {
        private static final float WALL = 7;
        private static final int STANDS = 9;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.55f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            List<Mark> marks = scene.marks();
            for (Mark mark : marks) {
                scene.announceRing(light, mark, time);
                float since = time - mark.at();
                float shown = ramp(since, 0, 2) * (1 - ramp(since, mark.until() - mark.at() - 3, 5));
                if (since < 0 || shown < 0.01f) {
                    continue;
                }
                Vec3 over = up(mark.place(), 0.06);
                light.round(Light.NIGHT, over, 0.02f, up -> Mth.lerp(up, mark.length(), mark.size()), scene.deep(), 0.7f * shown, mark.index());
                light.ring(over, mark.size(), 0.16f, scene.deep(), shown);
                float middle = mark.length() == 0 ? mark.size() * 0.55f : Math.min(mark.length() + 3, (mark.length() + mark.size()) / 2);
                float stands = 1 - ramp(since, STANDS - 3, 6);
                light.round(Light.FIREWALL, mark.place(), WALL * ramp(since, -1, 4), up -> middle + 0.8f * up, scene.deep(), stands, mark.index());
                light.ring(up(mark.place(), 0.2), middle, 0.35f, scene.bright(), fade(since, 0, 8));
            }
            Vec3 master = scene.author();
            light.ground(Light.SIGIL, up(master, 0.08), 2.6f, 0.05f * time, scene.deep(), during(time, 0, marks.getLast().at(), 8), 5);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from()) {
                    scene.sound(mark.place(), SoundEvents.WARDEN_HEARTBEAT, 4, 0.5f + 0.07f * mark.index());
                }
                if (time == mark.at()) {
                    scene.tremble(0.55f);
                    scatter(scene, mark.place(), mark.size(), 24, 0.4);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 2.4f, 0.6f);
                    scene.sound(mark.place(), SoundEvents.FIRECHARGE_USE, 3, 0.5f);
                }
            }
        }
    }
}
