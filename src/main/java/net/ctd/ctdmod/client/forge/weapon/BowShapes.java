package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.VertexBuffer;

import net.ctd.ctdmod.client.combat.anim.BowString;
import net.minecraft.util.Mth;

/** A bow whose string moves: a few shapes of it, sculpted once, and the nearest to what the hand does. */
final class BowShapes {
    /** From a string at rest to one drawn whole, and on each side of its place when it trembles. */
    private static final int PULLS = 16;
    private static final int HUMS = 3;
    private static final float HUM = 0.011f;
    /** Beside the codes of the weapons. */
    private static final int KEYS = 1 << 20;
    private static final int LOOSE = PULLS + 1 + HUMS;
    private static final int COUNT = LOOSE + HUMS + 1;
    private static final int ARROW = 1 << 21;
    /** The fire around it follows one shape out of so many. */
    private static final int BURNING = 2;

    private BowShapes() {
    }

    /** Tells the code of what the fire goes around: see {@link FlameSheath}. */
    static int draw(int code, Matrix4f pose, float light) {
        BowString.State string = BowString.take();
        VertexBuffer[] shapes = shapes();
        VertexBuffer shape = string.pull() < 0 ? shapes[LOOSE + Mth.clamp(Math.round(string.hum() / HUM), -HUMS, HUMS)] : nearest(shapes, Math.round(PULLS * Math.min(1, string.pull())));
        shape = shape == null ? shapes[LOOSE] : shape;
        if (shape != null) {
            WeaponMeshes.draw(shape, pose, code, light, 0, 0, WeaponMeshes.WHOLE);
        }
        return KEYS + (string.pull() < 0 ? 0 : BURNING * Math.round((float) PULLS / BURNING * Math.min(1, string.pull())));
    }

    static boolean has(int code) {
        return code >= KEYS && code <= KEYS + PULLS;
    }

    /** What burns of a bow whose limbs are bent so. */
    static FlameSheath.Silhouette burning(int code, int rows) {
        return new PlainBow((float) (code - KEYS) / PULLS).silhouette(0, rows);
    }

    /** All of them, so that none is missing in the middle of a blow; the one at rest is sculpted first. */
    private static VertexBuffer[] shapes() {
        VertexBuffer[] all = new VertexBuffer[COUNT];
        all[LOOSE] = shape(LOOSE);
        for (int i = 0; i < COUNT; i++) {
            all[i] = i == LOOSE ? all[i] : shape(i);
        }
        return all;
    }

    private static VertexBuffer shape(int shape) {
        return WeaponMeshes.ready(KEYS + shape, () -> shape <= PULLS ? new PlainBow((float) shape / PULLS) : new PlainBow(-1, (shape - LOOSE) * HUM));
    }

    /** The nearest pull that is sculpted, or nothing. */
    private static VertexBuffer nearest(VertexBuffer[] shapes, int pull) {
        for (int far = 0; far <= PULLS; far++) {
            for (int i = pull - far; i <= pull + far; i += Math.max(1, 2 * far)) {
                if (i >= 0 && i <= PULLS && shapes[i] != null) {
                    return shapes[i];
                }
            }
        }
        return null;
    }

    /** An arrow alone, along y from its nock. */
    static void arrow(int code, Matrix4f pose, float light) {
        VertexBuffer arrow = WeaponMeshes.ready(ARROW, PlainBow.Arrow::new);
        if (arrow != null) {
            WeaponMeshes.draw(arrow, pose, code, light, 0, 0, WeaponMeshes.WHOLE);
        }
    }
}
