package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The powers of the three highest sabres. */
final class SabreArt extends LightArt {
    private static final float WALL_BURSTS = 18 * TICK;
    private static final float MOONS_CLOSE = 23 * TICK;
    private static final float LAST_BREATH = 32 * TICK;

    /** How far ahead the dragon bites. */
    private static final float FIELD = 10.5f;

    /** Lean, right arm, left arm, legs, wrist. */
    private static final float[][][] STANCES = {
        // sabre behind the hip; then thrown wide across
        {{20, -60, 50, 34, 20}, {8, 95, -60, 30, 50}},
        // swaying backwards, sabre hanging; then bent, sabre away
        {{-22, 20, 100, 26, -20}, {30, 60, -70, 10, 30}},
        // sabre on the shoulder; then brought down with both hands
        {{-14, 150, 130, 30, -30}, {36, 50, 50, 44, 20}}};

    SabreArt(PowerPayload payload) {
        super(payload, STANCES, WALL_BURSTS, MOONS_CLOSE, LAST_BREATH);
    }

    @Override
    Vector3f heart() {
        return rank == 5 ? super.heart() : v(-0.6, 1, -0.4);
    }

    @Override
    void sing(int t) {
        if (rank == 3 && (t == 2 || t == 10)) {
            sound(SoundEvents.FIRECHARGE_USE, 2, 0.6f);
        }
        if (rank == 4 && t >= 0 && t < 18 && t % 3 == 0) {
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 2, 1.4f - 0.05f * t);
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.3f);
        }
        if (rank == 5) {
            if (t == -8) {
                sound(SoundEvents.ENDER_DRAGON_GROWL, 2, 0.6f);
            }
            if (t == 8) {
                sound(SoundEvents.EVOKER_FANGS_ATTACK, 3, 0.5f);
            }
            if (t > 12 && t < 32 && t % 4 == 0) {
                sound(SoundEvents.FIRECHARGE_USE, 2, 0.5f);
            }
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
            case 3 -> horizon(b, t);
            case 4 -> drunkenMoon(b, t);
            default -> firstFire(b, t);
        }
    }

    /** Divine: one stroke draws the horizon, and the horizon burns. */
    private void horizon(LightBrush b, float t) {
        if (t < 0) {
            return;
        }
        int gold = 0xFFD890;
        int red = 0xFF5A1E;
        float half = 1.12f;
        float swept = burst(t, 0.18f);
        for (int i = 0; i < 3; i++) {
            float r = 3.5f + 15 * burst(t - 0.05f * i, 0.45f);
            b.sweep(v(0, 1.1 + 0.25 * i, 0), v(-1, 0.05, 0), v(0, 0.16 + 0.05 * i, 1), r * 0.72f, r, 0.35f, 0.35f + 2.45f * swept, i == 1 ? red : gold, leave(t, 0.12f + 0.05f * i, 0.4f), i);
        }
        float u = t - WALL_BURSTS;
        float out = leave(t, WALL_BURSTS + 0.35f, 0.9f);
        for (int row = 0; row < 3; row++) {                                       // walls of fire, one after the other to the horizon
            float r = 7 + 5.5f * row;
            int parts = 12 + 5 * row;
            float width = r * half / parts * 1.5f;
            for (int i = 0; i < parts; i++) {
                float w = Mth.lerp((i + 0.5f) / parts, -half, half);
                float lit = ramp(t, 0.06f + 0.11f * row + 0.10f * (i + 0.5f) / parts, 0.22f);
                float h = (2.1f + 0.8f * row) * alea(i + 30 * row, 0.75f, 1.25f) * lit * (1 + 1.1f * fade(u, 0, 0.6f));
                b.quad(Light.FLAME, v(r * Mth.sin(w), h, r * Mth.cos(w)), v(width * Mth.cos(w), 0, -width * Mth.sin(w)), v(0, Math.max(0.05f, h), 0), row == 1 ? rgb : red, lit * out, i + row * 7);
            }
            Vector3f[] line = new Vector3f[25];
            for (int i = 0; i < line.length; i++) {
                float w = Mth.lerp(i / 24f, -half, half);
                line[i] = v(r * Mth.sin(w), GROUND + 0.1, r * Mth.cos(w));
            }
            float lit = out * ramp(t, 0.05f + 0.11f * row, 0.2f);
            b.ribbon(Light.CUT, line, k -> 0.5f, gold, k -> lit, true, row);
        }
        for (int i = 0; i < 70; i++) {                                            // embers
            float at = (t * alea(i, 0.5f, 1.1f) + alea(i + 60)) % 1;
            float w = alea(i + 7, -half, half);
            float r = alea(i + 17, 5, 18);
            Vector3f p = v(r * Mth.sin(w) + 0.4 * Mth.sin(t * 5 + i), 6 * at, r * Mth.cos(w));
            b.line(Light.SPARK, new Vector3f(p).sub(0, 0.5f, 0), p, 0.07f, i % 2 == 0 ? gold : rgb, out * Mth.sin(at * Mth.PI) * ramp(t, 0.1f, 0.3f), i);
        }
        b.ground(Light.GROUND, 0, GROUND, 10, 12, red, 0.9f * out * ramp(t, 0.1f, 0.3f), 9);
        impact(b, v(0, 0.5, 12), 11, u, gold, red, 0x8A5038, 41);
        for (int i = 0; i < 9 && u >= 0; i++) {                                   // columns of fire along the arc
            float w = Mth.lerp(i / 8f, -half, half);
            float r = 12.5f;
            b.line(Light.PILLAR, v(r * Mth.sin(w), 0, r * Mth.cos(w)), v(r * Mth.sin(w), 13 * burst(u, 0.2f), r * Mth.cos(w)), 1.5f, i % 2 == 0 ? gold : rgb, fade(u, 0.02f * i, 0.7f), i);
        }
    }

    /** Immortal: a drunken walk; every step leaves a moon that keeps turning, and they all close together. */
    private void drunkenMoon(LightBrush b, float t) {
        if (t < 0) {
            return;
        }
        int wine = 0xFFB8D0;
        int moon = 0xE4E0FF;
        float[] s = steps();
        float step = stepSeconds();
        b.facing(Light.MOON, v(4, 8, 22), 5.5f, 0.3f + 0.2f * Mth.sin(t * 3), moon, ramp(t, 0, 0.5f) * leave(t, MOONS_CLOSE + 0.4f, 0.7f), 0);
        b.ground(Light.GROUND, 0, GROUND, 4, 7, rgb, 0.7f * ramp(t, 0, 0.5f) * leave(t, MOONS_CLOSE + 0.3f, 0.8f), 1);
        float close = ramp(t, MOONS_CLOSE - 0.22f, 0.22f);
        int stars = s.length / 2;
        Vector3f middle = v(0, 1.2, 4);
        Vector3f[] walk = new Vector3f[stars * 6 - 5];
        for (int i = 0; i < walk.length; i++) {                                   // the staggering path, as spilt wine
            int from = Math.min(i / 6, stars - 2);
            float k = i / 6f - from;
            walk[i] = v(Mth.lerp(k, s[2 * from], s[2 * from + 2]) + 0.5 * Mth.sin(k * Mth.PI) * (from % 2 == 0 ? 1 : -1), 0.9 + 0.5 * Mth.sin(i * 0.9f), Mth.lerp(k, s[2 * from + 1], s[2 * from + 3]));
        }
        float walked = t / (step * (stars - 1));
        b.ribbon(Light.PILLAR, walk, k -> 0.55f, wine, k -> k < walked ? 0.9f * leave(t, MOONS_CLOSE, 0.2f) : 0, true, 2);
        for (int i = 0; i < stars; i++) {
            float u = t - i * step;
            if (u < 0) {
                break;
            }
            Vector3f at = v(s[2 * i], 1.2, s[2 * i + 1]).lerp(middle, close);
            float w = u * (i % 2 == 0 ? 9 : -9) + i;
            float tilt = 0.45f * Mth.sin(i * 2.3f);
            float r = 2.5f * burst(u, 0.2f) * (1 + 0.4f * close);
            float glow = leave(t, MOONS_CLOSE, 0.1f);
            for (int half = 0; half < 2; half++) {                                // two crescents running after each other
                float a = w + half * Mth.PI;
                b.sweep(at, v(Mth.cos(a), tilt, Mth.sin(a)), v(-Mth.sin(a), 0.3 * tilt, Mth.cos(a)), r * 0.55f, r, 0, i % 2 == 0 ? 2.4f : -2.4f, half == 0 ? moon : rgb, 0.95f * glow, i);
            }
            b.facing(Light.STAR, at, 1 + 2 * fade(u, 0, 0.25f), 0, wine, 0.9f * glow, i);
            dust(b, s[2 * i], s[2 * i + 1], 1.7f, 6, u, 0.6f, 0xA898D0, i * 11);
        }
        float u = t - MOONS_CLOSE;
        impact(b, v(0, 0.6, 4), 7.5f, u, moon, rgb, 0xA8A0D8, 51);
        for (int i = 0; i < 6 && u >= 0; i++) {
            float w = i * 1.05f;
            float turn = 2.8f * burst(u, 0.22f);
            b.sweep(v(0, 1.2, 4), v(Mth.cos(w), 0.35 * Mth.sin(i * 1.7f), Mth.sin(w)), v(-Mth.sin(w), 0.35 * Mth.cos(i * 1.7f), Mth.cos(w)), 2.5f, 4 + 0.35f * i, 0, turn, i % 2 == 0 ? moon : wine, leave(u, 0.05f, 0.45f), i + 9);
        }
    }

    /** Primordial: the head of the first dragon bites, then breathes all of its fire. */
    private void firstFire(LightBrush b, float t) {
        int gold = 0xFFC060;
        float bite = 8 * TICK;
        float born = ramp(t, -0.75f, 0.6f);
        float lunge = ramp(t, bite - 0.2f, 0.2f);
        float back = ramp(t, bite + 0.12f, 0.35f);
        float gone = leave(t, LAST_BREATH + 0.1f, 0.6f);
        // it comes out of the night on the left, and bites across the field
        Vector3f head = v(Mth.lerp(back, Mth.lerp(lunge, 13 - 2 * born, 3.4f), 8.5f), Mth.lerp(back, Mth.lerp(lunge, 6.5f, 2.8f), 5) + 0.12 * Mth.sin(t * 6), FIELD);
        float pitch = Mth.lerp(back, Mth.lerp(lunge, 0.15f, -0.25f), -0.42f) + 0.03f * Mth.sin(t * 40) * back;
        Vector3f way = v(-Mth.cos(pitch), Mth.sin(pitch), -0.18).normalize();
        Vector3f up = v(Mth.sin(pitch), Mth.cos(pitch), 0);
        up.fma(-up.dot(way), way).normalize();
        Vector3f side = new Vector3f(up).cross(way);
        float s = 7 * (0.6f + 0.4f * born);
        float shown = born * gone;
        Vector3f[] neck = new Vector3f[40];
        for (int i = 0; i < neck.length; i++) {
            float k = i / 39f;
            neck[i] = v(26, 15 + 2 * Mth.sin(t * 2), FIELD + 8).lerp(new Vector3f(head).fma(-3 * k * (1 - k), way), 1 - k).add(0, 2.4f * Mth.sin(k * Mth.TWO_PI - t * 1.5f) * k, 0);
        }
        dragon(b, neck, way, up, 0.22f * s, rgb, gold, shown, 5);
        Vector3f mouth = new Vector3f(head).fma(0.55f * s, way).fma(-0.08f * s, up);
        if (t < 0) {
            return;
        }
        float u = t - bite;
        for (int i = 0; i < 7 && u >= -0.04f; i++) {                              // the fangs shut
            float x = -3 + i;
            b.line(Light.SHARD, v(x, 6, FIELD), v(x * 0.8, 1.2, FIELD), 0.5f, gold, leave(u, 0.05f, 0.3f), i);
            b.line(Light.SHARD, v(x + 0.5, -0.3, FIELD), v(x * 0.8, 2.4, FIELD), 0.5f, gold, leave(u, 0.05f, 0.3f), i + 9);
        }
        b.facing(Light.STAR, v(0, 1.8, FIELD), 6, 0, gold, fade(u, 0, 0.35f), 3);
        b.ground(Light.SHOCK, 0, GROUND, FIELD, 8 * burst(u, 0.35f), gold, fade(u, 0, 0.45f), 4);
        sparks(b, v(0, 1.5, FIELD), 70, 16, u, 0.9f, gold, 6);
        float breath = ramp(t, bite + 0.35f, 0.25f) * leave(t, LAST_BREATH, 0.3f);
        if (breath > 0) {
            Vector3f end = v(-6, 0.3, FIELD - 0.5);
            for (int i = 0; i < 26; i++) {                                        // the breath, made of rolling flames
                float at = (t * 2.1f + i / 26f) % 1;
                Vector3f p = new Vector3f(mouth).lerp(end, at).add(0, alea(i + 5, -0.6f, 2.2f) * at, alea(i, -2.6f, 2.6f) * at);
                b.facing(Light.SMOKE, p, 0.6f + 2.6f * at, t * 2 + i, i % 3 == 0 ? gold : rgb, 0.9f * breath * (1 - 0.6f * at), i);
            }
            b.line(Light.PILLAR, mouth, end, 1.8f, rgb, breath, 7);
            b.line(Light.CUT, mouth, end, 1.1f, 0xFFE8B0, breath, 8);
            b.facing(Light.STAR, mouth, 2.6f, 0, gold, breath, 9);
            for (int i = 0; i < 12; i++) {                                        // what it touches burns
                float side2 = i % 2 == 0 ? 1 : -1;
                float h = alea(i, 1.4f, 2.6f) * breath;
                b.facing(Light.FLAME, v(4 - i, h, FIELD + side2 * alea(i + 3, 0.5f, 4)), h + 0.2f, 0, rgb, breath, i);
            }
        }
        b.ground(Light.GROUND, 0, GROUND, FIELD, 10, rgb, ramp(t, bite, 0.4f) * leave(t, LAST_BREATH + 0.6f, 0.7f), 12);
        float last = t - LAST_BREATH;
        impact(b, v(0, 0.8, FIELD), 12, last, gold, rgb, 0x9A5A48, 61);
        for (int i = 0; i < 10 && last >= 0; i++) {
            float w = i * 0.628f;
            float r = 7 * burst(last, 0.35f);
            float h = 3.4f * leave(last, 0.05f, 0.7f);
            b.facing(Light.FLAME, v(r * Mth.sin(w), h, FIELD + r * Mth.cos(w)), h + 0.1f, 0, rgb, leave(last, 0.1f, 0.7f), i);
        }
    }
}
