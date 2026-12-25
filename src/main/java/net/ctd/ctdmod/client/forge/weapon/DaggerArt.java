package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The powers of the three highest daggers. */
final class DaggerArt extends LightArt {
    private static final float SUN_BACK = 30 * TICK;
    private static final float MIRROR_BREAKS = 8 * TICK;
    private static final float EYE_SHUTS = 32 * TICK;

    /** Lean, right arm, left arm, legs, wrist. */
    private static final float[][][] STANCES = {
        // dagger drawn before the eyes; then a cut backwards
        {{6, 110, 30, 18, 60}, {34, -60, 60, 40, -40}},
        // still as a reflection; then the stab
        {{0, 60, 10, 0, 90}, {20, 95, -40, 30, 0}},
        // kneeling, dagger in the ground; then the hand shuts
        {{44, 30, 10, 50, 40}, {-10, 120, 100, 16, 0}}};

    DaggerArt(PowerPayload payload) {
        super(payload, STANCES, SUN_BACK, MIRROR_BREAKS, EYE_SHUTS);
    }

    @Override
    Vector3f heart() {
        return rank == 5 ? v(-0.3, 0.3, 0.6) : v(-0.3, 1.4, 0.5);
    }

    @Override
    float dark(float t) {
        return super.dark(t) * (rank == 3 ? 1.3f : 1);
    }

    @Override
    void sing(int t) {
        if (rank == 3 && t >= 6 && t < 30 && t % 3 == 0) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 1.2f + 0.5f * alea(t));
        }
        if (rank == 4 && t == 8) {
            sound(SoundEvents.GLASS_BREAK, 3, 1.3f);
            sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 2, 1);
        }
        if (rank == 5 && t >= 0 && t < 30 && t % 10 == 0) {
            sound(SoundEvents.WARDEN_SONIC_CHARGE, 1.5f, 0.6f);
        }
    }

    @Override
    void paint(LightBrush b, float t) {
        switch (rank) {
            case 3 -> eclipse(b, t);
            case 4 -> reflection(b, t);
            default -> serpent(b, t);
        }
    }

    /** Divine: the sun goes out, and cuts nobody saw coming fill the night. */
    private void eclipse(LightBrush b, float t) {
        int pale = 0xFFF0C8;
        float z = 9;
        float born = ramp(t, -0.95f, 0.9f);
        float u = t - SUN_BACK;
        b.facing(Light.ECLIPSE, v(0, 12, z + 14), 11 * (0.7f + 0.3f * born) + 7 * burst(u, 0.4f), 0, rgb, born * leave(u, 0.25f, 0.5f), 1);
        if (t < 0) {
            return;
        }
        b.ground(Light.GROUND, 0, GROUND, z, 9, rgb, 0.55f * leave(u, 0.4f, 0.7f) * ramp(t, 0, 0.4f), 2);
        for (int i = 0; i < 34; i++) {                                            // the cuts, quicker and quicker
            float at = 0.12f + 1.3f * Mth.sqrt(i / 34f);
            float late = t - at;
            if (late < 0) {
                break;
            }
            float w = alea(i * 3, 0, Mth.TWO_PI);
            Vector3f mid = v(alea(i + 5, -5.5f, 5.5f), alea(i + 15, 0.6f, 3.6f), z + alea(i + 25, -6, 6));
            Vector3f half = v(Mth.cos(w), alea(i + 35, -0.7f, 0.7f), Mth.sin(w)).normalize(alea(i + 45, 2.5f, 5));
            Vector3f from = new Vector3f(mid).sub(half);
            b.line(Light.CUT, from, new Vector3f(from).fma(2 * burst(late, 0.07f), half), 0.5f + 0.5f * fade(late, 0, 0.2f), i % 4 == 0 ? pale : rgb, 0.35f + 0.65f * fade(late, 0, 0.35f), i);
            b.facing(Light.STAR, mid, 2, w, pale, fade(late, 0, 0.18f), i);
            // someone passed there
            b.facing(Light.SMOKE, new Vector3f(from).fma(2, half), 1.3f, i, 0x4A3018, 0.8f * fade(late, 0, 0.4f), i);
        }
        if (u >= 0) {                                                             // all of them open when the sun comes back
            for (int i = 0; i < 12; i++) {
                float w = i * 0.524f + 0.2f;
                Vector3f half = v(Mth.cos(w), 0.25 * Mth.sin(i * 2f), Mth.sin(w)).mul(11 * burst(u, 0.08f));
                Vector3f mid = v(0, 1.6, z);
                b.line(Light.CUT, new Vector3f(mid).sub(half), new Vector3f(mid).add(half), 1.2f * fade(u, 0, 0.5f) + 0.05f, i % 2 == 0 ? pale : rgb, leave(u, 0.05f, 0.5f), i);
            }
            b.line(Light.PILLAR, v(0, 12, z + 13), v(0, 0, z), 5, pale, fade(u, 0, 0.8f), 3);
        }
        impact(b, v(0, 0.8, z), 10, u, pale, 0xFF8A2A, 0xC9A06A, 141);
    }

    /** Immortal: what was struck was only a reflection; the true one is behind. */
    private void reflection(LightBrush b, float t) {
        int pale = 0xF0EEFF;
        int blue = 0x7C8CFF;
        float still = ramp(t, -0.95f, 0.8f);
        float u = t - MIRROR_BREAKS;
        float glass = still * leave(u, 0, 0.1f);
        Vector3f here = v(0, 1.4, 1.1);
        b.ground(Light.GROUND, 0, GROUND, 0, 4, blue, 0.8f * still * leave(u, 0.7f, 0.8f), 1);         // water under the feet
        for (int i = 0; i < 3; i++) {
            float ring = (t * 0.7f + i / 3f + 2) % 1;
            b.ground(Light.SHOCK, 0, GROUND + 0.02f, 0, 4.5f * ring, pale, 0.7f * still * (1 - ring) * leave(u, 0.5f, 0.6f), i);
        }
        b.facing(Light.MOON, v(4, 6, -12), 4.5f * still, 0.3f, pale, still * leave(u, 0.5f, 0.6f), 2);
        b.quad(Light.SHOCK, here, v(1.7 * still, 0, 0), v(0, 2 * still, 0), pale, 0.9f * glass, 3);                    // the mirror
        if (t < 0) {
            return;
        }
        for (int i = 0; i < 38; i++) {                                            // it breaks
            float w = i * 2.399f;
            float r = 1.7f * Mth.sqrt(alea(i));
            float far = burst(Math.max(0, t), 1.1f) * alea(i + 5, 1, 4.5f);
            Vector3f p = new Vector3f(here).add((r + far) * Mth.cos(w), (r + 0.5f * far) * Mth.sin(w) - 1.6f * t * t, far * alea(i + 8, -0.5f, 0.8f));
            float size = alea(i + 9, 0.2f, 0.55f);
            float turn = i + t * alea(i + 7, 3, 9);
            Vector3f half = v(Mth.cos(turn), Mth.sin(turn), 0.5 * Mth.sin(turn * 1.3f)).mul(size);
            b.line(Light.SHARD, new Vector3f(p).sub(half), new Vector3f(p).add(half), 0.55f * size, i % 3 == 0 ? blue : pale, p.y < 0 ? 0 : leave(t, 0.5f, 0.6f), i);
        }
        Vector3f foe = foe();
        Vector3f back = new Vector3f(foe).mul(1, 0, 1).normalize();
        Vector3f across = v(back.z, 0, -back.x);
        b.line(Light.PILLAR, v(0, 1.2, 0), new Vector3f(foe).fma(1.5f, back), 0.8f, blue, fade(t, 0, 0.4f), 5);
        if (u >= -0.06f) {                                                        // one stab from behind, then the crescents
            b.line(Light.CUT, new Vector3f(foe).fma(3.5f, back), new Vector3f(foe).fma(-5 * burst(u + 0.06f, 0.1f), back), 0.8f, pale, leave(u, 0.08f, 0.45f), 6);
        }
        for (int i = 0; i < 5; i++) {
            float late = u - 0.05f * i;
            float tilt = -0.9f + 0.45f * i;
            b.sweep(foe, v(across.x, tilt, across.z).normalize(), new Vector3f(back).mul(i % 2 == 0 ? 1 : -1), 1.8f, 3.6f + 0.3f * i, -0.3f, -0.3f + 3.6f * burst(late, 0.14f), i % 2 == 0 ? pale : rgb, late < 0 ? 0 : leave(late, 0.05f, 0.4f), i);
        }
        impact(b, new Vector3f(foe).sub(0, 0.6f, 0), 5.5f, u, pale, blue, 0xA0A8DC, 151);
    }

    /** Where the one it struck stands: the caster has just come behind them. */
    private Vector3f foe() {
        Entity body = Minecraft.getInstance().level.getEntity(caster);
        if (body == null) {
            return v(0, 1.2, 3);
        }
        Vec3 moved = body.position().subtract(origin).yRot(yaw * Mth.DEG_TO_RAD);
        float far = (float) moved.horizontalDistance();
        float k = far < 2 ? 0 : (far - 1.6f) / far;
        return k == 0 ? v(0, 1.2, 3) : v(moved.x * k, 1.2 + moved.y, moved.z * k);
    }

    /** Primordial: a serpent of nothing closes its ring; then the eye above it shuts, and so does the ring. */
    private void serpent(LightBrush b, float t) {
        int pale = 0xE0C8FF;
        float z = 10.5f;
        float u = t - EYE_SHUTS;
        float squeeze = ramp(t, EYE_SHUTS - 0.25f, 0.25f);
        float shown = ramp(t, -0.2f, 0.3f) * leave(u, 0.05f, 0.2f);
        float head = 0.02f + 0.98f * ramp(t, -0.1f, EYE_SHUTS - 0.1f);
        dragon(b, k -> {
            float w = -Mth.HALF_PI - 0.4f + k * 14.5f;
            float r = (7.5f - 2.4f * k) * (1 - 0.45f * squeeze) * Math.min(1, 0.4f + 5 * k);
            Vector3f p = v(r * Mth.cos(w), 0.8 + 5.4 * k + 0.35 * Mth.sin(k * 40 - t * 5), z + r * Mth.sin(w));
            return k < 0.12f ? v(0, 0.3, 0.8).lerp(p, k / 0.12f) : p;
        }, head, 0.85f, 0.85f, rgb, pale, shown, 7);
        float open = ramp(t, 0.1f, 0.45f) * (1 - ramp(t, EYE_SHUTS - 0.14f, 0.14f));
        float seen = ramp(t, 0.1f, 0.2f) * leave(u, 0.08f, 0.2f);
        b.oval(Light.EYE, v(0, 11.5, z + 4), 6.5f, 6 * open + 0.12f, 0, rgb, seen, 1);
        for (int i = 0; i < 15 && seen > 0; i++) {                                // lashes of darkness
            float w = Mth.lerp(i / 14f, 0.35f, Mth.PI - 0.35f);
            Vector3f from = v(6 * Mth.cos(w), 11.5 + 3.6 * open * Mth.sin(w), z + 4);
            b.line(Light.SPARK, new Vector3f(from).add(3 * Mth.cos(w), 3.2f * Mth.sin(w), 0), from, 0.25f, i % 2 == 0 ? rgb : pale, 0.8f * seen, i);
        }
        if (t < 0) {
            return;
        }
        b.ground(Light.RIFT, 0, GROUND + 0.02f, z, 6 * open + 0.1f, 0, rgb, 0.9f * Math.min(1, open * 2), 2);
        b.ground(Light.GROUND, 0, GROUND, z, 9, rgb, 0.8f * ramp(t, 0, 0.5f) * leave(u, 0.6f, 0.8f), 3);
        for (int beat = 0; beat < 4; beat++) {                                    // bites
            float late = t - (8 + 6 * beat) * TICK;
            float w = beat * 1.7f;
            b.sweep(v(0, 1.4, z), v(Mth.cos(w), 0.3, Mth.sin(w)), v(-Mth.sin(w), 0.2, Mth.cos(w)), 2.5f, 5.5f, 0, 3.4f * burst(late, 0.16f), beat % 2 == 0 ? pale : rgb, late < 0 ? 0 : leave(late, 0.05f, 0.35f), beat);
            b.ground(Light.SHOCK, 0, GROUND, z, 7 * burst(late, 0.3f), rgb, fade(late, 0, 0.4f), beat);
            sparks(b, v(0, 1.2, z), 36, 12, late, 0.7f, pale, beat * 21);
        }
        for (int i = 0; i < 50 && u < 0; i++) {                                   // light swallowed by the hole
            float at = (t * alea(i, 0.9f, 1.6f) + alea(i + 60)) % 1;
            float r = 8 * (1 - at) * (1 - at);
            float w = i * 2.4f + at * 3;
            b.line(Light.SPARK, v((r + 0.6) * Mth.cos(w - 0.2f), 5 * (1 - at) + 0.2, z + (r + 0.6) * Mth.sin(w - 0.2f)), v(r * Mth.cos(w), 4.6 * (1 - at) + 0.1, z + r * Mth.sin(w)), 0.07f, i % 2 == 0 ? pale : rgb, open * Mth.sin(at * Mth.PI), i);
        }
        impact(b, v(0, 0.8, z), 12, u, pale, rgb, 0x8A70B8, 161);
    }
}
