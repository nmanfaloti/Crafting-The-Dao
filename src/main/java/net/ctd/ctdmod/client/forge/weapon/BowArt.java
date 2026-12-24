package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The powers of the three highest bows. */
final class BowArt extends LightArt {
    private static final float PHOENIX_BURSTS = 16 * TICK;
    private static final float NINTH_MOON = 28 * TICK;
    private static final float ALL_ARRIVED = 32 * TICK;

    /** Lean, right arm, left arm, legs, wrist. */
    private static final float[][][] STANCES = {
        {{-6, 92, 90, 24, 0}, {4, 92, -20, 28, 0}},
        {{-14, 135, 130, 20, 0}, {-8, 138, -10, 22, 0}},
        {{0, 92, 90, 30, 0}, {6, 92, -40, 30, 0}}};

    BowArt(PowerPayload payload) {
        super(payload, STANCES, PHOENIX_BURSTS, NINTH_MOON, ALL_ARRIVED);
    }

    @Override
    Vector3f heart() {
        return rank == 4 ? v(-0.2, 2.2, 0.9) : v(-0.2, 1.5, 1);
    }

    @Override
    float pillar() {
        return 0;
    }

    @Override
    void sing(int t) {
        if (t == 0) {
            sound(SoundEvents.ARROW_SHOOT, 3, 0.5f);
            sound(SoundEvents.CROSSBOW_SHOOT, 3, 0.6f);
        }
        if (rank == 3 && t == 1) {
            sound(SoundEvents.PHANTOM_SWOOP, 3, 0.6f);
            sound(SoundEvents.FIRECHARGE_USE, 2, 0.6f);
        }
        if (rank == 4 && t >= 4 && t <= 28 && (t - 4) % 3 == 0) {
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 3, 0.6f + 0.03f * t);
            sound(SoundEvents.TRIDENT_HIT_GROUND, 1.5f, 1.4f);
        }
        if (rank == 5 && (t == 2 || t == 17)) {
            sound(SoundEvents.PORTAL_TRIGGER, 0.8f, t == 2 ? 1.8f : 1.2f);
        }
        if (rank == 5 && t >= 20 && t < 32 && t % 2 == 0) {
            sound(SoundEvents.TRIDENT_HIT, 2, 0.8f + 0.4f * alea(t));
        }
    }

    @Override
    void paint(LightBrush b, float t) {
        switch (rank) {
            case 3 -> phoenix(b, t);
            case 4 -> nineMoons(b, t);
            default -> alreadyThere(b, t);
        }
    }

    /** Divine: the arrow is a phoenix; where it goes out, the space stays torn. */
    private void phoenix(LightBrush b, float t) {
        int red = 0xFF5A1E;
        int pale = 0xFFF0C8;
        float born = ramp(t, -0.6f, 0.55f);
        float fly = t < 0 ? 0 : t / PHOENIX_BURSTS;
        float z = 1.4f + 28.6f * Math.min(1, fly);
        float y = 2.2f + 4.6f * Mth.sin(Mth.PI * Math.min(1, fly) * 0.72f);
        float size = t < 0 ? 0.35f + 0.55f * born : 1 + 2.4f * Math.min(1, fly);
        float shown = born * leave(t, PHOENIX_BURSTS, 0.1f);
        if (shown > 0) {
            float beat = t < 0 ? 0.9f : 0.35f + 0.55f * Mth.sin(t * 13);
            Vector3f body = v(0, y, z);
            b.line(Light.SHARD, v(0, y, z - 1.6 * size), v(0, y, z + 2.2 * size), 0.55f * size, pale, shown, 1);
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 11; i++) {                                    // the feathers of a wing
                    float k = i / 10f;
                    float lift = beat * (0.3f + 0.7f * k);
                    Vector3f root = v(side * 1.9f * k * size, y + 1.1f * lift * k * size, z + (0.5f - 0.5f * k) * size);
                    float l = (2.0f + 1.8f * k) * size;
                    Vector3f tip = new Vector3f(root).add(side * l * (0.35f + 0.6f * k), l * lift * 0.65f, -l * (0.95f - 0.5f * k));
                    b.line(Light.PETAL, root, tip, 0.52f * size, i % 3 == 0 ? pale : i % 2 == 0 ? rgb : red, shown, i);
                }
            }
            for (int i = -1; i <= 1; i++) {                                       // three long tail feathers
                Vector3f[] tail = new Vector3f[14];
                for (int j = 0; j < tail.length; j++) {
                    float k = j / 13f;
                    tail[j] = v(i * (0.2 + 1.3 * k) * size + 0.3 * Mth.sin(k * 7 - t * 14) * k, y + 0.35 * Mth.sin(k * 6 - t * 12 + i) * k * size, z - (1.4 + 6 * k) * size);
                }
                b.ribbon(Light.PILLAR, tail, k -> 0.75f * size * (1 - 0.6f * k), i == 0 ? pale : rgb, k -> shown * (1 - k), true, i + 3);
            }
            b.facing(Light.STAR, body, 2.6f * size, 0, rgb, shown, 5);
        }
        if (t < 0) {
            return;
        }
        float gone = 30 * Math.min(1, fly);
        float out = leave(t, 0.8f, 1.1f);
        b.quadOnGround(Light.CUT, 0, GROUND + 0.03f, 1, 1 + gone, 1.1f, rgb, out);
        for (int i = 0; i < 26; i++) {                                            // two hedges of fire along its way
            float at = 2.5f + 1.1f * i;
            float u = t - at / 30 * PHOENIX_BURSTS;
            float side = i % 2 == 0 ? 1 : -1;
            float h = alea(i, 1.1f, 2.2f) * burst(u, 0.18f) * leave(u, 0.5f, 1);
            b.facing(Light.FLAME, v(side * (1.2 + 0.5 * alea(i + 4)), h, at), h + 0.1f, 0, i % 3 == 0 ? rgb : red, u < 0 ? 0 : leave(u, 0.6f, 0.9f), i);
            float drift = Math.max(0, u);
            b.line(Light.PETAL, v(alea(i + 8, -3, 3), 3 - 1.4 * drift + 0.4 * Mth.sin(t * 4 + i), at), v(alea(i + 8, -3, 3) + 0.6 * Mth.cos(t * 3 + i), 3.3 - 1.4 * drift, at + 0.5), 0.25f, pale, u < 0 ? 0 : leave(u, 0.7f, 0.8f), i);
        }
        for (int i = 1; i < 4; i++) {                                             // rings where it broke the air
            float u = t - i * 0.25f * PHOENIX_BURSTS;
            float r = 1 + 4 * burst(u, 0.4f);
            b.quad(Light.SHOCK, v(0, 2, 7.5 * i), v(r, 0, 0), v(0, r, 0), i % 2 == 0 ? pale : rgb, fade(u, 0, 0.5f), i);
        }
        float u = t - PHOENIX_BURSTS;
        if (u >= 0) {
            float open = burst(u, 0.2f) * leave(u, 0.9f, 0.25f);
            b.facingUp(Light.RIFT, v(0, 4, 28), 3 * open, 5.5f * open + 0.1f, rgb, Math.min(1, open * 2));
            for (int side = -1; side <= 1; side += 2) {                           // it opens its wings one last time
                for (int i = 0; i < 9; i++) {
                    float w = 0.15f + i * 0.17f;
                    float l = alea(i, 9, 12) * burst(u, 0.3f);
                    b.line(Light.PETAL, v(side * 0.6, 3.5, 27.5), v(side * l * Mth.cos(w), 3.5 + l * Mth.sin(w), 27.5), 1.3f, i % 2 == 0 ? rgb : red, leave(u, 0.25f, 0.6f), i);
                }
            }
        }
        impact(b, v(0, 1, 27), 11, u, pale, red, 0x9A6038, 101);
    }

    /** Immortal: nine moons rise, and each of them shoots. */
    private void nineMoons(LightBrush b, float t) {
        int moon = 0xE4E8FF;
        int blue = 0x7C92FF;
        float z = 11.8f;
        b.line(Light.CUT, v(0, 2, 1), v(0, 2 + 26 * burst(t, 0.14f), 1 + 12 * burst(t, 0.14f)), 0.6f, moon, fade(t, 0, 0.35f), 0);
        b.ground(Light.GROUND, 0, GROUND, z, 8, blue, 0.8f * ramp(t, 0, 0.5f) * leave(t, NINTH_MOON + 0.4f, 0.8f), 1);
        for (int i = 0; i < 9; i++) {
            boolean last = i == 8;
            float w = Mth.lerp(i / 7f, -1.25f, 1.25f);
            Vector3f at = last ? v(0, 16, z + 9) : v(12.5 * Mth.sin(w), 5 + 8.5 * Mth.cos(w), z + 8);
            float rise = ramp(t, -1 + 0.09f * i, 0.4f);
            float u = t - (4 + 3 * i) * TICK;
            float size = last ? 5.5f : 2.3f;
            float out = last ? leave(u, 0.4f, 0.7f) : leave(u, 0.25f, 0.6f);
            b.facing(Light.MOON, at, size * (0.5f + 0.5f * rise), 0.3f * i, moon, rise * out, i);
            b.facing(Light.STAR, at, size * (1 + fade(u + 0.1f, 0, 0.3f)), 0, blue, 0.7f * rise * out, i);
            if (u < -0.08f) {
                continue;
            }
            Vector3f to = last ? v(0, 0.3, z) : v(alea(i, -4.5f, 4.5f), 0.3, z + alea(i + 9, -4.5f, 4.5f));
            Vector3f head = new Vector3f(at).lerp(to, Mth.clamp((u + 0.08f) / 0.08f, 0, 1));
            b.line(Light.PILLAR, at, head, last ? 4 : 1.1f, blue, leave(u, 0.05f, 0.45f), i);
            b.line(Light.CUT, at, head, last ? 1.6f : 0.5f, moon, leave(u, 0.05f, 0.35f), i);
            if (!last && u >= 0) {
                b.facing(Light.STAR, to, 3.2f, i, moon, fade(u, 0, 0.3f), i);
                b.ground(Light.SHOCK, to.x, GROUND + 0.01f * i, to.z, 4 * burst(u, 0.35f), moon, fade(u, 0, 0.45f), i);
                sparks(b, to, 22, 10, u, 0.7f, moon, i * 13);
                dust(b, to.x, to.z, 2.4f, 6, u, 0.8f, 0x98A4DC, i * 5);
            }
        }
        impact(b, v(0, 0.5, z), 10, t - NINTH_MOON, moon, blue, 0x98A4DC, 111);
    }

    /** Primordial: the arrow goes into a hole in the air. Everywhere around the enemy, it has already arrived. */
    private void alreadyThere(LightBrush b, float t) {
        int pale = 0xE8D4FF;
        float z = 11;
        float gate = ramp(t, -0.6f, 0.5f) * leave(t, 0.45f, 0.25f);
        b.facingUp(Light.RIFT, v(0, 1.8, 3.6), 1.5f * gate, 2.4f * gate, rgb, Math.min(1, gate * 2));
        if (t < 0) {
            return;
        }
        b.line(Light.CUT, v(0, 1.5, 0.8), v(0, 1.8, 3.6), 0.7f, pale, fade(t, 0, 0.3f), 1);
        b.facing(Light.STAR, v(0, 1.8, 3.6), 3.4f, 0, pale, fade(t, 0.02f, 0.35f), 2);
        float out = leave(t, ALL_ARRIVED + 0.2f, 0.5f);
        b.ground(Light.GROUND, 0, GROUND, z, 7, rgb, ramp(t, 0.4f, 0.5f) * out, 3);
        int count = 22;
        for (int i = 0; i < count; i++) {                                         // a dome of holes
            float w = i * 2.399f;
            float up = 0.12f + 0.83f * ((i * 7) % count) / count;
            float flat = Mth.sqrt(1 - up * up);
            Vector3f dir = v(flat * Mth.cos(w), up, flat * Mth.sin(w));
            Vector3f at = v(0, 1, z).fma(9, dir);
            float open = ramp(t, 0.45f + 0.018f * i, 0.18f) * leave(t, ALL_ARRIVED + 0.1f, 0.25f);
            b.facing(Light.RIFT, at, 1.35f * open, 0.4f * Mth.sin(i * 3f), rgb, Math.min(1, open * 2), i);
            for (int shot = 0; shot < 3; shot++) {
                float u = t - (20 + 6 * shot) * TICK - (shot == 2 ? 0 : 0.012f * i);
                if (u < -0.12f) {
                    continue;
                }
                float way = Mth.clamp((u + 0.12f) / 0.12f, 0, 1);
                Vector3f goal = v(alea(i + shot * 30, -2, 2), 0.3, z + alea(i + shot * 30 + 9, -2, 2)).fma(-3.5f, dir);
                goal.y = Math.max(0.1f, goal.y);
                Vector3f head = new Vector3f(at).lerp(goal, way);
                b.line(Light.CUT, at, head, 0.42f, shot == 2 ? pale : rgb, leave(u, 0.02f, 0.3f), i);
                b.line(Light.SHARD, new Vector3f(head).fma(1.5f, dir), head, 0.32f, pale, leave(u, 0.15f, 0.35f), i);
                b.facing(Light.STAR, head, 1.3f, 0, pale, fade(u, 0, 0.2f), i);
            }
        }
        for (int shot = 0; shot < 2; shot++) {
            float u = t - (20 + 6 * shot) * TICK;
            b.ground(Light.SHOCK, 0, GROUND, z, 7 * burst(u, 0.3f), pale, fade(u, 0, 0.4f), shot);
            sparks(b, v(0, 1, z), 50, 13, u, 0.7f, pale, shot * 40);
        }
        float u = t - ALL_ARRIVED;
        if (u >= 0) {
            float open = burst(u, 0.12f) * leave(u, 0.4f, 0.3f);
            b.facingUp(Light.RIFT, v(0, 4, z), 2.6f * open, 5 * open + 0.1f, rgb, Math.min(1, open * 2));
        }
        impact(b, v(0, 0.8, z), 10, u, pale, rgb, 0x8A70B8, 121);
    }
}
