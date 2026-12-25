package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The powers of the three highest axes. */
final class AxeArt extends LightArt {
    private static final float WORLD_BREAKS = 34 * TICK;
    private static final float MOUNTAIN_FALLS = 12 * TICK;
    private static final float ARM_FALLS = 24 * TICK;

    /** Lean, right arm, left arm, legs, wrist. */
    private static final float[][][] STANCES = {
        // axe over the head; then planted in the ground
        {{-12, 170, 165, 14, -20}, {40, 20, 20, 50, 10}},
        // the weight on the shoulder; then thrown ahead
        {{16, 135, 150, 44, -40}, {30, 40, 60, 30, 20}},
        // axe pointed at the sky; then brought down
        {{-16, 178, -30, 20, 0}, {34, 45, -50, 46, 20}}};

    AxeArt(PowerPayload payload) {
        super(payload, STANCES, WORLD_BREAKS, MOUNTAIN_FALLS, ARM_FALLS);
    }

    @Override
    float[] pose() {
        float[] pose = super.pose();
        if (rank == 5) {                                                          // the great arm follows the hand
            float t = seconds(0) - strikeSeconds();
            pose[1] = Mth.lerp(ramp(t, 0.1f, 0.4f), pose[1], 178);
            pose[1] = Mth.lerp(ramp(t, ARM_FALLS - 0.14f, 0.12f), pose[1], 30);
        }
        return pose;
    }

    @Override
    void sing(int t) {
        if (rank == 3 && t >= 0 && t < 34 && t % 7 == 6) {
            sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.5f, 0.5f);
            sound(SoundEvents.WARDEN_HEARTBEAT, 2, 0.6f);
        }
        if (rank == 4 && t == 2) {
            sound(SoundEvents.RAVAGER_ROAR, 2, 0.5f);
        }
        if (rank == 5 && t == 4) {
            sound(SoundEvents.WARDEN_EMERGE, 2, 1.3f);
        }
    }

    @Override
    void paint(LightBrush b, float t) {
        switch (rank) {
            case 3 -> crushedWorld(b, t);
            case 4 -> mountain(b, t);
            default -> armOfChaos(b, t);
        }
    }

    /** Divine: the ground breaks around the caster, and the sky weighs on everyone else. */
    private void crushedWorld(LightBrush b, float t) {
        if (t < 0) {
            return;
        }
        int deep = 0xFF7A1E;
        float on = ramp(t, 0, 0.2f) * leave(t, WORLD_BREAKS + 0.5f, 0.7f);
        float open = burst(t, 0.35f);
        b.ground(Light.GROUND, 0, GROUND, 0, 10, deep, on, 1);
        for (int i = 0; i < 11; i++) {                                            // the ground splits
            float w = i * 0.571f + 0.3f * alea(i);
            float from = 1.4f;
            float x = from * Mth.sin(w);
            float z = from * Mth.cos(w);
            for (int j = 0; j < 4; j++) {
                float turn = w + alea(i * 5 + j, -0.45f, 0.45f);
                float l = 2.4f * Mth.clamp(open * 4 - j, 0, 1);
                b.ray(Light.CUT, x, GROUND + 0.02f, z, turn, 0, l, 0.55f - 0.08f * j, rgb, on, i + j);
                x += l * Mth.sin(turn);
                z += l * Mth.cos(turn);
            }
        }
        for (int beat = 0; beat < 5; beat++) {                                    // each beat falls from above
            float u = t - (6 + 7 * beat) * TICK;
            float come = Mth.clamp((u + 0.22f) / 0.22f, 0, 1);
            if (come > 0 && u < 0) {
                b.quad(Light.SHOCK, v(0, 9 * (1 - come * come), 0), v(9.5, 0, 0), v(0, 0, 9.5), rgb, 0.8f * come, beat);
            }
            b.ground(Light.SHOCK, 0, GROUND + 0.04f, 0, 10 * burst(u, 0.3f), 0xFFE2A0, 0.8f * fade(u, 0, 0.35f), beat);
            dust(b, 0, 0, 9, 9, u, 0.6f, 0xC9A06A, beat * 9);
        }
        for (int i = 0; i < 40; i++) {                                            // all is pulled down
            float w = i * 2.399f;
            float r = alea(i, 3, 9.5f);
            float at = (t * alea(i + 5, 1.6f, 2.6f) + alea(i + 9)) % 1;
            float y = 9 * (1 - at);
            b.line(Light.SPARK, v(r * Mth.cos(w), y + 1.8, r * Mth.sin(w)), v(r * Mth.cos(w), y, r * Mth.sin(w)), 0.09f, i % 3 == 0 ? 0xFFF0C8 : rgb, on * Mth.sin(at * Mth.PI) * leave(t, WORLD_BREAKS, 0.1f), i);
        }
        for (int i = 0; i < 12; i++) {                                            // slabs torn from the ground, waiting to fall
            float w = i * 0.524f + 0.2f;
            float r = alea(i + 3, 4.5f, 8.5f);
            float rise = ramp(t, 0.2f + 0.05f * i, 0.6f) * (1 - ramp(t, WORLD_BREAKS - 0.12f, 0.12f));
            Vector3f p = v(r * Mth.cos(w), 0.1 + 2.6 * rise * alea(i + 8, 0.6f, 1.2f), r * Mth.sin(w));
            b.line(Light.SHARD, new Vector3f(p).add(0, 0.9f, 0), new Vector3f(p).sub(0, 0.9f, 0), 0.6f, i % 2 == 0 ? rgb : deep, Math.min(1, rise * 4), i);
        }
        float u = t - WORLD_BREAKS;
        impact(b, v(0, 0.2, 0), 12, u, 0xFFE2A0, deep, 0xC9A06A, 71);
        for (int i = 0; i < 11 && u >= 0; i++) {
            float w = i * 0.571f;
            b.line(Light.PILLAR, v(6.5 * Mth.sin(w), 0, 6.5 * Mth.cos(w)), v(7.5 * Mth.sin(w), 9 * burst(u, 0.22f), 7.5 * Mth.cos(w)), 1.2f, i % 2 == 0 ? rgb : deep, fade(u, 0, 0.7f), i);
        }
    }

    /** Immortal: the caster carries a mountain, and puts it down on someone. */
    private void mountain(LightBrush b, float t) {
        int pale = 0xE6E4FF;
        float born = ramp(t, -1.05f, 0.9f);
        float drop = Mth.clamp((t - 0.12f) / (MOUNTAIN_FALLS - 0.12f), 0, 1);
        float u = t - MOUNTAIN_FALLS;
        float z = Mth.lerp(Math.min(1, drop * 1.5f), 8, 6);
        float y = t < 0.12f ? 6.6f + 1.2f * ramp(t, -0.1f, 0.2f) : Mth.lerp(drop * drop, 7.8f, 2.6f);
        float size = 3.4f * (0.3f + 0.7f * born);
        float shown = born * leave(u, 0.35f, 0.6f);
        spirit(WeaponMeshes.SPIRITS + Esprit.MONTAGNE, new Matrix4f().translate(0, y, z).rotateY(0.4f * t).scale(size), rgb, shown);
        for (int i = 0; i < 3; i++) {                                             // bands of clouds around it
            float r = size * (1.25f + 0.1f * i);
            b.quad(Light.SHOCK, v(0, y + 0.8 * i - 0.6, z), v(r, 0, 0), v(0, 0.12 * r, r), i == 1 ? pale : rgb, 0.65f * shown, i);
        }
        for (int i = 0; i < 14; i++) {
            float w = i * 0.449f + t * 0.5f;
            b.facing(Light.SMOKE, v(1.25 * size * Mth.cos(w), y + 0.5 * Mth.sin(i * 2f), z + 1.25 * size * Mth.sin(w)), 1.1f, i, 0x9C9CD8, 0.4f * shown, i);
        }
        if (t < 0) {                                                              // its weight already cracks the ground
            b.line(Light.PILLAR, v(0, 1.8, 0), v(0, y - 0.8 * size, z), 0.6f, pale, 0.7f * born, 9);
            for (int i = 0; i < 8; i++) {
                b.ray(Light.CUT, 0, GROUND + 0.02f, 0, i * 0.785f + 0.2f, 0.4f, 0.5f + 3 * born * alea(i, 0.6f, 1), 0.3f, rgb, 0.8f * born, i);
            }
            return;
        }
        b.ground(Light.SHOCK, 0, GROUND, 0, 5 * burst(t, 0.3f), pale, fade(t, 0, 0.4f), 4);
        b.ground(Light.GROUND, 0, GROUND, 6, 6, 0x6E78E0, leave(t, 1.4f, 0.8f) * ramp(t, 0, 0.2f), 5);
        for (int i = 0; i < 18 && u < 0; i++) {
            float w = i * 0.349f;
            b.line(Light.SPARK, v(2.6 * Mth.cos(w), y + 6, z + 2.6 * Mth.sin(w)), v(2.6 * Mth.cos(w), y, z + 2.6 * Mth.sin(w)), 0.12f, pale, drop, i);
        }
        impact(b, v(0, 0.4, 6), 9.5f, u, pale, rgb, 0xA8A8D8, 81);
        for (int i = 0; i < 13 && u >= 0; i++) {                                  // peaks burst out of the ground
            float w = i * 0.483f;
            float r = 4.8f + 1.6f * alea(i);
            float h = alea(i + 4, 2.2f, 4.2f) * burst(u - 0.02f * i, 0.18f);
            b.line(Light.SHARD, v(r * Mth.cos(w), -0.8, 6 + r * Mth.sin(w)), v(1.25 * r * Mth.cos(w), h, 6 + 1.25 * r * Mth.sin(w)), 0.8f, i % 2 == 0 ? rgb : pale, leave(u, 0.5f, 0.6f), i);
        }
    }

    /** Primordial: an arm comes out of the chaos, holding the same axe, as tall as a tower. */
    private void armOfChaos(LightBrush b, float t) {
        int gold = 0xFFB050;
        float born = ramp(t, -0.5f, 0.9f);
        float fall = Mth.clamp((t - ARM_FALLS + 0.20f) / 0.20f, 0, 1);
        fall *= fall;
        float u = t - ARM_FALLS;
        float shown = born * leave(u, 0.45f, 0.6f);
        // the arm reaches in from the right; the axe comes down across the view
        float turn = Mth.lerp(fall, 0.35f + 0.25f * ramp(t, 0.6f, 0.35f), -1.62f);
        Vector3f grip = v(-8.5f + fall, 4.6 - 2.6 * fall + 0.15 * Mth.sin(t * 5), 11.5);
        spirit(3 * 6 + 5, new Matrix4f().translate(grip).rotateZ(turn).scale(9.5f).translate(0, 0.35f, 0), rgb, shown);
        spirit(WeaponMeshes.SPIRITS + Esprit.POING, new Matrix4f().translate(grip).rotateZ(turn).rotateY(Mth.HALF_PI).scale(3.6f), gold, shown);
        Vector3f shoulder = v(-24, 11, 17);
        for (int i = 0; i < 22; i++) {                                            // the arm: stones bound by fire
            float k = i / 21f;
            Vector3f p = new Vector3f(grip).lerp(shoulder, k).add(-2 * (1 - k), -2.4f * Mth.sin(k * Mth.PI), 0);
            float size = 1.5f + 1.6f * k;
            float w = i * 2.4f;
            b.line(Light.SHARD, new Vector3f(p).sub(size * Mth.cos(w), size * Mth.sin(w), 0), new Vector3f(p).add(size * Mth.cos(w), size * Mth.sin(w), 0), size, i % 3 == 0 ? gold : i % 3 == 1 ? rgb : 0x9A3A28, 0.9f * shown, i);
            b.facing(Light.SMOKE, p, 1.4f * size, i + t, 0x5A2018, 0.6f * shown, i);
        }
        for (int i = 0; i < 5 && fall > 0; i++) {                                 // the air burns behind the blade
            float r = 8 + 0.9f * i;
            b.sweep(new Vector3f(grip).add(0, 0, 0.25f * (i - 2)), v(0, 1, 0), v(1, 0, 0), r * 0.55f, r, -0.4f, Mth.lerp(fall, -0.4f, 1.65f), i % 2 == 0 ? rgb : gold, leave(u, 0.02f, 0.35f), i);
        }
        if (t < 0) {
            return;
        }
        b.ground(Light.GROUND, 0, GROUND, 9, 8, rgb, ramp(t, 0.1f, 0.6f) * leave(t, 2.1f, 0.7f), 6);
        if (u >= 0) {                                                             // the ground is split in two
            float far = 18 * burst(u, 0.2f);
            b.quadOnGround(Light.CUT, 0, GROUND + 0.05f, 1, far, 2.2f, 0xFFD0A0, leave(u, 0.6f, 0.8f));
            for (int i = 0; i < 14; i++) {
                float z = 2 + 1.15f * i;
                float side = i % 2 == 0 ? 1 : -1;
                float w = u - 0.018f * i;
                b.line(Light.SHARD, v(side * 0.8, -0.8, z), v(side * 2.8, 3.6 * alea(i, 0.6f, 1.1f) * burst(w, 0.15f), z + 0.4), 0.8f, i % 3 == 0 ? gold : rgb, w < 0 ? 0 : leave(w, 0.5f, 0.6f), i);
                b.line(Light.PILLAR, v(0, 0, z), v(0, 6 * burst(w, 0.25f), z), 1, rgb, fade(w, 0, 0.7f), i);
            }
        }
        impact(b, v(0, 0.6, 11.5), 12, u, 0xFFD0A0, rgb, 0x9A5A48, 91);
    }
}
