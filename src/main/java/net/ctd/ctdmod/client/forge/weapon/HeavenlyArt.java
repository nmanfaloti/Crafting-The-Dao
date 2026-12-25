package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The powers of the heavenly bow and of the heavenly scythe. */
final class HeavenlyArt extends LightArt {
    static final int METEORS = 4 * 6 + 2;
    static final int SOULS = 8 * 6 + 2;
    /** Both strike six times. */
    private static final int HITS = 6;
    private static final int EVERY = 6;
    private static final float LAST_HIT = 36 * TICK;
    /** Where the meteors fall: ahead of the caster, and how far around. */
    private static final float FIELD = 13.5f;
    private static final float FIELD_REACH = 6;
    /** How long a meteor falls, and from where, seen from where it lands. */
    private static final float FALL = 0.62f;
    private static final Vector3f SKY = v(-13, 30, 9);

    private static final int FIRE = 0xFF7A24;
    private static final int GOLD = 0xFFD890;

    HeavenlyArt(PowerPayload payload) {
        super(payload, payload.code() == METEORS
                // bow drawn at the sky, then the arm falls back
                ? new float[][][] {{{-20, 150, 130, 14, 0}, {-8, 165, 40, 20, 0}}}
                // scythe planted ahead, free hand raised; then opened wide
                : new float[][][] {{{4, 70, 150, 10, 0}, {-12, 120, 110, 24, 0}}}, LAST_HIT);
    }

    @Override
    void sing(int t) {
        if (code == METEORS) {
            if (t == 0) {
                sound(SoundEvents.ARROW_SHOOT, 2, 0.6f);
            }
            if (t >= 0 && t < LAST_HIT * 20 && t % EVERY == 0) {
                sound(SoundEvents.FIRECHARGE_USE, 2, 0.5f);
                if (t > 0) {
                    sound(SoundEvents.GENERIC_EXPLODE.value(), 2, 0.7f + 0.1f * alea(t));
                }
            }
        } else {
            if (t == -10 || t == 0) {
                sound(SoundEvents.SOUL_ESCAPE.value(), 3, 0.6f);
            }
            if (t > 0 && t <= LAST_HIT * 20 && t % EVERY == 0) {
                sound(SoundEvents.VEX_CHARGE, 1.5f, 0.5f + 0.1f * alea(t));
                sound(SoundEvents.WITHER_SKELETON_AMBIENT, 1, 0.6f);
            }
        }
    }

    @Override
    void paint(LightBrush b, float t) {
        if (code == METEORS) {
            meteors(b, t);
        } else {
            souls(b, t);
        }
    }

    private static Vector3f landing(int i) {
        if (i == HITS - 1) {                                                      // the last one, and the biggest, in the middle
            return v(0, 0, FIELD);
        }
        float w = i * 2.4f + 0.6f;
        return v(FIELD_REACH * 0.75f * Mth.cos(w), 0, FIELD + FIELD_REACH * 0.75f * Mth.sin(w));
    }

    /** One arrow tears the sky; six meteors come through, among a rain of small ones. */
    private void meteors(LightBrush b, float t) {
        for (Sculpture model : new Sculpture[] {Sculpture.METEOR, Sculpture.METEOR_SMALL}) {
            sculpture(model, new Matrix4f(), rgb, GOLD, 0, 1);
        }
        float out = leave(t, LAST_HIT + 0.5f, 0.7f);
        b.ground(Light.SHOCK, 0, GROUND, FIELD, 7.5f, rgb, 0.45f * ramp(t, -0.5f, 0.4f) * out, 1);
        if (t < 0) {
            return;
        }
        b.line(Light.CUT, v(-0.35, 2.4, 0.4), new Vector3f(SKY).mul(burst(t, 0.2f)).add(0, 2.4f, FIELD * burst(t, 0.2f)), 0.7f, rgb, fade(t, 0, 0.45f), 0);
        Vector3f gate = v(SKY.x, SKY.y, FIELD + SKY.z);
        float open = ramp(t, 0.02f, 0.3f) * out;
        for (int i = 0; i < 3; i++) {                                             // the hole in the sky
            float r = (7 + 4 * i) * open;
            b.quad(Light.SHOCK, new Vector3f(gate).add(0, i, 0), v(r, 0, 0), v(0, 0.35 * r, 0.9 * r), i == 1 ? FIRE : rgb, 0.8f * open, i);
        }
        b.facing(Light.STAR, gate, 16 * open, 0, GOLD, 0.8f * open, 4);
        for (int i = 0; i < 22; i++) {
            float w = i * 2.399f;
            float r = FIELD_REACH * Mth.sqrt(alea(i + 3));
            meteor(b, v(r * Mth.cos(w), 0, FIELD + r * Mth.sin(w)), alea(i + 7, 0.14f, 0.34f), t - 0.35f - 0.068f * i, i + 20);
        }
        for (int i = 0; i < HITS; i++) {
            meteor(b, landing(i), i == HITS - 1 ? 3.4f : 1.5f + 0.45f * alea(i), t - (i + 1) * EVERY * TICK, i);
        }
        impact(b, v(0, 0.6, FIELD), 11, t - LAST_HIT, GOLD, FIRE, 0x8A6A58, 71);
    }

    /** @param u seconds since it landed, negative while it falls */
    private void meteor(LightBrush b, Vector3f to, float size, float u, int seed) {
        if (u < -FALL || u > 2) {
            return;
        }
        boolean big = size > 0.5f;
        float k = Math.min(1, 1 + u / FALL);
        Vector3f way = new Vector3f(SKY).negate().normalize();
        // it stays stuck in the ground, and goes cold
        Vector3f at = new Vector3f(to).fma((1 - k * k) * SKY.length(), new Vector3f(SKY).normalize()).add(0, 0.25f * size * k, 0);
        float heat = u < 0 ? 1 : leave(u, 0.2f, 1.6f);
        float shown = u < 0 ? 1 : leave(u, 0.7f, 0.8f);
        Matrix4f pose = new Matrix4f().translate(at).rotate(seed * 1.7f + 7 * Math.min(0, u), v(alea(seed, -1, 1), 1, alea(seed + 5, -1, 1)).normalize()).scale(size);
        sculpture(size > 2 ? Sculpture.METEOR : Sculpture.METEOR_SMALL, pose, rgb, GOLD, shown, Math.max(0.01f, heat));
        if (u < 0) {
            Vector3f front = new Vector3f(at).fma(0.9f * size, way);
            Vector3f[] tail = new Vector3f[10];
            for (int i = 0; i < tail.length; i++) {
                tail[i] = new Vector3f(at).fma(-size * (0.2f + 1.1f * i), way);
            }
            b.ribbon(Light.PILLAR, tail, p -> size * (2.1f - 1.2f * p), rgb, p -> 0.55f * (1 - p), true, seed);
            b.ribbon(Light.PILLAR, tail, p -> size * (1.5f - 1.1f * p), FIRE, p -> 1 - p, true, seed + 1);
            b.ribbon(Light.PILLAR, tail, p -> size * (0.8f - 0.7f * p), GOLD, p -> 1 - p, true, seed + 2);
            for (int i = 0; big && i < 9; i++) {                                  // tongues of fire torn from its sides
                float w = i * 0.7f;
                Vector3f side = v(Mth.cos(w), 0.35 * Mth.sin(w), Mth.sin(w)).mul(size);
                Vector3f root = new Vector3f(front).fma(0.75f, side).fma(-0.7f * size, way);
                b.line(Light.SPARK, new Vector3f(root).fma(-size * alea(i + seed, 2.4f, 5), way).fma(0.5f, side), root, 0.42f * size, i % 2 == 0 ? FIRE : GOLD, 0.9f, i);
            }
            for (int i = 0; big && i < 7; i++) {                                  // the smoke it leaves
                float back = 5 + 2.4f * i;
                b.facing(Light.SMOKE, new Vector3f(at).fma(-back * size, way).add(alea(i + seed, -0.6f, 0.6f), 0, alea(i + seed + 3, -0.6f, 0.6f)), size * (0.9f + 0.22f * i), i + seed, 0x6A5048, 0.55f * (1 - i / 7f), i);
            }
            b.facing(Light.STAR, front, 2.4f * size, 0, GOLD, 0.9f, seed);
            return;
        }
        float r = 3.4f * size;
        b.facing(Light.STAR, v(to.x, 0.8f * size, to.z), 1.6f * r, 0, GOLD, fade(u, 0, 0.3f), seed);
        b.ground(Light.SHOCK, to.x, GROUND + 0.004f * seed, to.z, r * burst(u, 0.35f), FIRE, fade(u, 0, 0.5f), seed);
        if (!big) {
            return;
        }
        b.ground(Light.GROUND, to.x, GROUND, to.z, 1.1f * r, FIRE, leave(u, 0.6f, 1), seed);
        dust(b, to.x, to.z, r, 9, u, 1, 0x7A6458, seed * 5);
        sparks(b, v(to.x, 0.5 * size, to.z), 26, 11 * Mth.sqrt(size), u, 0.8f, FIRE, seed * 17);
        for (int i = 0; i < 6; i++) {                                             // flames thrown up all around
            float w = i * 1.05f + seed;
            float h = size * alea(i + seed, 1.2f, 2.4f) * burst(u, 0.12f) * leave(u, 0.15f, 0.6f);
            b.facing(Light.FLAME, v(to.x + 0.9 * size * Mth.cos(w), h, to.z + 0.9 * size * Mth.sin(w)), h + 0.05f, 0, i % 2 == 0 ? FIRE : GOLD, leave(u, 0.2f, 0.6f), i);
        }
        for (int i = 0; i < 4 && u < 0.7f; i++) {                                 // splinters of rock
            float w = i * 1.6f + seed;
            float far = r * 1.1f * burst(u, 0.7f);
            sculpture(Sculpture.METEOR_SMALL, new Matrix4f().translate(to.x + far * Mth.cos(w), 0.1f + 5 * size * u * (0.65f - u) * 2, to.z + far * Mth.sin(w))
                    .rotate(9 * u + i, v(1, 0.4, 0.3).normalize()).scale(0.16f * size), rgb, GOLD, leave(u, 0.4f, 0.3f), 0.8f);
        }
    }

    /** The skulls of the wandering souls turn around the caster; at each beat some of them bite, and life flows back. */
    private void souls(LightBrush b, float t) {
        int pale = 0xD8F0FF;
        int soul = 0x5AE8E0;
        float born = ramp(t, -0.7f, 0.6f);
        float out = leave(t, LAST_HIT + 0.15f, 0.55f);
        float shown = born * out;
        sculpture(Sculpture.SKULL_SMALL, new Matrix4f(), rgb, pale, 0, 0);
        b.ground(Light.GROUND, 0, GROUND, 0, 9, rgb, 0.7f * shown, 1);
        // the oldest of them rises behind the enemies and looks at the caster
        float beat = t < 0 ? 0 : Mth.frac(t / (EVERY * TICK));
        float lean = 0.12f + 0.10f * Mth.sin(2.2f * t);
        Vector3f old = v(0, 5.4 + 0.25 * Mth.sin(1.7f * t), 12);
        sculpture(Sculpture.SKULL, new Matrix4f().translate(old).rotateY(Mth.PI).rotateX(lean).scale(6.5f * (0.7f + 0.3f * born)), rgb, pale, shown, 0);
        for (int side = -1; side <= 1; side += 2) {
            b.facing(Light.STAR, new Vector3f(old).add(0.9f * side, -0.2f, -1.9f), 2, 0, soul, shown, side + 2);
        }
        for (int i = 0; i < 11; i++) {                                            // the soul it is made of streams up from it
            float w = Mth.lerp(i / 10f, -2.4f, 2.4f);
            Vector3f root = new Vector3f(old).add(2.1f * Mth.sin(w), 1.2f + 1.5f * Mth.cos(w), 1);
            Vector3f tip = new Vector3f(root).add(1.6f * Mth.sin(w), 3.4f + 0.7f * Mth.sin(6 * t + i), 1.6f);
            b.line(Light.PILLAR, root, tip, 0.75f, i % 2 == 0 ? rgb : soul, 0.55f * shown, i);
        }
        int count = 10;
        for (int i = 0; i < count; i++) {
            int ring = i % 2;
            boolean bites = t > 0 && t < LAST_HIT && (i + (int) (t / (EVERY * TICK))) % 3 == 0;
            float dive = bites ? Mth.sin(beat * Mth.PI) : 0;
            float w = i * Mth.TWO_PI / count + (ring == 0 ? 1.9f : -1.4f) * t;
            float r = (ring == 0 ? 7.4f : 4.9f) * (0.45f + 0.55f * born) - 0.6f * dive;
            float y = 1.7f + 1.5f * alea(i + 2) + 0.35f * Mth.sin(3 * t + i) - 0.8f * dive;
            float spin = ring == 0 ? 1 : -1;
            Vector3f at = v(r * Mth.sin(w), y, r * Mth.cos(w));
            Vector3f way = v(spin * Mth.cos(w), 0, -spin * Mth.sin(w));
            float size = (0.95f + 0.45f * alea(i + 9)) * (1 + 0.25f * dive);
            sculpture(Sculpture.SKULL_SMALL, new Matrix4f().translate(at).rotateY((float) Mth.atan2(way.x, way.z)).rotateX(0.35f * dive).scale(size), rgb, pale, shown, 0);
            Vector3f[] tail = new Vector3f[9];
            for (int j = 0; j < tail.length; j++) {
                float back = w - spin * (0.05f + 0.085f * j);
                tail[j] = v(r * Mth.sin(back), y + 0.1 + 0.12 * j * Mth.sin(5 * t + i + 0.7f * j), r * Mth.cos(back));
            }
            b.ribbon(Light.PILLAR, tail, k -> size * (0.62f - 0.5f * k), i % 2 == 0 ? rgb : soul, k -> 0.85f * shown * (1 - k), true, i);
            b.facing(Light.STAR, new Vector3f(at).fma(0.25f * size, way), 0.9f * size, 0, soul, 0.55f * shown, i);
            if (bites) {                                                          // what it tears off flows to the caster
                Vector3f gone = new Vector3f(at).lerp(heart(), beat);
                b.line(Light.SPARK, new Vector3f(at).lerp(heart(), Math.max(0, beat - 0.3f)), gone, 0.16f, pale, shown, i);
                b.ground(Light.SHOCK, at.x, GROUND + 0.01f * i, at.z, 2 * burst(beat, 0.8f), soul, 0.8f * (1 - beat), i);
            }
        }
        if (t < 0) {
            return;
        }
        for (int i = 0; i < 24; i++) {
            float life = Mth.frac(0.8f * t + alea(i));
            float w = i * 2.4f + 1.3f * t;
            float r = 8 * (1 - life);
            b.line(Light.SPARK, v((r + 0.7) * Mth.cos(w - 0.15f), 0.3 + 1.6 * life, (r + 0.7) * Mth.sin(w - 0.15f)), v(r * Mth.cos(w), 0.4 + 1.7 * life, r * Mth.sin(w)), 0.09f, i % 2 == 0 ? soul : pale, shown * Mth.sin(life * Mth.PI), i);
        }
        impact(b, v(0, 0.4, 0), 9, t - LAST_HIT, pale, rgb, 0x6A7A90, 91);
    }
}
