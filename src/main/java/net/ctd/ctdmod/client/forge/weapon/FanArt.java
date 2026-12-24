package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The powers of the three highest fans. */
final class FanArt extends LightArt {
    private static final float WORLD_TURNS = 24 * TICK;
    private static final float GARDEN_OPENS = 6 * TICK;
    private static final float BREATHS_MEET = 36 * TICK;

    /** Lean, right arm, left arm, legs, wrist. */
    private static final float[][][] STANCES = {
        // fan shut on the heart; then thrown open to the sky
        {{8, 40, 60, 10, 0}, {-12, 160, 120, 16, 20}},
        // fan before the face; then offered, arms open
        {{4, 120, 20, 0, 40}, {-6, 100, 60, 8, -30}},
        // fan behind; then a wide turn
        {{22, -60, 60, 36, 0}, {-10, 140, -60, 24, 40}}};

    FanArt(PowerPayload payload) {
        super(payload, STANCES, WORLD_TURNS, GARDEN_OPENS, BREATHS_MEET);
    }

    @Override
    Vector3f heart() {
        return v(-0.2, 1.5, 0.5);
    }

    @Override
    boolean gentle() {
        return rank == 4;
    }

    @Override
    void sing(int t) {
        if (rank != 4 && t == 1) {
            sound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 3, 0.6f);
        }
        if (rank == 4 && t >= 0 && t < 40 && t % 5 == 0) {
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 3, 0.8f + 0.02f * t);
        }
        if (rank == 5 && (t == 2 || t == 18)) {
            sound(SoundEvents.ENDER_DRAGON_GROWL, 1.6f, t == 2 ? 1.5f : 0.8f);
        }
    }

    @Override
    void paint(LightBrush b, float t) {
        switch (rank) {
            case 3 -> yinYang(b, t);
            case 4 -> garden(b, t);
            default -> twoDragons(b, t);
        }
    }

    /** Divine: the sign turns on the ground and all goes up; it turns back, and all comes down. */
    private void yinYang(LightBrush b, float t) {
        int pale = 0xFFF6E0;
        int night = 0x7A6AFF;
        float born = ramp(t, -0.9f, 0.9f);
        float u = t - WORLD_TURNS;
        float out = leave(u, 0.45f, 0.6f);
        float turn = 3.2f * t - (u > 0 ? 9 * u : 0);
        b.ground(Light.TAIJI, 0, GROUND + 0.02f, 0, 9.2f * born, turn, rgb, 0.85f * born * out, 1);
        b.quad(Light.TAIJI, v(0, 12, 0), v(6 * born * Mth.cos(-turn), 0, 6 * born * Mth.sin(-turn)), v(-6 * born * Mth.sin(-turn), 0, 6 * born * Mth.cos(-turn)), pale, 0.8f * born * out, 2);
        for (int i = 0; i < 8; i++) {                                             // the eight signs around it
            float w = i * 0.785f - 0.5f * t;
            for (int j = 0; j < 3; j++) {
                float r = 9.7f + 0.65f * j;
                boolean whole = (i >> j & 1) == 0;
                for (int part = -1; part <= 1; part += 2) {
                    float from = whole ? 0 : 0.3f;
                    float x = r * Mth.sin(w);
                    float z = r * Mth.cos(w);
                    b.line(Light.CUT, v(x + part * from * Mth.cos(w), 0.12, z - part * from * Mth.sin(w)), v(x + part * 1.4 * Mth.cos(w), 0.12, z - part * 1.4 * Mth.sin(w)), 0.22f, rgb, born * out, i);
                }
            }
        }
        if (t < 0) {
            return;
        }
        float down = Math.max(0, u);
        for (int i = 0; i < 80; i++) {                                            // stones and light fall upwards
            float w = i * 2.399f + 0.5f * t;
            float r = alea(i, 1.8f, 9);
            float at = (t * alea(i + 4, 0.4f, 0.8f) + alea(i + 9)) % 1;
            float y = 11 * at;
            boolean yin = i % 2 == 0;
            float back = u < 0 ? 1.3f : -1.6f;
            b.line(Light.SPARK, v(r * Mth.cos(w), y - back, r * Mth.sin(w)), v(r * Mth.cos(w), y, r * Mth.sin(w)), 0.09f, yin ? night : pale, Mth.sin(at * Mth.PI) * out, i);
        }
        for (int i = 0; i < 12; i++) {
            float w = i * 0.524f + 0.3f * t;
            float r = alea(i + 3, 4, 8.5f);
            float y = u < 0 ? 4.5f * ramp(t, 0.05f * i, 1) * alea(i + 6, 0.6f, 1.2f) : Math.max(0, 5 * alea(i + 6, 0.6f, 1.2f) - 60 * down * down);
            Vector3f half = v(0.4 * Mth.cos(t * 2 + i), 0.8, 0.4 * Mth.sin(t * 2 + i));
            b.line(Light.SHARD, v(r * Mth.cos(w), y, r * Mth.sin(w)).sub(half), v(r * Mth.cos(w), y, r * Mth.sin(w)).add(half), 0.5f, i % 2 == 0 ? rgb : night, leave(u, 0.25f, 0.4f), i);
        }
        for (int i = 0; i < 4; i++) {                                             // two winds, one light, one dark
            float w = 2.8f * t + i * Mth.HALF_PI;
            b.sweep(v(0, 1 + 1.4 * i, 0), v(Mth.cos(w), 0.08, Mth.sin(w)), v(-Mth.sin(w), 0.08, Mth.cos(w)), 6, 7.5f, 0, 2.6f, i % 2 == 0 ? rgb : night, 0.75f * ramp(t, 0.1f * i, 0.3f) * leave(u, 0, 0.3f), i);
        }
        impact(b, v(0, 0.3, 0), 12, u, pale, night, 0xC9B08A, 171);
        if (u >= 0) {
            b.quad(Light.SHOCK, v(0, Math.max(0.2f, 12 - 60 * u), 0), v(10, 0, 0), v(0, 0, 10), pale, fade(u, 0, 0.35f), 9);
        }
    }

    /** Immortal: a garden opens; friends breathe better in it, enemies fall asleep. */
    private void garden(LightBrush b, float t) {
        int pale = 0xFFF2FA;
        int leaf = 0x9CF0C0;
        float open = ramp(t, -0.8f, 1.2f);
        float out = leave(t, 1.9f, 0.8f);
        b.ground(Light.GROUND, 0, GROUND, 0, 7.5f, rgb, 0.75f * open * out, 1);
        lotus(b, v(0, 0.12, 0), 3.4f * open, open, rgb, pale, open * out);
        for (int i = 0; i < 16; i++) {                                            // flowers, one after the other
            float w = i * 2.399f;
            float r = 2.8f + 4 * Mth.sqrt(i / 16f);
            float born = ramp(t, 0.05f + 0.05f * i, 0.45f);
            lotus(b, v(r * Mth.cos(w), 0.1, r * Mth.sin(w)), alea(i, 0.7f, 1.2f) * born, born, i % 3 == 0 ? pale : rgb, pale, born * out);
            b.line(Light.SPARK, v(r * Mth.cos(w), 0.2, r * Mth.sin(w)), v(r * Mth.cos(w), 0.2 + 2.6 * born, r * Mth.sin(w)), 0.12f, leaf, 0.7f * born * out, i);
        }
        whirl(b, Light.PETAL, 0, 0, 7, 6, 90, t + 3, 0.42f, rgb, pale, open * out);
        for (int i = 0; i < 3; i++) {                                             // waves of calm
            float u = t - 0.45f * i;
            b.ground(Light.SHOCK, 0, GROUND + 0.03f, 0, 8 * burst(u, 0.9f), i % 2 == 0 ? leaf : pale, 0.8f * fade(u, 0, 1), i);
        }
        for (int i = 0; i < 26; i++) {                                            // fireflies that heal
            float at = (t * alea(i, 0.3f, 0.6f) + alea(i + 9) + 2) % 1;
            float w = i * 2.399f + t;
            float r = alea(i + 3, 0.6f, 6);
            b.facing(Light.STAR, v(r * Mth.cos(w), 0.3 + 3.6 * at, r * Mth.sin(w)), 0.35f, 0, leaf, Mth.sin(at * Mth.PI) * open * out, i);
        }
        b.facing(Light.MOON, v(0, 9, 20), 5, 0.3f, pale, open * out, 2);
    }

    /** Primordial: two dragons of wind climb around the caster, and where they meet the world is upside down. */
    private void twoDragons(LightBrush b, float t) {
        int cold = 0x8A9CFF;
        int gold = 0xFFC080;
        float u = t - BREATHS_MEET;
        float shown = ramp(t, -0.1f, 0.2f) * leave(u, 0, 0.15f);
        float head = ramp(t, -0.05f, BREATHS_MEET + 0.05f);
        for (int side = 0; side < 2; side++) {
            float start = side * Mth.PI;
            dragon(b, k -> {
                float w = start + k * 8.6f;
                float r = k < 0.8f ? 3.5f + 5.5f * Mth.sin(k / 0.8f * Mth.HALF_PI) : Mth.lerp((k - 0.8f) / 0.2f, 9, 1.2f);
                return v(r * Mth.cos(w), 0.8 + 11.5 * k * k + 0.4 * Mth.sin(k * 30 - t * 6), r * Mth.sin(w));
            }, head, 0.5f, 0.8f, side == 0 ? rgb : cold, side == 0 ? gold : 0xE0E6FF, shown, side + 3);
        }
        if (t < 0) {
            return;
        }
        float out = leave(u, 0.4f, 0.6f);
        b.ground(Light.TAIJI, 0, GROUND + 0.02f, 0, 7 * ramp(t, 0, 0.8f), 3 * t, rgb, 0.6f * out, 1);
        b.ground(Light.GROUND, 0, GROUND, 0, 11, rgb, 0.8f * ramp(t, 0, 0.6f) * out, 2);
        for (int i = 0; i < 10; i++) {                                            // the wind, in rings that rise
            float at = (t * 0.7f + i / 10f) % 1;
            float w = t * 4 + i * 2.1f;
            b.sweep(v(0, 0.4 + 10 * at, 0), v(Mth.cos(w), 0.06, Mth.sin(w)), v(-Mth.sin(w), 0.06, Mth.cos(w)), 6 + 2.5f * at, 7.5f + 2.5f * at, 0, 2.3f, i % 2 == 0 ? rgb : cold, 0.7f * Mth.sin(at * Mth.PI) * leave(u, 0, 0.2f) * ramp(t, 0, 0.3f), i);
        }
        whirl(b, Light.SPARK, 0, 0, 10, 11, 70, 2.2f * t, 0.9f, gold, cold, ramp(t, 0, 0.3f) * leave(u, 0, 0.3f));
        for (int beat = 0; beat < 4; beat++) {
            float late = t - (4 + 8 * beat) * TICK;
            b.ground(Light.SHOCK, 0, GROUND + 0.04f, 0, 11 * burst(late, 0.45f), beat % 2 == 0 ? gold : cold, fade(late, 0, 0.5f), beat);
        }
        if (u >= 0) {                                                             // the sky and the ground change places
            b.facing(Light.TAIJI, v(0, 12.5, 0), 6 * burst(u, 0.25f), -8 * u, gold, leave(u, 0.35f, 0.4f), 6);
            for (int i = 0; i < 14; i++) {
                float w = i * 0.449f;
                float r = 8.5f;
                boolean up = i % 2 == 0;
                float l = 12 * burst(u, 0.2f);
                b.line(Light.PILLAR, v(r * Mth.cos(w), up ? 0 : 12, r * Mth.sin(w)), v(r * Mth.cos(w), up ? l : 12 - l, r * Mth.sin(w)), 1.2f, up ? rgb : cold, fade(u, 0, 0.8f), i);
            }
        }
        impact(b, v(0, 0.3, 0), 13, u, gold, cold, 0xA87A6A, 181);
    }
}
