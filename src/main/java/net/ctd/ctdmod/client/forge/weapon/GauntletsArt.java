package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The powers of the three highest gauntlets. */
final class GauntletsArt extends LightArt {
    private static final float AIR_BREAKS = 8 * TICK;
    private static final float GREAT_PALM = 16 * TICK;
    private static final float GOD_PRESSES = 24 * TICK;

    /** Lean, right arm, left arm, legs, wrist. */
    private static final float[][][] STANCES = {
        // fist at the hip; then straight ahead
        {{12, -65, 80, 36, 0}, {24, 90, -60, 46, 0}},
        // hands joined; then both palms pushed
        {{-4, 60, 60, 16, 0}, {20, 92, 92, 40, 0}},
        // hand raised to call the sky; then pressed down
        {{-14, 175, 20, 10, 0}, {28, 60, -30, 34, 0}}};

    GauntletsArt(PowerPayload payload) {
        super(payload, STANCES, AIR_BREAKS, GREAT_PALM, GOD_PRESSES);
    }

    @Override
    float[] pose() {
        float[] pose = super.pose();
        if (rank == 5) {                                                          // the hand of the sky follows this one
            float t = seconds(0) - strikeSeconds();
            pose[1] = Mth.lerp(ramp(t, 0.1f, 0.3f), pose[1], 170);
            pose[1] = Mth.lerp(ramp(t, GOD_PRESSES - 0.14f, 0.12f), pose[1], 30);
        }
        return pose;
    }

    @Override
    Vector3f heart() {
        return rank == 3 ? v(-0.5, 1, -0.3) : rank == 4 ? v(0, 1.3, 0.7) : super.heart();
    }

    @Override
    void sing(int t) {
        if (rank == 3 && t == 8) {
            sound(SoundEvents.GLASS_BREAK, 3, 0.5f);
            sound(SoundEvents.GLASS_BREAK, 3, 0.8f);
        }
        if (rank == 4 && t >= 0 && t < 14 && t % 2 == 0) {
            sound(SoundEvents.PLAYER_ATTACK_STRONG, 1.5f, 0.8f + 0.03f * t);
        }
        if (rank == 5 && t == 2) {
            sound(SoundEvents.BELL_RESONATE, 3, 0.5f);
        }
    }

    @Override
    void paint(LightBrush b, float t) {
        switch (rank) {
            case 3 -> brokenAir(b, t);
            case 4 -> thousandPalms(b, t);
            default -> handOfTheGod(b, t);
        }
    }

    /** Divine: a fist of light hits the air itself, and the air breaks as a mirror. */
    private void brokenAir(LightBrush b, float t) {
        int pale = 0xFFF0C8;
        float born = ramp(t, -0.5f, 0.45f);
        float go = Mth.clamp(t / AIR_BREAKS, 0, 1);
        float u = t - AIR_BREAKS;
        // it comes from the right, so that its knuckles are seen
        Vector3f from = v(-7.5, 5.6, 4.5);
        Vector3f at = new Vector3f(from).lerp(v(-1.2, 2.8, 6), go * go);
        Vector3f way = v(0.86, -0.30, 0.42).normalize();
        at.fma(t < 0 ? -1.2f * born : u < 0 ? 0 : 3.5f * burst(u, 0.5f), way);
        float shown = born * leave(u, 0.2f, 0.35f);
        spirit(WeaponMeshes.SPIRITS + Esprit.POING, new Matrix4f().translate(at).rotateTowards(way, v(0, 1, 0)).scale(5), rgb, shown);
        for (int i = 0; i < 12; i++) {                                            // the air it drags along
            float w = i * 0.524f;
            Vector3f p = new Vector3f(at).add(0, 1.7f * Mth.cos(w), 1.7f * Mth.sin(w)).fma(-0.6f, way);
            b.line(Light.SPARK, new Vector3f(p).fma(-1.5f - 7 * go, way), p, 0.18f, i % 2 == 0 ? rgb : pale, shown, i);
        }
        b.line(Light.PILLAR, new Vector3f(at).fma(-12, way), new Vector3f(at).fma(-2, way), 1.8f, rgb, 0.7f * shown * (0.3f + 0.7f * go), 3);
        if (t < 0) {
            return;
        }
        b.ground(Light.SHOCK, 0, GROUND, 0, 5 * burst(t, 0.25f), rgb, fade(t, 0, 0.4f), 1);
        dust(b, 0, 0, 3, 10, t, 0.6f, 0xC9A06A, 2);
        if (u < 0) {
            return;
        }
        Vector3f hit = v(0, 2.4, 6.4);
        float cracked = burst(u, 0.12f);
        float glass = leave(u, 0.35f, 0.25f);
        int rays = 13;
        for (int i = 0; i < rays; i++) {                                          // the web of cracks
            float w = i * Mth.TWO_PI / rays + alea(i, -0.15f, 0.15f);
            float next = (i + 1) * Mth.TWO_PI / rays + alea((i + 1) % rays, -0.15f, 0.15f);
            float l = alea(i + 5, 5, 8.5f) * cracked;
            b.line(Light.CUT, hit, new Vector3f(hit).add(l * Mth.cos(w), 0.8f * l * Mth.sin(w), 0), 0.38f, pale, glass, i);
            for (int ring = 1; ring < 4; ring++) {
                float r = 1.7f * ring * cracked;
                b.line(Light.CUT, new Vector3f(hit).add(r * Mth.cos(w), 0.8f * r * Mth.sin(w), 0), new Vector3f(hit).add(r * Mth.cos(next), 0.8f * r * Mth.sin(next), 0), 0.22f, rgb, 0.9f * glass, i);
            }
        }
        float open = burst(u, 0.15f) * leave(u, 0.7f, 0.25f);
        b.facingUp(Light.RIFT, v(0, 2.8, 6.8), 2.2f * open, 3.2f * open + 0.1f, rgb, Math.min(1, open * 2));
        for (int i = 0; i < 60; i++) {                                            // splinters of the world fly on
            float w = i * 2.399f;
            float far = alea(i, 5, 15) * burst(Math.max(0, u - 0.04f), 1.1f);
            float wide = alea(i + 9, 0.15f, 0.62f) * far + alea(i + 30, 0.5f, 3);
            Vector3f p = v(wide * Mth.cos(w), 2.4 + 0.55 * wide * Mth.sin(w) - 2.2 * u * u, 6.4 + far * 0.8);
            if (p.y < 0.1f) {
                continue;
            }
            float turn = i + u * alea(i + 3, 4, 11);
            float size = alea(i + 17, 0.35f, 0.95f);
            Vector3f half = v(Mth.cos(turn), Mth.sin(turn), Mth.cos(turn * 0.7f)).mul(size);
            b.line(Light.SHARD, new Vector3f(p).sub(half), new Vector3f(p).add(half), 0.5f * size, i % 3 == 0 ? pale : rgb, leave(u, 0.45f, 0.7f), i);
        }
        for (int i = 0; i < 4; i++) {
            float late = u - 0.07f * i;
            float r = 2 + 6 * burst(late, 0.4f);
            b.quad(Light.SHOCK, v(0, 2.4, 6.6 + 3 * i), v(r, 0, 0), v(0, r, 0), i % 2 == 0 ? pale : rgb, fade(late, 0, 0.5f), i);
        }
        b.ground(Light.GROUND, 0, GROUND, 10, 8, 0xFF7A1E, 0.8f * leave(u, 0.6f, 0.9f), 3);
        b.facing(Light.STAR, hit, 9, 0, pale, fade(u, 0, 0.4f), 4);
        sparks(b, hit, 120, 22, u, 1.1f, rgb, 5);
        dust(b, 0, 9, 8, 20, u, 1.1f, 0xC9A06A, 6);
    }

    /** Immortal: palms bloom around the caster as a lotus; the last one takes the whole width. */
    private void thousandPalms(LightBrush b, float t) {
        int rose = rgb;
        int pale = 0xFFF0FA;
        float open = ramp(t, -0.95f, 0.85f);
        float out = leave(t, GREAT_PALM + 0.4f, 0.8f);
        lotus(b, v(0, 0.12, 0), 2.7f * open, open, rose, pale, 0.9f * open * out);
        int palm = WeaponMeshes.SPIRITS + Esprit.MAIN;
        // palm ahead, fingers up
        for (int i = 0; i < 12; i++) {
            float u = t - 0.045f * i;
            float w = i * 2.399f;
            float ready = ramp(t, -0.7f + 0.045f * i, 0.25f);
            float x = 2.3f * Mth.cos(w);
            float y = 2.1f + 1.2f * Mth.sin(w);
            float go = burst(u, 0.45f);
            spirit(palm, new Matrix4f().translate(x * (1 + 0.5f * go), y, -0.7f + 14 * go).rotateY(Mth.PI).rotateZ(0.5f * Mth.cos(w)).scale(1 + 0.5f * go), i % 3 == 0 ? pale : rose, 0.8f * ready * leave(u, 0.15f, 0.25f));
            if (u > 0) {
                b.line(Light.PILLAR, v(x, y, 0), v(x * 1.5, y, 14 * go), 0.7f, rose, fade(u, 0, 0.4f), i);
                b.quad(Light.SHOCK, v(x * 1.5, y, 14 * go), v(1.5 * go, 0, 0), v(0, 1.5 * go, 0), pale, fade(u, 0.1f, 0.35f), i);
            }
        }
        float come = ramp(t, GREAT_PALM - 0.4f, 0.25f);
        float u = t - GREAT_PALM;
        float z = u < 0 ? 2.5f + 1.5f * come : 4 + 11 * burst(u, 0.45f);
        spirit(palm, new Matrix4f().translate(0, 3.6f, z).rotateY(Mth.PI).scale(6.4f), rose, come * leave(u, 0.35f, 0.4f));
        if (come > 0) {
            b.facing(Light.TAIJI, v(0, 3.4, z + 0.8), 1.6f * come, 3 * t, pale, 0.8f * come * leave(u, 0.2f, 0.3f), 2);
        }
        if (u >= 0) {
            for (int i = 0; i < 5; i++) {
                float late = u - 0.06f * i;
                float r = 3 + 5 * burst(late, 0.4f);
                b.quad(Light.SHOCK, v(0, 3, 5 + 2.6 * i), v(r, 0, 0), v(0, r, 0), i % 2 == 0 ? pale : rose, fade(late, 0, 0.5f), i);
            }
            b.quadOnGround(Light.CUT, -4, GROUND + 0.03f, 1, 1 + 16 * burst(u, 0.3f), 0.8f, rose, fade(u, 0, 1));
            b.quadOnGround(Light.CUT, 4, GROUND + 0.03f, 1, 1 + 16 * burst(u, 0.3f), 0.8f, rose, fade(u, 0, 1));
            b.facing(Light.STAR, v(0, 3, 5), 8, 0, pale, fade(u, 0, 0.35f), 6);
            sparks(b, v(0, 2, 8), 110, 20, u, 1.1f, pale, 7);
            for (int i = 0; i < 7; i++) {
                dust(b, 0, 3 + 2 * i, 5, 6, u - 0.05f * i, 0.9f, 0xE0B0D0, i * 9);
            }
            lotus(b, v(0, 0.15, 12), 6 * burst(u, 0.4f), 1, rose, pale, leave(u, 0.5f, 0.7f));
        }
        whirl(b, Light.PETAL, 0, 7, 8, 5, 40, t + 3, 0.5f, rose, pale, ramp(t, 0, 0.4f) * out);
    }

    /** Primordial: the clouds open, and the hand of the first god presses the ground. */
    private void handOfTheGod(LightBrush b, float t) {
        int gold = 0xFFC070;
        float z = 9;
        float born = ramp(t, -0.4f, 0.9f);
        float drop = Mth.clamp((t - GOD_PRESSES + 0.24f) / 0.24f, 0, 1);
        drop *= drop;
        float u = t - GOD_PRESSES;
        float shown = born * leave(u, 0.5f, 0.6f);
        float y = Mth.lerp(drop, 14.5f - 5 * born, 1.2f) + (u > 0.5f ? 5 * ramp(u, 0.5f, 0.6f) : 0);
        for (int i = 0; i < 4; i++) {                                             // the sky turns around it
            float r = (6 + 3.4f * i) * born;
            b.quad(Light.SHOCK, v(0, 13 + 0.5 * i, z + 3), v(r, 0, 0), v(0, 0, r), i % 2 == 0 ? gold : rgb, 0.8f * shown, i);
        }
        for (int i = 0; i < 26; i++) {
            float w = i * 0.483f * 2 + t * (i % 2 == 0 ? 0.8f : 0.5f);
            float r = alea(i, 5, 14);
            b.facing(Light.SMOKE, v(r * Mth.cos(w), 13 + alea(i + 5), z + 3 + r * Mth.sin(w)), 3, i, i % 3 == 0 ? 0xA04838 : 0x502828, 0.6f * shown, i);
        }
        // it hangs with its palm shown to the caster, and falls flat, fingers ahead
        spirit(WeaponMeshes.SPIRITS + Esprit.MAIN, new Matrix4f().translate(0, y, z - 0.6f).rotateX(Mth.HALF_PI + 0.75f * (1 - drop)).rotateY(Mth.PI).scale(7.6f), rgb, shown);
        b.line(Light.PILLAR, v(0, y + 1, z), v(0, 34, z), 5, rgb, 0.6f * shown, 5);
        b.ground(Light.SHOCK, 0, GROUND, z, 8.5f - 2.5f * born, gold, 0.8f * born * leave(u, 0, 0.1f), 6);
        b.ground(Light.GROUND, 0, GROUND, z, 8, rgb, 0.8f * born * leave(u, 0.8f, 0.8f), 7);
        if (t >= 0 && u < 0) {                                                    // its shadow already crushes
            for (int i = 0; i < 40; i++) {
                float w = i * 2.399f;
                float r = alea(i, 0.5f, 6);
                float at = (t * 2.2f + alea(i + 9)) % 1;
                float top = Mth.lerp(at, y, 0);
                b.line(Light.SPARK, v(r * Mth.cos(w), top + 2.4, z + r * Mth.sin(w)), v(r * Mth.cos(w), top, z + r * Mth.sin(w)), 0.1f, i % 2 == 0 ? gold : rgb, Mth.sin(at * Mth.PI), i);
            }
        }
        impact(b, v(0, 0.4, z), 13, u, gold, rgb, 0x9A5A48, 131);
        for (int i = 0; i < 16 && u >= 0; i++) {                                  // the ground stands up around the hand
            float w = i * 0.393f;
            float r = 7 + alea(i);
            b.line(Light.SHARD, v(r * Mth.cos(w), -0.8, z + r * Mth.sin(w)), v(1.35 * r * Mth.cos(w), 4.2 * alea(i + 3, 0.6f, 1.1f) * burst(u, 0.18f), z + 1.35 * r * Mth.sin(w)), 0.9f, i % 2 == 0 ? rgb : gold, leave(u, 0.5f, 0.6f), i);
        }
    }
}
