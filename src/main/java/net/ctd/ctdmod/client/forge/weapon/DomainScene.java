package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightArt.TICK;
import static net.ctd.ctdmod.client.forge.weapon.LightArt.ramp;
import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.weapon.Domains;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.neoforged.neoforge.registries.DeferredItem;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** What stands in the domain of the demon sword, over the land and the sky the shader has painted: x to the left of its owner, z ahead. */
final class DomainScene {
    static final int PLACES = 170;
    static final int COLOR = 0xFF3A2A;
    /** The swords that fall in it. */
    private static final int[] BLADES = ForgeWeapons.ALL.stream().map(DeferredItem::get).filter(weapon -> weapon.kind() == WeaponKind.SWORD).mapToInt(SpiritWeaponItem::code).toArray();

    private final Matrix4f frame;
    private final Vector3f[] places;
    private final float t;
    private final float radius;
    /** 1, then down to 0 as the domain falls apart. */
    private final float out;
    private final LightBrush b;

    DomainScene(Matrix4f frame, Vector3f[] places, float ticks, float radius) {
        this.frame = frame;
        this.places = places;
        this.t = ticks * TICK;
        this.radius = radius;
        this.out = Mth.clamp((Domains.TICKS - ticks) / Domains.CLOSING, 0, 1);
        this.b = new LightBrush(frame);
    }

    void paint() {
        tomb();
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
        for (int i = 3; i < PLACES; i += 6) {
            Vector3f foot = places[i];
            float falls = ramp(t, 0.15f + 0.006f * i, 0.28f);
            if (!inside(foot) || falls <= 0 || out < 0.5f) {
                continue;
            }
            float size = alea(i, 1.6f, 3.6f);
            Matrix4f sword = new Matrix4f().translate(foot.x, foot.y + size * 0.72f + 14 * (1 - falls), foot.z).rotateY(6.28f * alea(i + 7))
                    .rotateZ(Mth.PI + alea(i + 3, -0.28f, 0.28f)).scale(size);
            WeaponMeshes.drawWeapon(BLADES[i / 6 % BLADES.length], framed(sword), 0.8f);
        }
        drift(Light.PETAL, 50, -0.10f, 0.05f, 0x4A4444, 0xB02418, 0.8f);
        drift(Light.SPARK, 14, 0.12f, 0.03f, COLOR, 0xFFD0C0, 0.8f);
    }
}
