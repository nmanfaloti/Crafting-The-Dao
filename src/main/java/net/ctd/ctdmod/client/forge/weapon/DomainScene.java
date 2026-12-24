package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightArt.TICK;
import static net.ctd.ctdmod.client.forge.weapon.LightArt.ramp;
import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.weapon.Domains;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** What stands in the domain of each weapon, over the land and the sky the shader has painted: x to the left of its owner, z ahead. */
final class DomainScene {
    static final int PLACES = 170;
    /** The colour of each domain, in the order of the kinds of weapons. */
    private static final int[] COLORS = {0xFF3A2A, 0x9A6BFF, 0xFF5A1E, 0xFF6A2E, 0x9A6BFF, 0xFFC04A, 0x9A4BFF, 0xFF7FA6, 0x9A4BFF};

    private final int code;
    private final Matrix4f frame;
    private final Vector3f[] places;
    private final float t;
    private final float radius;
    private final int rgb;
    /** 1, then down to 0 as the domain falls apart. */
    private final float out;
    private final LightBrush b;

    DomainScene(int code, Matrix4f frame, Vector3f[] places, float ticks, float radius) {
        this.code = code;
        this.frame = frame;
        this.places = places;
        this.t = ticks * TICK;
        this.radius = radius;
        this.rgb = color(code);
        this.out = Mth.clamp((Domains.TICKS - ticks) / Domains.CLOSING, 0, 1);
        this.b = new LightBrush(frame);
    }

    static int color(int code) {
        return COLORS[code / 6];
    }

    void paint() {
        switch (WeaponKind.values()[code / 6]) {
            case SWORD -> tomb();
            case SPEAR -> clouds();
            case SABRE -> forge();
            case AXE -> mountain();
            case BOW -> night();
            case GAUNTLETS -> temple();
            case DAGGER -> belly();
            case FAN -> upsideDown();
            case SCYTHE -> lake();
        }
        b.paint();
    }

    private Matrix4f framed(Matrix4f place) {
        return new Matrix4f(frame).mul(place);
    }

    private boolean inside(Vector3f p) {
        return p != null && p.x * p.x + p.z * p.z < (radius - 1) * (radius - 1);
    }

    /** Lights that rise or fall slowly all over the domain. */
    private void drift(Light light, int count, float speed, float size, int one, int other, float strength) {
        for (int i = 0; i < count; i++) {
            float life = Mth.frac(speed * t * alea(i + 50, 0.7f, 1.3f) + alea(i));
            float w = i * 2.399f + 0.2f * t;
            float r = alea(i + 9, 2.5f, Domains.RADIUS - 2);
            Vector3f p = v(r * Mth.cos(w), 0.2 + 9 * (speed < 0 ? life + 1 : life), r * Mth.sin(w));
            if (speed < 0) {
                p.y -= 9;
            }
            if (r < radius - 1) {
                Vector3f way = v(0.6 * Mth.sin(1.3f * t + i), 1, 0.6 * Mth.cos(1.1f * t + 2 * i)).normalize(size * 4);
                b.line(light, new Vector3f(p).sub(way), p, size, i % 3 == 0 ? other : one, strength * out * Mth.sin(life * Mth.PI), i);
            }
        }
    }

    /** Swords fallen from the sky, stuck in the ash. */
    private void tomb() {
        int[] blades = {0, 1, 3, 5};
        for (int i = 3; i < PLACES; i += 6) {
            Vector3f foot = places[i];
            float falls = ramp(t, 0.15f + 0.006f * i, 0.28f);
            if (!inside(foot) || falls <= 0 || out < 0.5f) {
                continue;
            }
            float size = alea(i, 1.6f, 3.6f);
            Matrix4f sword = new Matrix4f().translate(foot.x, foot.y + size * 0.72f + 14 * (1 - falls), foot.z).rotateY(6.28f * alea(i + 7))
                    .rotateZ(Mth.PI + alea(i + 3, -0.28f, 0.28f)).scale(size);
            WeaponMeshes.drawWeapon(blades[i / 6 % 4], framed(sword), 0.8f);
        }
        drift(Light.PETAL, 50, -0.10f, 0.05f, 0x4A4444, 0xB02418, 0.8f);
        drift(Light.SPARK, 14, 0.12f, 0.03f, rgb, 0xFFD0C0, 0.8f);
    }

    /** A dragon swims around, half in the clouds. */
    private void clouds() {
        Vector3f[] way = new Vector3f[97];
        float head = 0.42f * t;
        for (int i = 0; i < way.length; i++) {
            float w = head - 0.030f * i;
            float r = 19.5f + 1.2f * Mth.sin(2 * w);
            way[i] = v(r * Mth.sin(w), 6.5 + 4.5 * Mth.sin(1.5f * w) + 0.7 * Mth.sin(6 * w), r * Mth.cos(w));
        }
        LightArt.dragon(frame, t, b, way, null, null, 1.15f, rgb, 0xFFE2C8, ramp(t, 0.8f, 1.2f) * out, 3);
        for (int i = 0; i < 26; i++) {                                            // banks that pass by
            float w = i * 2.399f + 0.05f * t * (i % 2 == 0 ? 1 : 1.5f);
            float r = alea(i, 9, 22);
            if (r < radius - 2) {
                Vector3f p = v(r * Mth.cos(w), alea(i + 5, -0.4f, 1.0f), r * Mth.sin(w));
                b.oval(Light.SMOKE, p, alea(i + 8, 2.4f, 4.5f), alea(i + 3, 0.8f, 1.5f), 0, i % 3 == 0 ? 0xFFD8C8 : 0xD8B8E8, 0.45f * out * b.away(p, 7), i);
            }
        }
        drift(Light.SPARK, 24, 0.10f, 0.03f, 0xFFE8D0, rgb, 0.7f);
    }

    private void forge() {
        for (int i = 5; i < PLACES; i += 9) {
            Vector3f foot = places[i];
            if (inside(foot)) {
                float beat = Mth.frac(0.22f * t + alea(i));
                float high = alea(i + 2, 1.4f, 3.8f) * Mth.sin(beat * Mth.PI);
                float seen = b.away(foot, 5);
                b.line(Light.FLAME, foot, new Vector3f(foot).add(0, high, 0), 0.32f * high, 0xFF7A28, 0.9f * out * seen, i);
                b.ground(Light.GROUND, foot.x, foot.y + 0.04f, foot.z, 1.5f, rgb, 0.8f * out * Mth.sin(beat * Mth.PI), i);
            }
        }
        drift(Light.SPARK, 110, 0.22f, 0.035f, 0xFF8A30, 0xFFD070, 1);
        drift(Light.PETAL, 26, -0.09f, 0.035f, 0x2A2220, 0x5A2A1A, 0.8f);
    }

    /** Pieces of the mountain float, turn, and look for their place. */
    private void mountain() {
        for (int i = 0; i < 16; i++) {
            float w = i * 2.399f + 0.05f * t;
            float r = alea(i, 9, 21);
            float size = alea(i + 4, 0.7f, 2.6f);
            float up = ramp(t, 0.2f + 0.05f * i, 1.2f);
            if (r < radius - 2) {
                Matrix4f rock = new Matrix4f().translate(r * Mth.cos(w), -3 + up * alea(i + 6, 5.5f, 13) + 0.4f * Mth.sin(0.8f * t + i), r * Mth.sin(w))
                        .rotateXYZ(0.11f * t + i, 0.17f * t + 2 * i, 0).scale(size, 0.75f * size, size);
                WeaponMeshes.sculpture(Sculpture.METEOR_SMALL, framed(rock), rgb, 0xFFD0A0, up * out, 0.12f);
            }
        }
        for (int i = 0; i < 5; i++) {
            float life = Mth.frac(0.30f * t + alea(i + 3));
            float w = i * 2.399f + Mth.floor(0.30f * t + alea(i + 3)) * 1.7f;
            Vector3f foot = v(14 * Mth.cos(w), 0, 14 * Mth.sin(w));
            if (life < 0.12f && radius > 16) {                                    // the sky lets light fall through its cracks
                b.line(Light.PILLAR, foot, new Vector3f(foot).add(0, 16, 0), 0.8f, rgb, 0.7f * (1 - life / 0.12f) * out, i);
            }
        }
        drift(Light.SHARD, 46, 0.07f, 0.07f, 0x8A7468, rgb, 0.9f);
        drift(Light.SPARK, 24, 0.16f, 0.03f, rgb, 0xFFD0A0, 0.9f);
    }

    /** Rifts that lead anywhere, and the lines between the stars. */
    private void night() {
        Vector3f[] rifts = new Vector3f[9];
        for (int i = 0; i < rifts.length; i++) {
            float w = i * Mth.TWO_PI / rifts.length + 0.3f * alea(i) + 0.03f * t;
            float r = alea(i + 2, 14, 20);
            rifts[i] = v(r * Mth.sin(w), alea(i + 5, 2.8f, 9), r * Mth.cos(w));
            float open = ramp(t, 0.5f + 0.12f * i, 0.5f) * out;
            if (r < radius - 1) {
                b.oval(Light.RIFT, rifts[i], 1.25f * open, (2.1f + 0.2f * Mth.sin(1.5f * t + i)) * open, 0.35f * Mth.sin(i * 3f), rgb, Math.min(1, 2 * open), i);
            }
        }
        for (int i = 0; i < rifts.length; i++) {
            Vector3f to = rifts[(i * 4 + 4) % rifts.length];
            float run = Mth.frac(0.35f * t + alea(i + 8));
            float seen = ramp(t, 1.5f, 1) * out;
            b.line(Light.CUT, rifts[i], to, 0.035f, 0xC8C0FF, 0.35f * seen, i);
            Vector3f p = new Vector3f(rifts[i]).lerp(to, run);                    // an arrow goes from one to the other
            Vector3f way = new Vector3f(to).sub(rifts[i]).normalize(1.6f);
            b.line(Light.SPARK, new Vector3f(p).sub(way), p, 0.09f, 0xE8DCFF, seen * Mth.sin(run * Mth.PI), i);
        }
        for (int i = 0; i < 46; i++) {
            float w = i * 2.399f;
            float r = alea(i, 3, 22);
            if (r < radius - 1) {
                b.facing(Light.STAR, v(r * Mth.cos(w), alea(i + 3, 0.3f, 12), r * Mth.sin(w)), alea(i + 9, 0.10f, 0.34f), 0, i % 3 == 0 ? 0xFFD8F0 : 0xB8B0FF,
                        out * (0.5f + 0.5f * Mth.sin(2 * t + i)), i);
            }
        }
    }

    /** Four hands of light hold the place, palms towards it. */
    private void temple() {
        float up = ramp(t, 0.5f, 1.3f);
        int gold = 0xFFD070;
        for (int i = 0; i < 4; i++) {
            float w = Mth.PI / 4 + i * Mth.HALF_PI;
            float r = 19;
            Matrix4f hand = new Matrix4f().translate(r * Mth.sin(w), -5 + up * (9.5f + 0.4f * Mth.sin(0.8f * t + i)), r * Mth.cos(w)).rotateY(w + Mth.PI).rotateX(0.18f).scale(7.5f);
            WeaponMeshes.spirit(WeaponMeshes.SPIRITS + Esprit.MAIN, framed(hand), 0xB8481A, up * out);
        }
        for (int i = 0; i < 2; i++) {
            b.ground(Light.SIGIL, 0, 11.5f + 2.2f * i, 0, (9 - 3.4f * i) * up, (i == 0 ? 0.12f : -0.2f) * t, gold, 0.65f * up * out, 4 + i);
        }
        for (int i = 4; i < PLACES; i += 13) {
            Vector3f foot = places[i];
            if (inside(foot)) {
                LightArt.lotus(b, new Vector3f(foot).add(0, 0.06f, 0), 0.75f * up, 0.55f + 0.25f * Mth.sin(0.7f * t + i), 0xFFE2A0, 0xFFF6DC, 0.8f * out);
            }
        }
        drift(Light.SPARK, 60, 0.10f, 0.03f, gold, 0xFFF6DC, 0.9f);
        drift(Light.PETAL, 34, -0.08f, 0.05f, gold, 0xFFF0C8, 0.9f);
    }

    /** Its coils close the horizon; now and then, one of its eyes opens nearby. */
    private void belly() {
        Vector3f[] way = new Vector3f[97];
        float head = -0.16f * t;
        for (int i = 0; i < way.length; i++) {
            float w = head + 0.034f * i;
            way[i] = v(20.5 * Mth.sin(w), 2.4 + 1.8 * Mth.sin(2 * w + 0.4f * t), 20.5 * Mth.cos(w));
        }
        LightArt.dragon(frame, t, b, way, null, null, 1.5f, 0x5A2AA0, rgb, ramp(t, 0.9f, 1.4f) * out, 6);
        for (int i = 0; i < 12; i++) {
            float life = 0.12f * t + alea(i);
            float open = Mth.sin(Mth.PI * Mth.clamp(Mth.frac(life) * 1.6f, 0, 1));
            float w = i * 2.399f + 2.1f * Mth.floor(life);
            Vector3f p = v(alea(i + 4, 8, 18) * Mth.cos(w), alea(i + 7, 1.6f, 7), alea(i + 4, 8, 18) * Mth.sin(w));
            if (open > 0.02f && radius > 19) {
                b.oval(Light.EYE, p, 0.9f, 0.85f * open + 0.02f, 0.3f * Mth.sin(i), rgb, Math.min(1, 2 * open) * out, i);
            }
        }
        drift(Light.SPARK, 34, 0.06f, 0.025f, rgb, 0xD8B0FF, 0.7f);
    }

    /** Petals fall upwards, whirlwinds turn around. */
    private void upsideDown() {
        drift(Light.PETAL, 150, 0.11f, 0.055f, 0xFF9AB4, 0xFFE8E4, 1);
        for (int n = 0; n < 5; n++) {
            float w = n * Mth.TWO_PI / 5 + 0.10f * t;
            Vector3f at = v(16 * Mth.sin(w), 0, 16 * Mth.cos(w));
            if (radius < 19) {
                continue;
            }
            for (int s = 0; s < 3; s++) {
                Vector3f[] curl = new Vector3f[25];
                for (int i = 0; i < curl.length; i++) {
                    float k = i / 24f;
                    float turn = 7 * k + 2.4f * t + s * 2.09f;
                    float wide = 0.4f + 2.2f * k * k;
                    curl[i] = v(at.x + wide * Mth.cos(turn), 9 * k, at.z + wide * Mth.sin(turn));
                }
                b.ribbon(Light.SLASH, curl, k -> 0.10f + 0.30f * k, 0xFFE6E0, k -> 0.55f * out * ramp(t, 0.6f, 1), true, s);
            }
            LightArt.whirl(b, Light.PETAL, at.x, at.z, 2.6f, 9, 16, t, 0.32f, rgb, 0xFFF0EC, 0.9f * out);
        }
        b.quad(Light.TAIJI, v(0, 13, 0), v(5.5 * Mth.cos(0.2f * t), 0, 5.5 * Mth.sin(0.2f * t)), v(-5.5 * Mth.sin(0.2f * t), 0, 5.5 * Mth.cos(0.2f * t)), rgb, 0.7f * ramp(t, 0.6f, 0.8f) * out, 1);
    }

    /** The Reaper who watches, and the wheat of souls. */
    private void lake() {
        int pale = 0xE0C8FF;
        int rose = 0xFF6AB4;
        float risen = ramp(t, 0.9f, 1.4f) * out;
        Matrix4f reaper = new Matrix4f().translate(0, 11.5f + 0.4f * Mth.sin(0.9f * t) - 9 * (1 - risen), 19).rotateY(Mth.PI + 0.10f * Mth.sin(0.5f * t)).rotateX(0.16f).scale(4.4f);
        WeaponMeshes.sculpture(Sculpture.REAPER, framed(reaper), rgb, pale, risen, 0);
        if (risen > 0.6f) {
            WeaponMeshes.drawWeapon(code, framed(reaper).translate(0.55f, -1.02f, 1.27f).rotateX(1.35f)
                    .mul(new Matrix4f(0, 0, 1, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1)).scale(2.5f), 1);
        }
        for (int side = -1; side <= 1; side += 2) {
            b.facing(Light.STAR, reaper.transformPosition(v(0.14 * side, 0.14, 0.42)), 2.2f, 0, rose, risen, side + 2);
        }
        for (int i = 0; i < PLACES; i++) {
            Vector3f foot = places[i];
            if (!inside(foot)) {
                continue;
            }
            float grown = ramp(t, 0.25f + 0.004f * i, 0.7f) * out;
            float h = alea(i, 0.9f, 1.7f) * grown;
            float bend = 0.22f * Mth.sin(1.3f * t + 0.35f * foot.x + 0.2f * foot.z) + 0.06f * Mth.sin(3.1f * t + i);
            Vector3f top = new Vector3f(foot).add(bend * h, h, 0.4f * bend * h);
            float seen = b.away(top, 3);
            b.line(Light.CUT, foot, top, 0.10f, rgb, 0.55f * grown * seen, i);
            b.line(Light.PETAL, new Vector3f(foot).lerp(top, 0.62f), new Vector3f(foot).lerp(top, 1.12f), 0.10f, i % 4 == 0 ? rose : pale, 0.8f * grown * seen, i);
        }
        drift(Light.SPARK, 36, 0.16f, 0.13f, pale, rose, 0.8f);
    }
}
