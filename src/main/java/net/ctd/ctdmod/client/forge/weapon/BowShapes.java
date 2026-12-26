package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;

import net.ctd.ctdmod.client.combat.anim.BowString;
import net.minecraft.util.Mth;

/** A bow whose string moves: a few shapes of it, sculpted once, and the nearest to what the hand does. */
final class BowShapes {
    /** From a string at rest to one drawn whole, and on each side of its place when it trembles. */
    private static final int PULLS = 24;
    private static final int HUMS = 3;
    private static final float HUM = 0.011f;
    /** Beside the codes of the weapons. */
    private static final int KEYS = 1 << 20;
    private static final int LOOSE = PULLS + 1 + HUMS;
    private static final int ARROW = 1 << 21;

    private BowShapes() {
    }

    static void draw(int code, Matrix4f pose, float light) {
        BowString.State string = BowString.take();
        int shape = string.pull() >= 0 ? Math.round(PULLS * Math.min(1, string.pull())) : LOOSE + Mth.clamp(Math.round(string.hum() / HUM), -HUMS, HUMS);
        WeaponMeshes.drawShape(code, KEYS + shape, () -> shape <= PULLS ? new PlainBow((float) shape / PULLS) : new PlainBow(-1, (shape - LOOSE) * HUM), pose, light);
    }

    /** An arrow alone, along y from its nock. */
    static void arrow(int code, Matrix4f pose, float light) {
        WeaponMeshes.drawOnly(code, ARROW, PlainBow.Arrow::new, pose, light);
    }
}
