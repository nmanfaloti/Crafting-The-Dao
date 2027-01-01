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

/** The jaws of the Heavenly Demon, and what the elder with the scythe does: red lightning, and the pale light of the dead. See also {@link DemonWonders}. */
public final class DemonicArts {
    public static final Map<String, ArtPainter> LOOKS = Map.of(
            "scourge_jaws", new Jaws(),
            "tolling_knell", new Knell(),
            "gate_of_the_dead", new DeadGate());

    private DemonicArts() {
    }

    private static final int PALE = 0xE9E4D8;

    /** Teeth of black fire come out of the ground in a circle, and bite. */
    private static final class Jaws implements ArtPainter {
        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.4f * during(time, 0, scene.length(), 8);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark last = scene.marks().getLast();
            float bite = ramp(time, last.at() - 5, 5);
            float gone = 1 - ramp(time, last.at() + 6, 9);
            for (Mark mark : scene.marks()) {
                scene.announce(light, mark, time);
                float out = ramp(time, mark.at() - 2, 4);
                if (mark != last && out * gone > 0.01f) {
                    Vec3 in = last.place().subtract(mark.place()).normalize();
                    // each tooth leans over the prey as the jaws close
                    Vec3 rise = UP.add(in.scale(0.25 + 1.0 * bite)).normalize();
                    double high = 6.2 * out;
                    Vec3 middle = mark.place().add(rise.scale(high / 2));
                    Vec3 side = in.cross(UP);
                    light.quad(Light.FLAME, middle, side.scale(1.5), rise.scale(high * 0.6), scene.deep(), gone, mark.index());
                    light.quad(Light.INK, middle, side.scale(0.75), rise.scale(high / 2), scene.deep(), gone, mark.index());
                    light.quad(Light.SHARD, middle, side.scale(0.7), rise.scale(high / 2), 0x3A0A12, gone, mark.index());
                    light.line(Light.CUT, mark.place(), mark.place().add(rise.scale(high)), 0.12f, scene.bright(), gone, 1);
                    burst(scene, light, mark.place(), 1.3f, time - mark.at(), mark.index());
                }
            }
            light.facing(Light.RIFT, up(last.place(), 1.8), 3.2f * ramp(time, last.at(), 3), 0.8f, scene.deep(), fade(time, last.at(), 13), 1);
            for (int i = 0; i < 5; i++) {
                float angle = i * Mth.TWO_PI / 5;
                light.bolt(up(last.place(), 1), last.place().add(4 * Mth.cos(angle), 3.4, 4 * Mth.sin(angle)), 0.4f, 0.8f, scene.bright(), fade(time, last.at(), 9), i);
            }
            burst(scene, light, last.place(), last.size() * 1.3f, time - last.at(), 2);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark last = scene.marks().getLast();
            soundAt(scene, time, SoundEvents.BLAZE_SHOOT, 1.2f, 0.5f);
            if (time == last.at()) {
                scene.tremble(0.8f);
                scene.quake(last.place(), last.size());
                scatter(scene, last.place(), last.size(), 40, 0.4);
                scene.sound(last.place(), SoundEvents.EVOKER_FANGS_ATTACK, 3, 0.5f);
                scene.sound(last.place(), SoundEvents.WITHER_BREAK_BLOCK, 1.4f, 0.7f);
            }
        }
    }

    /** The bell of the dead swings over its author. At the third stroke, someone is cut down. */
    private static final class Knell implements ArtPainter {
        private static final float HIGH = 3.6f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.6f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            float shown = during(time, 0, scene.length(), 9);
            float swing = 0.9f * Mth.sin(time * 0.2f);
            Vec3 foot = up(scene.author(), 3.8);
            light.leaning(Light.BELL, foot, HIGH, up -> 1.7f * (up < 0.7f ? 1.05f - 0.35f * up : 0.8f * (float) Math.sqrt(Math.max(0.004, 1 - Math.pow((up - 0.7) / 0.3, 2)))),
                    up -> new org.joml.Vector3f(swing * (1 - up), 0, 0), PALE, 0.9f * shown, 3);
            for (Mark mark : scene.marks(0)) {
                wave(scene, light, mark, time, 1.4f);
                light.facing(Light.SHOCK, up(foot, 1), 1.5f + 0.5f * Math.max(0, time - mark.at()), 0, PALE, fade(time, mark.at(), 10), 1);
            }
            for (Mark mark : scene.marks(1)) {
                scene.announce(light, mark, time);
                float since = time - mark.at();
                float cut = since < -4 ? 0 : 1 - ramp(since, 5, 9);
                // the scythe of a giant: a moon that falls across them
                Vec3 centre = up(mark.place(), 1.2).subtract(mark.way().scale(5));
                Vec3 side = aside(mark.way());
                float to = -1.5f + 3 * ramp(since, -4, 6);
                Vec3 lean = mark.way().add(0, 0.12, 0);
                if (to > -1.4f) {
                    light.sweep(centre, lean, side, 3, 6.2f, -1.5f, to, PALE, cut, 1);
                    light.sweep(centre, lean, side, 3.6f, 6.2f, -1.5f, to, scene.deep(), cut, 2);
                }
                burst(scene, light, mark.place(), mark.size() * 1.4f, since, 2);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks(0)) {
                if (time == mark.at()) {
                    scene.tremble(0.35f);
                    scene.sound(mark.place(), SoundEvents.BELL_BLOCK, 4, 0.5f);
                    scene.sound(mark.place(), SoundEvents.SOUL_ESCAPE.value(), 4, 0.6f);
                }
            }
            for (Mark mark : scene.marks(1)) {
                if (time == mark.at()) {
                    scene.sound(mark.place(), SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.4f);
                    scatter(scene, mark.place(), 2, 24, 0.3);
                }
            }
        }
    }

    /** A door opens behind them. What is on the other side pulls; then the scythe shuts it. */
    private static final class DeadGate implements ArtPainter {
        private static final float HIGH = 9;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.8f * during(time, 0, scene.length(), 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark pull = scene.marks(0).getFirst();
            Mark cut = scene.marks(1).getFirst();
            float rise = ramp(time, pull.from(), 14);
            float shown = rise * (1 - ramp(time, cut.at() + 5, 12));
            scene.announce(light, pull, time);
            Vec3 foot = up(pull.place().add(scene.heading().scale(1.6)), -HIGH * (1 - rise));
            light.standing(Light.GATE, foot, scene.heading(), HIGH * 0.5f, HIGH, PALE, shown, 1);
            Vec3 door = up(pull.place().add(scene.heading().scale(1.5)), 3.4);
            drawnIn(scene, light, door, pull.size() * 1.5f, time * 1.4f, shown, 44);
            for (int i = 0; i < 5; i++) {                        // what reaches out of it
                float out = 0.5f + 0.5f * Mth.sin(time * 0.16f + i * 1.9f);
                Vec3 hand = door.subtract(scene.heading().scale(1 + 3 * out)).add(scene.aside().scale((i - 2) * 1.1)).add(0, 0.8 * Mth.sin(i * 2.3f) - 1, 0);
                light.line(Light.INK, door, hand, 0.45f, scene.deep(), shown, i);
                light.quad(Light.PALM, hand, scene.aside().scale(0.6), scene.heading().scale(-0.5).add(0, 0.35, 0), scene.deep(), 0.8f * shown, i);
            }
            light.ground(Light.GROUND, pull.place(), pull.size(), 0, scene.deep(), shown, 3);
            float since = time - cut.at();
            float slash = since < -3 ? 0 : 1 - ramp(since, 5, 9);
            float to = -1.7f + 3.4f * ramp(since, -3, 5);
            if (to > -1.6f) {
                Vec3 centre = up(cut.place(), 1.4).subtract(scene.heading().scale(2));
                light.sweep(centre, scene.heading(), scene.aside().add(0, 0.25, 0), 3.4f, 8.5f, -1.7f, to, PALE, slash, 1);
                light.sweep(centre, scene.heading(), scene.aside().add(0, 0.25, 0), 4.2f, 8.5f, -1.7f, to, scene.deep(), slash, 2);
            }
            burst(scene, light, cut.place(), cut.size() * 1.3f, since, 3);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark cut = scene.marks(1).getFirst();
            if (time == 0) {
                scene.sound(scene.place(), SoundEvents.IRON_DOOR_OPEN, 3, 0.4f);
                scene.sound(scene.place(), SoundEvents.WARDEN_EMERGE, 1.6f, 0.7f);
            }
            if (time % 9 == 0 && time < cut.at()) {
                scene.sound(scene.place(), SoundEvents.SOUL_ESCAPE.value(), 4, 0.6f);
            }
            if (time == cut.at()) {
                scene.tremble(0.9f);
                scene.quake(cut.place(), cut.size());
                scatter(scene, cut.place(), cut.size(), 50, 0.45);
                scene.sound(cut.place(), SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.35f);
                scene.sound(cut.place(), SoundEvents.IRON_DOOR_CLOSE, 3, 0.4f);
            }
        }
    }
}
