package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/** The power of the demon sword. */
final class SwordArt extends LightArt {
    private static final float SWORDS_FALL = 8 * TICK;
    private static final float LAST_SWORD = 38 * TICK;

    /** Blade straight to the sky, then pointed at the enemy. */
    private static final float[][] STANCES = {{-4, 178, -20, 4, 0}, {12, 92, -40, 26, 0}};

    SwordArt(PowerPayload payload) {
        super(payload, STANCES, LAST_SWORD);
    }

    @Override
    float[] pose() {
        float[] pose = super.pose();
        float t = seconds(0) - strikeSeconds();                                   // the last sword is brought down by hand
        pose[1] = Mth.lerp(ramp(t, LAST_SWORD - 0.45f, 0.3f), pose[1], 170);
        pose[1] = Mth.lerp(ramp(t, LAST_SWORD - 0.06f, 0.08f), pose[1], 30);
        return pose;
    }

    @Override
    float pillar() {
        return 46;
    }

    @Override
    public float shake(float partialTick) {
        float t = seconds(partialTick) - strikeSeconds();
        return Math.max(super.shake(partialTick), t > SWORDS_FALL && t < LAST_SWORD ? 0.16f : 0);
    }

    @Override
    void sing(int t) {
        if (t >= 8 && t < 38 && t % 3 == 0) {
            sound(SoundEvents.TRIDENT_HIT_GROUND, 2, 0.6f + 0.5f * alea(t));
        }
    }

    @Override
    void paint(LightBrush b, float t) {
        thousandSwords(b, t);
    }

    /** The sky fills with swords, they fall as a storm, and the last one is as tall as a tower. */
    private void thousandSwords(LightBrush b, float t) {
        int fire = rgb;
        int gold = 0xFFB050;
        float z = 13;
        float height = 10.5f;
        float formed = ramp(t, -0.75f, 0.9f);
        float left = 1 - ramp(t, LAST_SWORD + 0.1f, 0.6f);
        // the wheel of swords, points down, turning over the enemy
        int count = 150;
        float fall = 0.24f;
        for (int i = 0; i < count; i++) {
            int ring = i % 5;
            float r = 1.6f + 1.9f * ring + 0.7f * alea(i);
            float w = i * 2.399f + (ring % 2 == 0 ? 1 : -1) * Math.min(t, 1.6f) * 0.7f;
            float x = r * Mth.cos(w);
            float at = z + r * Mth.sin(w);
            float leaves = SWORDS_FALL - fall + (LAST_SWORD - SWORDS_FALL - 0.35f) * alea(i + 31);
            float u = t - leaves;
            int tint = i % 4 == 0 ? gold : fire;
            float size = alea(i + 7, 1.1f, 1.8f);
            if (u < 0) {                                                          // waiting
                float born = Mth.clamp(formed * 1.8f - alea(i + 3) * 0.8f, 0, 1);
                float y = height + 0.6f * ring + 0.3f * Mth.sin(t * 3 + i) + (u > -0.12f ? 9 * (u + 0.12f) : 0);
                b.line(Light.BLADE, v(x, y + size, at), v(x, y - size, at), size * 0.30f, tint, born, i);
            } else if (u < fall) {                                                // falling
                float y = Mth.lerp(u / fall, height + 0.6f * ring, 0.9f);
                b.line(Light.SPARK, v(x, y + 11, at), v(x, y - size, at), 0.42f, tint, 0.9f, i);
                b.line(Light.BLADE, v(x, y + size, at), v(x, y - size, at), size * 0.30f, 0xFFD9B0, 1, i);
            } else {                                                              // planted
                float stay = u - fall;
                b.line(Light.BLADE, v(x + 0.2f * alea(i, -1, 1), 1.9f * size - 0.5f, at), v(x, -0.5f, at), size * 0.30f, tint, left * leave(stay, 0.2f, 1.6f), i);
                b.facing(Light.STAR, v(x, 0.35, at), 2.1f, i, gold, fade(stay, 0, 0.18f), i);
                b.ground(Light.SHOCK, x, GROUND + 0.01f * (i % 4), at, 2.4f * burst(stay, 0.3f), tint, fade(stay, 0, 0.35f), i);
                sparks(b, v(x, 0.3, at), 7, 9, stay, 0.45f, gold, i * 7);
                if (i % 2 == 0) {
                    dust(b, x, at, 1.3f, 3, stay, 0.7f, 0x9A5A48, i);
                }
            }
        }
        b.ground(Light.SHOCK, 0, height - 1.5f, z, 11.5f * formed, fire, 0.55f * formed * left, 3);
        if (t < 0) {
            return;
        }
        b.line(Light.CUT, v(-0.3, 1.5, 0.8), v(0, 1.6, 0.8 + 20 * burst(t, 0.1f)), 0.8f, 0xFFE0C0, fade(t, 0, 0.35f), 0);          // the order is given
        b.ground(Light.GROUND, 0, GROUND, z, 12, fire, ramp(t, SWORDS_FALL, 1.1f) * (1 - ramp(t, LAST_SWORD + 0.7f, 0.7f)), 6);
        float come = t - (LAST_SWORD - 0.62f);
        float u = t - LAST_SWORD;
        if (come > 0) {                                                           // it appears, hangs, then drops at once
            float drop = Mth.clamp((come - 0.44f) / 0.18f, 0, 1);
            float foot = Mth.lerp(drop * drop, 9, -2.2f);
            float shown = ramp(come, 0, 0.3f) * (1 - ramp(u, 0.35f, 0.75f));
            b.line(Light.PILLAR, v(0, foot, z), v(0, foot + 60, z), 5, fire, 0.3f * shown, 2);
            b.line(Light.BLADE, v(0, foot + 17, z), v(0, foot, z), 6, 0xFF6A3A, shown, 1);
        }
        if (u >= 0) {
            float blast = burst(u, 0.6f);
            dust(b, 0, z, 14, 32, u, 1.2f, 0xB06A50, 60);
            b.facing(Light.STAR, v(0, 2, z), 7 + 12 * blast, 0, 0xFFD0A0, fade(u, 0, 0.5f), 3);
            b.ground(Light.SHOCK, 0, GROUND + 0.05f, z, 19 * blast, gold, fade(u, 0, 0.7f), 5);
            b.ground(Light.SHOCK, 0, GROUND + 0.05f, z, 11 * burst(u, 0.9f), fire, fade(u, 0, 1), 8);
            sparks(b, v(0, 1, z), 220, 34, u, 1.2f, gold, 77);
            for (int i = 0; i < 8; i++) {                                         // fire runs away through the ground
                float w = i * 0.785f + 0.2f;
                float far = 15 * burst(u, 0.35f);
                b.line(Light.PILLAR, v(0.9 * far * Mth.cos(w), 0, z + 0.9 * far * Mth.sin(w)), v(0.9 * far * Mth.cos(w), 5 * leave(u, 0.05f, 0.7f) + 0.2f, z + 0.9 * far * Mth.sin(w)), 1.1f, fire, fade(u, 0, 0.75f), i);
            }
        }
    }
}
