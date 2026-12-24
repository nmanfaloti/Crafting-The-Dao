package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The powers of the three highest spears. */
final class SpearArt extends LightArt {
    private static final float STAR_LANDS = 14 * TICK;
    private static final float WAVE_BREAKS = 16 * TICK;
    private static final float DRAGON_FALLS = 30 * TICK;

    /** Lean, right arm, left arm, legs, wrist. */
    private static final float[][][] STANCES = {
        // crouched, spear low; then thrown up, point to the ground
        {{26, -30, 30, 40, 0}, {-10, 150, 40, 20, 0}},
        // spear held across, as a dam; then a deep lunge
        {{4, 70, 70, 14, 60}, {26, 92, -50, 44, 0}},
        // spear drawn far back; then pushed to the sky
        {{14, -55, 80, 36, 0}, {-14, 165, -30, 20, 0}}};

    SpearArt(PowerPayload payload) {
        super(payload, STANCES, STAR_LANDS, WAVE_BREAKS, DRAGON_FALLS);
    }

    @Override
    Vector3f heart() {
        return rank == 4 ? v(0, 1.2, 1) : v(-0.4, 1.4, 0.4);
    }

    @Override
    void sing(int t) {
        if (rank == 3 && t == 7) {
            sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 3, 0.5f);
        }
        if (rank == 4 && t >= 0 && t < 16 && t % 4 == 0) {
            sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.5f, 0.6f + 0.03f * t);
        }
        if (rank == 5 && (t == 2 || t == 20)) {
            sound(SoundEvents.ENDER_DRAGON_GROWL, 2, t == 2 ? 1.2f : 0.7f);
        }
    }

    @Override
    void paint(LightBrush b, float t) {
        switch (rank) {
            case 3 -> fallingStar(b, t);
            case 4 -> tide(b, t);
            default -> dragonInTheSky(b, t);
        }
    }

    /** Divine: a star answers from the sky, and falls as a spear. */
    private void fallingStar(LightBrush b, float t) {
        Vector3f target = v(0, 0, 9);
        Vector3f high = v(13, 22, 20);
        float come = ramp(t, -0.7f, 0.9f);
        float drop = Mth.clamp((t - STAR_LANDS + 0.26f) / 0.26f, 0, 1);
        drop *= drop;
        float seen = t < STAR_LANDS ? Math.min(1, 5 * drop) : leave(t, STAR_LANDS + 0.6f, 0.6f);
        spirit(1 * 6 + 3, aimed(new Vector3f(high).lerp(v(0, -1.5, 9), drop), new Vector3f(target).sub(high), 1.44f, 5.5f), rgb, seen);
        if (t < STAR_LANDS) {
            Vector3f head = new Vector3f(high).lerp(target, drop);
            Vector3f way = new Vector3f(target).sub(high).normalize();
            b.facing(Light.STAR, head, 3 + 4 * come, 0.4f, 0xFFF0C8, come, 1);
            b.facing(Light.STAR, head, 7 * come, 0, rgb, 0.6f * come, 2);
            b.ground(Light.SHOCK, 0, GROUND, 9, 8 - 5 * come, rgb, 0.8f * come, 3);                 // where it will fall
            b.ground(Light.GROUND, 0, GROUND, 9, 7, rgb, 0.6f * come, 4);
            if (drop > 0) {
                b.line(Light.PILLAR, new Vector3f(head).fma(-26 * drop, way), new Vector3f(head).fma(2, way), 2.4f, rgb, 0.9f, 5);
                for (int i = 0; i < 16; i++) {
                    Vector3f off = v(alea(i, -2, 2), alea(i + 20, -1, 3), alea(i + 40, -2, 2));
                    b.line(Light.SPARK, new Vector3f(head).add(off).fma(-alea(i + 9, 6, 16), way), new Vector3f(head).add(off), 0.12f, i % 2 == 0 ? rgb : 0xFFF0C8, 0.9f, i);
                }
            }
        }
        if (t >= 0) {                                                             // the caster leaps
            b.ground(Light.SHOCK, 0, GROUND, 0, 5 * burst(t, 0.3f), rgb, fade(t, 0, 0.4f), 7);
            dust(b, 0, 0, 3, 10, t, 0.7f, 0xC9A06A, 8);
            b.line(Light.PILLAR, v(0, 0, 0), v(0, 7 * burst(t, 0.3f), 2), 0.9f, rgb, fade(t, 0, 0.5f), 9);
        }
        float u = t - STAR_LANDS;
        impact(b, target, 10, u, rgb, 0xFF8A2A, 0xC9A06A, 11);
        if (u >= 0) {
            b.line(Light.PILLAR, v(0, 0, 9), v(0, 40, 9), 3.5f * leave(u, 0, 0.5f) + 0.1f, 0xFFE2A0, fade(u, 0, 0.6f), 13);
            for (int i = 0; i < 5; i++) {                                         // its mark: a star of five points
                float w = i * Mth.TWO_PI * 2 / 5;
                float w2 = (i + 1) * Mth.TWO_PI * 2 / 5;
                float r = 8 * burst(u, 0.25f);
                b.line(Light.CUT, v(r * Mth.sin(w), GROUND + 0.1, 9 + r * Mth.cos(w)), v(r * Mth.sin(w2), GROUND + 0.1, 9 + r * Mth.cos(w2)), 0.45f, 0xFFE2A0, leave(u, 0.5f, 0.9f), i);
            }
        }
    }

    /** Immortal: a round wall of water takes the blows, then the whole sea is given back. */
    private void tide(LightBrush b, float t) {
        int deep = 0x5C86FF;
        int foam = 0xE4ECFF;
        float shield = ramp(t, -0.9f, 0.4f) * (1 - ramp(t, -0.05f, 0.1f));
        for (int i = 0; i < 5; i++) {
            float w = t * (i % 2 == 0 ? 2.6f : -2.1f) + i;
            float r = 2.3f + 0.12f * i;
            b.sweep(v(0, 1.2, 0), v(Mth.cos(w), 0.5 * Mth.sin(i * 1.3f), Mth.sin(w)), v(-Mth.sin(w), 0.5 * Mth.cos(i * 1.3f), Mth.cos(w)), r * 0.7f, r, 0, 4.4f, i % 2 == 0 ? deep : foam, 0.75f * shield, i);
        }
        b.facing(Light.MOON, v(5, 9 + 3 * ramp(t, -0.9f, 1.2f), 24), 6, 0.4f, foam, ramp(t, -0.9f, 0.7f) * leave(t, 1.3f, 0.7f), 0);
        if (t < 0) {
            return;
        }
        float front = 13 * ramp(t, -0.12f, WAVE_BREAKS + 0.12f);
        float height = 4.6f * ramp(t, 0, 0.3f) * leave(t, WAVE_BREAKS, 0.3f);
        for (int row = 0; row < 4; row++) {                                       // the wave, one crest behind the other
            float z = front - 1.5f * row;
            if (z < 0.5f) {
                continue;
            }
            float h = height * (1 - 0.16f * row);
            if (h < 0.05f) {
                break;
            }
            float glow = Math.min(1, height);
            int turn = row % 2 == 0 ? 1 : -1;
            // arches of water, leaning ahead
            for (int fold = 0; fold < 2; fold++) {
                float r = h * (1.45f - 0.35f * fold);
                b.sweep(v(0, -0.6, z - 0.5 * fold), v(1.35 * turn, 0, -0.3), v(0, 1, 0.3), 0.35f * r, r, 0.12f, Mth.PI - 0.12f, fold == 0 ? foam : deep, (0.95f - 0.18f * row) * glow, row + 5 * fold);
            }
            for (int i = 0; i < 7; i++) {                                         // spray under the crest
                float x = Mth.lerp(i / 6f, -1.1f, 1.1f) * h;
                b.facing(Light.SMOKE, v(x, 0.7, z - 0.4), 1.3f, i + t, i % 2 == 0 ? 0x9CB2F0 : deep, 0.5f * glow, i + row);
            }
        }
        for (int i = 0; i < 9; i++) {                                             // spear thrusts in the wave
            float u = t - 0.07f * i;
            float x = alea(i, -3, 3);
            float y = alea(i + 9, 0.7f, 2.6f);
            float z = 14 * burst(u, 0.2f);
            b.line(Light.CUT, v(x * 0.3, 1.3, 0.8), v(x, y, z), 0.45f, foam, fade(u, 0, 0.35f), i);
            b.facing(Light.STAR, v(x, y, z), 1.5f, 0, foam, fade(u, 0, 0.3f), i);
        }
        sparks(b, v(0, 1.4, Math.max(1, front)), 60, 9, t, 1, foam, 5);
        b.ground(Light.GROUND, 0, GROUND, 7, 9, deep, 0.7f * ramp(t, 0, 0.4f) * leave(t, 1.3f, 0.8f), 3);
        float u = t - WAVE_BREAKS;
        impact(b, v(0, 0.4, 11), 9, u, foam, deep, 0x9CB2F0, 21);
        for (int i = 0; i < 14 && u >= 0; i++) {                                  // it breaks into sprays
            float x = Mth.lerp(i / 13f, -6, 6);
            b.line(Light.PILLAR, v(x, 0, 11 + alea(i, -2, 2)), v(1.3 * x, 7 * alea(i + 4, 0.5f, 1) * burst(u, 0.35f), 12.5), 0.9f, i % 2 == 0 ? foam : deep, fade(u, 0, 0.8f), i);
        }
    }

    /** Primordial: the spear leaves the hand as a dragon, pierces the clouds, and comes back down. */
    private void dragonInTheSky(LightBrush b, float t) {
        int pale = 0xE0C8FF;
        float way = t < 0.95f ? 0.62f * ramp(t, -0.05f, 1.0f) : Mth.lerp((float) Math.pow(Mth.clamp((t - 0.95f) / (DRAGON_FALLS - 0.95f), 0, 1), 1.6), 0.62f, 1);
        float shown = ramp(t, -0.05f, 0.12f) * leave(t, DRAGON_FALLS, 0.12f);
        dragon(b, SpearArt::flight, way, 0.42f, 0.95f, rgb, pale, shown, 4);
        float hole = ramp(t, 0.55f, 0.3f) * leave(t, DRAGON_FALLS + 0.5f, 0.7f);
        for (int i = 0; i < 3; i++) {                                             // the clouds open where it went through
            b.quad(Light.SHOCK, v(0, 13 + i, 15.5), v((6 + 3 * i) * hole, 0, 0), v(0, 0, (6 + 3 * i) * hole), i == 1 ? pale : rgb, 0.8f * hole, i);
        }
        spirit(1 * 6 + 5, aimed(v(0, -1.5, 15.5), v(-0.45, -1, 0), 1.68f, 5.5f), pale, t < DRAGON_FALLS ? 0 : leave(t, DRAGON_FALLS + 0.6f, 0.6f));
        if (t < 0) {
            return;
        }
        b.line(Light.PILLAR, v(0, 0, 0.6), v(0, 16 * burst(t, 0.3f), 3), 1.6f, rgb, fade(t, 0, 0.7f), 1);
        b.ground(Light.SHOCK, 0, GROUND, 0.6f, 6 * burst(t, 0.3f), pale, fade(t, 0, 0.5f), 2);
        dust(b, 0, 0.6f, 4, 12, t, 0.8f, 0x7A60A8, 3);
        b.ground(Light.GROUND, 0, GROUND, 15.5f, 9, rgb, 0.8f * hole, 6);
        float u = t - DRAGON_FALLS;
        impact(b, v(0, 0.5, 15.5), 12, u, pale, rgb, 0x8A70B8, 31);
        if (u >= 0) {
            b.line(Light.PILLAR, v(0, 0, 15.5), v(0, 50, 15.5), 5 * leave(u, 0.1f, 0.6f) + 0.1f, rgb, leave(u, 0.15f, 0.6f), 8);
        }
    }

    /** Out of the hand, up in a spiral, then straight down. */
    private static Vector3f flight(float k) {
        if (k < 0.62f) {
            float up = k / 0.62f;
            float w = up * 7.5f;
            float r = 4.5f * Mth.sin(Mth.PI * Math.min(1, up * 1.05f));
            return v(r * Mth.sin(w), 1.4 + 8.6 * up * up, 0.8 + 14.7 * up + 0.6 * r * Mth.cos(w) - 0.6 * r);
        }
        float down = (k - 0.62f) / 0.38f;
        return v(1.6 * Mth.sin(down * Mth.PI * 2) * (1 - down), 10 + 2.4 * Mth.sin(Mth.PI * Math.min(1, down * 2)) - 9.6 * down * down, 15.5);
    }
}
