package net.ctd.ctdmod.client.render.formation.fusion;

import net.ctd.ctdmod.formation.fusion.GuardianPhoenixPower;
import net.ctd.ctdmod.formation.fusion.PhoenixFlight;
import net.ctd.ctdmod.network.FusionScenePayload;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Optional;

/**
 * Draws a {@link GuardianPhoenixPower}: the flame over the seal, what the shield stops, and the bird. The pictures come
 * from {@code art/formations/storm_textures.py}.
 */
final class GuardianPhoenixPainter implements FusionPainter<GuardianPhoenixPower> {
    private static final RenderType WING = SceneCanvas.glow("phoenix_wing");
    private static final RenderType BODY = SceneCanvas.glow("phoenix_body");
    private static final RenderType STREAMER = SceneCanvas.glow("phoenix_streamer");
    private static final RenderType EMBER = SceneCanvas.glow("phoenix_ember");
    private static final RenderType HIT = SceneCanvas.glow("shield_hit");
    private static final int HIT_TICKS = 12;
    private static final float HIT_RADIUS = 1.9f;
    private static final int RISE_TICKS = 20;
    private static final int FADE_TICKS = 15;
    private static final int EMBERS = 28;
    private static final int EMBER_TICKS = 30;
    // The bird, in blocks before its size
    private static final float SIZE = 1.2f;
    private static final float WING_LENGTH = 5.4f;
    private static final float WING_DEPTH = 3.6f;
    /** Share of the wing before it bends. */
    private static final float WING_BEND = 0.45f;
    private static final int FLAP_TICKS = 24;
    private static final int TAIL_PARTS = 5;

    @Override
    public int ticks(GuardianPhoenixPower power, int act) {
        return switch (act) {
            case GuardianPhoenixPower.ACT_HIT -> HIT_TICKS;
            case GuardianPhoenixPower.ACT_DIVE -> PhoenixFlight.DIVE_TICKS;
            default -> power.stay() * SharedConstants.TICKS_PER_SECOND;
        };
    }

    @Override
    public int fadeTicks() {
        return FADE_TICKS;
    }

    @Override
    public AABB bounds(GuardianPhoenixPower power, Vec3 place, FusionPair pair) {
        double room = (WING_LENGTH + 1) * SIZE;
        return pair.zones().bounds().minmax(new AABB(place, place).inflate(HIT_RADIUS))
                .expandTowards(0, power.height(), 0).inflate(room, 1, room);
    }

    @Override
    public void draw(GuardianPhoenixPower power, SceneCanvas canvas) {
        switch (canvas.act().kind()) {
            case GuardianPhoenixPower.ACT_HIT -> {
                float progress = canvas.age() / HIT_TICKS;
                canvas.facing(HIT, new Vector3f(), HIT_RADIUS * Mth.lerp(progress, 0.6f, 1), SceneCanvas.WHITE,
                        1 - progress);
            }
            case FusionScenePayload.START -> drawFlight(power, canvas);
            default -> { // A dive only changes the way of the bird
            }
        }
    }

    /** The flame: it grows with what it took. */
    @Override
    public void drawSteady(GuardianPhoenixPower power, SceneCanvas canvas, float shown) {
        float full = (float) GuardianPhoenixPower.flameIn(canvas.pair().first().fusion().data()) / power.hits();
        if (full <= 0) {
            return;
        }
        float beat = 1 + 0.06f * Mth.sin(canvas.age() / 5);
        float size = Mth.lerp(full, 0.5f, 1.9f) * beat;
        canvas.standing(EMBER, 0, 0, 0.6f, 0.6f + size, size, SceneCanvas.WHITE, shown);
        canvas.standing(EMBER, 0, 0, 0.7f, 0.7f + size * 0.6f, size * 0.6f, SceneCanvas.WHITE, shown);
        for (int i = 0; i < full * power.hits(); i++) {
            float turn = Mth.TWO_PI * i / power.hits() + canvas.age() / 40;
            canvas.standing(EMBER, 1.3f * Mth.cos(turn), 1.3f * Mth.sin(turn), 0.5f, 0.9f, 0.4f, SceneCanvas.WHITE,
                    shown);
        }
    }

    private static void drawFlight(GuardianPhoenixPower power, SceneCanvas canvas) {
        PhoenixFlight flight = PhoenixFlight.over(canvas.pair().zones(), power.height());
        Optional<FusionAct> dive = canvas.latest(GuardianPhoenixPower.ACT_DIVE);
        float age = canvas.age();
        float risen = canvas.part(0, RISE_TICKS);
        float alpha = risen * canvas.fade(FADE_TICKS);
        Vec3 now = placeAt(flight, dive, canvas, age);
        Vec3 before = placeAt(flight, dive, canvas, age - 2);
        // It comes out of the flame
        Vec3 bird = canvas.act().place().add(0, 1, 0).lerp(now, Mth.sin(risen * Mth.HALF_PI));
        Vector3f forward = now.subtract(before).add(0, (1 - risen) * 0.5, 0).toVector3f().normalize();
        new Bird(canvas, canvas.at(bird), forward, alpha).draw();
        for (int i = 0; i < EMBERS; i++) { // Falling behind it
            float life = Mth.frac(age / EMBER_TICKS + (float) i / EMBERS);
            float born = age - life * EMBER_TICKS;
            if (born > RISE_TICKS / 2f) {
                Vector3f place = canvas.at(placeAt(flight, dive, canvas, born));
                float spread = 2.4f;
                place.add((canvas.chance(i) - 0.5f) * spread, (canvas.chance(i + 50) - 0.5f) - 2 * life * life,
                        (canvas.chance(i + 100) - 0.5f) * spread);
                canvas.facing(EMBER, place, 0.25f, SceneCanvas.WHITE, alpha * (1 - life));
            }
        }
    }

    private static Vec3 placeAt(PhoenixFlight flight, Optional<FusionAct> dive, SceneCanvas canvas, float age) {
        return dive.isEmpty() ? flight.at(age)
                : flight.diving(age, dive.get().place(), canvas.ageOf(dive.get()) - canvas.age() + age);
    }

    /** The bird at a place, looking forward. */
    private static final class Bird {
        private final SceneCanvas canvas;
        private final Vector3f place;
        private final Vector3f forward;
        private final Vector3f right;
        private final Vector3f up;
        private final float alpha;

        Bird(SceneCanvas canvas, Vector3f place, Vector3f forward, float alpha) {
            this.canvas = canvas;
            this.place = place;
            this.forward = forward;
            this.alpha = alpha;
            right = forward.cross(0, 1, 0, new Vector3f());
            if (right.lengthSquared() < 1e-4f) {
                right.set(1, 0, 0);
            }
            right.normalize();
            up = right.cross(forward, new Vector3f());
        }

        private Vector3f at(float side, float ahead, float over) {
            return new Vector3f(place).fma(side * SIZE, right).fma(ahead * SIZE, forward).fma(over * SIZE, up);
        }

        void draw() {
            for (int i = -1; i <= 1; i++) {
                drawStreamer(i);
            }
            float flap = Mth.sin(canvas.age() * Mth.TWO_PI / FLAP_TICKS);
            for (int side = -1; side <= 1; side += 2) {
                float root = 0.15f + 0.45f * flap;
                float tip = -0.05f + 0.6f * Mth.sin(canvas.age() * Mth.TWO_PI / FLAP_TICKS - 0.9f);
                drawWing(side, 0, WING_BEND, root, tip);
                drawWing(side, WING_BEND, 1, root, tip);
            }
            canvas.picture(BODY, at(0, 2.9f, -0.95f), at(0, 2.9f, 0.95f), at(0, -2.8f, 0.95f), at(0, -2.8f, -0.95f), 0,
                    0, 1, 1, SceneCanvas.WHITE, alpha * 0.55f);
            canvas.picture(BODY, at(-0.95f, 2.9f, 0), at(0.95f, 2.9f, 0), at(0.95f, -2.8f, 0), at(-0.95f, -2.8f, 0), 0,
                    0, 1, 1, SceneCanvas.WHITE, alpha);
        }

        private Vector3f onWing(int side, float along, float back, float root, float tip) {
            float near = Math.min(along, WING_BEND) * WING_LENGTH;
            float far = Math.max(0, along - WING_BEND) * WING_LENGTH;
            return at(side * (0.18f + near * Mth.cos(root) + far * Mth.cos(tip)), 1.75f - back * WING_DEPTH,
                    near * Mth.sin(root) + far * Mth.sin(tip));
        }

        private void drawWing(int side, float from, float to, float root, float tip) {
            canvas.picture(WING, onWing(side, from, 0, root, tip), onWing(side, to, 0, root, tip),
                    onWing(side, to, 1, root, tip), onWing(side, from, 1, root, tip), from, 0, to, 1,
                    SceneCanvas.WHITE, alpha);
        }

        private Vector3f onStreamer(int index, float side, float along) {
            float length = index == 0 ? 6.2f : 5.4f;
            float wave = canvas.age() / 9;
            return at(side + index * (0.12f + 1.5f * (float) Math.pow(along, 1.3))
                            + 0.25f * Mth.sin(4 * along + index - wave) * along, -1.9f - length * along,
                    0.55f * Mth.sin(3.4f * along + index * 0.8f - wave) * along);
        }

        private void drawStreamer(int index) {
            for (int part = 0; part < TAIL_PARTS; part++) {
                float from = (float) part / TAIL_PARTS;
                float to = (part + 1f) / TAIL_PARTS;
                canvas.picture(STREAMER, onStreamer(index, -0.5f, from), onStreamer(index, 0.5f, from),
                        onStreamer(index, 0.5f, to), onStreamer(index, -0.5f, to), 0, from, 1, to, SceneCanvas.WHITE,
                        alpha);
            }
        }
    }
}
