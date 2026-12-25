package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.forge.weapon.Power;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The powers of the three highest swords. */
final class SwordArt extends LightArt {
    private static final float RIFT_CLOSES = 30 * TICK;
    private static final float STARS_CUT = 28 * TICK;
    private static final float SWORDS_FALL = 8 * TICK;
    private static final float LAST_SWORD = 38 * TICK;

    private static final float[][][] STANCES = {
        // blade raised high, then brought down to the ground
        {{-8, 172, 60, 8, -10}, {34, 28, -30, 34, 24}},
        // blade held back, low; then away from the body, back turned to the enemy
        {{24, -50, 40, 32, 10}, {4, 78, -34, 12, 4}},
        // blade straight to the sky, then pointed at the enemy
        {{-4, 178, -20, 4, 0}, {12, 92, -40, 26, 0}}};

    SwordArt(PowerPayload payload) {
        super(payload, STANCES, RIFT_CLOSES, STARS_CUT, LAST_SWORD);
    }

    @Override
    float[] pose() {
        float[] pose = super.pose();
        if (rank == 5) {                                                          // the last sword is brought down by hand
            float t = seconds(0) - strikeSeconds();
            pose[1] = Mth.lerp(ramp(t, LAST_SWORD - 0.45f, 0.3f), pose[1], 170);
            pose[1] = Mth.lerp(ramp(t, LAST_SWORD - 0.06f, 0.08f), pose[1], 30);
        }
        return pose;
    }

    @Override
    Vector3f heart() {
        return rank == 4 ? v(-0.5, 0.8, -0.6) : super.heart();
    }

    @Override
    float pillar() {
        return rank == 5 ? 46 : rank == 4 ? 0 : 8;
    }

    @Override
    public float shake(float partialTick) {
        float t = seconds(partialTick) - strikeSeconds();
        return Math.max(super.shake(partialTick), rank == 5 && t > SWORDS_FALL && t < LAST_SWORD ? 0.16f : 0);
    }

    @Override
    void sing(int t) {
        if (rank == 4 && t >= 0 && t % Power.STEP_TICKS == 0 && t / Power.STEP_TICKS < 7) {
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 3, 0.7f + 0.12f * t / Power.STEP_TICKS);
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.6f);
        }
        if (rank == 3 && t == 3) {
            sound(SoundEvents.PORTAL_TRIGGER, 0.7f, 1.6f);
        }
        if (rank == 5 && t >= 8 && t < 38 && t % 3 == 0) {
            sound(SoundEvents.TRIDENT_HIT_GROUND, 2, 0.6f + 0.5f * alea(t));
        }
    }

    @Override
    void doubles(FxBrush fx, float t, float partialTick) {
        if (rank == 4) {
            shadows(fx, t, partialTick);
        }
    }

    @Override
    void paint(LightBrush b, float t) {
        switch (rank) {
            case 3 -> rift(b, t);
            case 4 -> sevenStars(b, t);
            default -> thousandSwords(b, t);
        }
    }

    /** Divine: one cut from the sky to the ground opens the air; it breathes everything in, then shuts. */
    private void rift(LightBrush b, float t) {
        if (t < 0) {
            return;
        }
        int gold = rgb;
        int deep = 0xFF7A1E;
        Vector3f heart = v(0, 4, 8);
        float open = ramp(t, 0.12f, 0.35f) * (1 - ramp(t, RIFT_CLOSES - 0.14f, 0.13f));
        // the sweep of the blade, as high as a house
        float swept = burst(t, 0.16f);
        b.sweep(v(0, 1.2, 0.4), v(-0.6, 0.8, 0), v(0.48, 0.36, 0.8), 2, 7.8f, -0.9f, -0.9f + 3 * swept, gold, leave(t, 0.08f, 0.4f), 2);
        // the scar on the ground
        float scar = 17 * burst(t, 0.22f);
        float burn = fade(t, 0, 3.4f);
        b.quadOnGround(Light.CUT, 0, GROUND + 0.02f, 0.8f, scar, 0.9f, gold, burn);
        b.ground(Light.GROUND, 0, GROUND, 8, 9, deep, 0.9f * burn * ramp(t, 0.05f, 0.3f), 4);
        if (t < RIFT_CLOSES) {
            float beat = 1 + 0.05f * Mth.sin(t * 22);
            b.facingUp(Light.CUT, heart, 1.3f + open, 5.6f * burst(t - 0.12f, 0.12f), gold, ramp(t, 0.1f, 0.03f));
            b.facingUp(Light.RIFT, heart, 2.8f * open * beat, 4.8f, gold, Math.min(1, open * 3));
            for (int i = 0; i < 90; i++) {                                        // all that it breathes in
                float at = (t * alea(i, 1.1f, 2.0f) + alea(i + 60)) % 1;
                float r = (1 - at) * (1 - at) * alea(i + 5, 3.5f, 8);
                float w = i * 2.4f + at * at * 3.4f;
                float w2 = w - 0.16f;
                float y = Mth.lerp(at, alea(i + 9, 0.1f, 9), heart.y);
                b.line(Light.SPARK, v((r + 0.6f) * Mth.cos(w2), y - 0.1f, heart.z + (r + 0.6f) * Mth.sin(w2)), v(r * Mth.cos(w), y, heart.z + r * Mth.sin(w)),
                        0.06f, i % 3 == 0 ? 0xFFF0C8 : gold, open * Mth.sin(at * Mth.PI), i);
            }
        }
        float u = t - RIFT_CLOSES;                                                // and it shuts
        if (u >= 0) {
            float blast = burst(u, 0.5f);
            dust(b, 0, heart.z, 11, 26, u, 1.3f, 0xC9A06A, 3);
            b.facing(Light.STAR, heart, 5 + 9 * blast, 0, 0xFFE2A0, fade(u, 0, 0.55f), 1);
            for (int i = 0; i < 9; i++) {                                         // splinters of space
                float w = i * 0.7f + 0.3f;
                Vector3f dir = v(Mth.cos(w), Mth.sin(w), 0.25f * Mth.sin(i * 5));
                b.line(Light.CUT, new Vector3f(heart).fma(2 * blast, dir), new Vector3f(heart).fma(4 + 9 * blast, dir), 0.5f, gold, fade(u, 0, 0.4f), i);
            }
            b.ground(Light.SHOCK, 0, GROUND + 0.03f, heart.z, 15 * blast, gold, fade(u, 0, 0.6f), 2);
            b.ground(Light.SHOCK, 0, GROUND + 0.03f, heart.z, 9 * burst(u, 0.8f), deep, fade(u, 0, 0.9f), 7);
            sparks(b, heart, 160, 26, u, 1.2f, gold, 5);
        }
    }

    /** Immortal: seven dashes draw the Dipper; a silence, the moon rises, and all the cuts open at once. */
    private void sevenStars(LightBrush b, float t) {
        if (t < 0) {
            return;
        }
        int moon = 0xC6D2FF;
        int blue = 0x6E8CFF;
        float[] s = steps();
        int stars = s.length / 2;
        float step = stepSeconds();
        float end = fade(t, STARS_CUT + 0.1f, 0.6f);
        float glow = t < STARS_CUT ? 1 : end;
        float rise = ramp(t, stars * step - 0.1f, 0.5f);
        b.facing(Light.MOON, v(-6, 7 + 4 * rise, -16), 9, 0.4f, 0xDDE6FF, rise * leave(t, STARS_CUT + 0.4f, 0.8f), 0);
        b.ground(Light.GROUND, 0, GROUND, 6.5f, 10, blue, 0.7f * glow * ramp(t, 0, 0.8f), 8);
        for (int i = 0; i < stars; i++) {
            float u = t - i * step;
            if (u < 0) {
                break;
            }
            Vector3f here = v(s[2 * i], 1.1, s[2 * i + 1]);
            if (i > 0) {
                Vector3f from = v(s[2 * i - 2], 1.1, s[2 * i - 1]);
                Vector3f dir = new Vector3f(here).sub(from);
                Vector3f to = new Vector3f(from).fma(burst(u, 0.1f), dir);
                b.line(Light.CUT, new Vector3f(from).fma(-0.12f, dir), new Vector3f(to).fma(0.12f, dir), 0.55f + 0.9f * fade(u, 0, 0.25f), moon, glow * (0.45f + 0.55f * fade(u, 0, 0.4f)), i);
                for (int j = 0; j < 7; j++) {                                     // threads left by the dash
                    float off = alea(i * 9 + j, -0.9f, 0.9f);
                    b.line(Light.SPARK, new Vector3f(from).add(off * 0.4f, off, 0), new Vector3f(to).add(off * 0.2f, off * 0.6f, 0), 0.035f, j % 2 == 0 ? moon : blue, leave(u, 0.02f, 0.5f), j);
                }
                // each dash also cuts
                float side = i % 2 == 0 ? 1 : -1;
                b.sweep(here, v(side, 0.25, 0), v(0, 0, 1), 1.4f, 3.4f, -1.2f, -1.2f + 3.4f * burst(u, 0.13f), moon, leave(u, 0.04f, 0.32f), i);
            }
            float twinkle = 0.8f + 0.2f * Mth.sin(t * 17 + i * 2);
            b.facing(Light.STAR, here, (0.9f + 2.4f * fade(u, 0, 0.22f)) * twinkle, 0, moon, glow, i);
            dust(b, here.x, here.z, 1.8f, 7, u, 0.6f, 0x8FA0D8, i * 13);
        }
        for (int i = 0; i < 46; i++) {                                            // motes of moonlight hang still in the air
            float y = alea(i + 3, 0.2f, 5.5f) + 0.12f * Mth.sin(t * 2 + i);
            b.facing(Light.STAR, v(alea(i, -7, 7), y, alea(i + 50, -1, 15)), 0.16f + 0.12f * alea(i + 9), 0, i % 3 == 0 ? blue : moon, glow * ramp(t, 0.03f * (i % 20), 0.3f) * 0.9f, i);
        }
        float u = t - STARS_CUT;
        if (u < 0) {
            return;
        }
        for (int i = 0; i < 13; i++) {                                            // every cut opens in the same instant
            float w = alea(i * 3 + 1, 0, Mth.PI);
            float tilt = alea(i * 5 + 2, -0.55f, 0.55f);
            Vector3f mid = v(alea(i + 70, -3, 3), alea(i + 80, 0.8f, 3.2f), 6.5f + alea(i + 90, -4.5f, 4.5f));
            Vector3f half = v(Mth.cos(w), tilt, Mth.sin(w)).normalize(alea(i + 60, 7, 12) * burst(u, 0.09f));
            float late = u - 0.018f * i;
            b.line(Light.CUT, new Vector3f(mid).sub(half), new Vector3f(mid).add(half), 1.3f * fade(late, 0, 0.55f) + 0.05f, i % 3 == 0 ? blue : moon, late < 0 ? 0 : leave(late, 0.05f, 0.5f), i);
        }
        for (int i = 0; i < 3; i++) {
            b.sweep(v(0, 1.3 + 0.5 * i, 6.5), v(Mth.cos(i * 2.1f), 0.1 * (i - 1), Mth.sin(i * 2.1f)), v(-Mth.sin(i * 2.1f), 0.12, Mth.cos(i * 2.1f)), 5, 8.5f + i, 0,
                    3.6f * burst(u, 0.2f), moon, leave(u, 0.05f, 0.45f), i + 20);
        }
        b.facing(Light.STAR, v(0, 1.8, 6.5), 4 + 9 * burst(u, 0.3f), 0.3f, 0xE8EDFF, fade(u, 0, 0.4f), 2);
        b.ground(Light.SHOCK, 0, GROUND + 0.02f, 6.5f, 14 * burst(u, 0.5f), moon, fade(u, 0, 0.6f), 4);
        dust(b, 0, 6.5f, 10, 22, u, 1.1f, 0x9AA8DA, 40);
        sparks(b, v(0, 1.6, 6.5), 130, 24, u, 1.1f, moon, 31);
    }

    /** Primordial: the sky fills with swords, they fall as a storm, and the last one is as tall as a tower. */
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
