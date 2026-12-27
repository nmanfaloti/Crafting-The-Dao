package net.ctd.ctdmod.client.combat.anim;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.SwordOnBack;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * How a weapon with a handle is held before the eyes of the player while no blow is given. In blocks, from the eyes: x to the right, y up, z back.
 *
 * @param hand  the middle of the fist
 * @param blade where the blade goes
 * @param edge  where the cutting edge looks: at the enemy, so that the flat is only seen from the side
 * @param elbow where the forearm comes from: behind the edge, across the handle
 * @param along how far behind the middle of the weapon the fist is, in blocks of the weapon
 * @param apart how far ahead of it the other fist holds the weapon, or 0 if it does not
 */
record Grip(Vector3f hand, Vector3f blade, Vector3f edge, Vector3f elbow, float along, float apart) {
    /** Out of a fight: beside the view, the point up and ahead. */
    static final Grip RELAXED = new Grip(new Vector3f(0.54f, -0.46f, -0.82f), new Vector3f(-0.10f, 0.80f, -0.58f), new Vector3f(-0.18f, 0, -1), new Vector3f(0.86f, -0.66f, -0.05f), 0, 0);
    /** En garde: nearer to the middle, the point towards the enemy. */
    static final Grip READY = new Grip(new Vector3f(0.42f, -0.44f, -0.82f), new Vector3f(-0.12f, 0.70f, -0.70f), new Vector3f(-0.22f, 0, -1), new Vector3f(0.80f, -0.70f, -0.05f), 0, 0);
    /** On guard: the blade across the view as a bar, its flat to the blows; the other palm pushes against it. */
    static final Grip GUARD = new Grip(new Vector3f(0.42f, -0.50f, -0.82f), new Vector3f(-0.88f, 0.47f, 0), new Vector3f(-0.47f, -0.88f, 0), new Vector3f(0.88f, -0.74f, -0.05f), 0, 0);
    /** Out of a fight, by kind, for those that are not held as a sword. The scythe stands at the side as a staff, its blade away from the eyes. */
    private static final Map<WeaponKind, Grip> CARRIED = new HashMap<>(Map.of(
            WeaponKind.SCYTHE, new Grip(new Vector3f(0.66f, -0.42f, -1.05f), new Vector3f(0.20f, 1, -0.38f), new Vector3f(-0.30f, 0, -1), new Vector3f(0.90f, -0.80f, -0.05f), 0.05f, 0)));
    private static final float SIZE = 0.78f;

    /** How it is held out of a fight, or nothing for what is held as the game does. */
    @Nullable
    static Grip carried(ItemStack stack) {
        Grip own = stack.getItem() instanceof SpiritWeaponItem weapon ? CARRIED.get(weapon.kind()) : null;
        return own == null && stack.is(SwordOnBack.SWORDS) ? RELAXED : own;
    }

    Grip towards(Grip other, float amount) {
        return new Grip(new Vector3f(hand).lerp(other.hand, amount), new Vector3f(blade).lerp(other.blade, amount), new Vector3f(edge).lerp(other.edge, amount),
                new Vector3f(elbow).lerp(other.elbow, amount), Mth.lerp(amount, along, other.along), Mth.lerp(amount, apart, other.apart));
    }

    /** From the weapon, its blade along y and its edges along x, to the eyes. */
    Matrix4f place() {
        Vector3f up = new Vector3f(blade).normalize();
        Vector3f cut = new Vector3f(edge).sub(new Vector3f(up).mul(edge.dot(up))).normalize();
        Vector3f flat = new Vector3f(cut).cross(up);
        return new Matrix4f().translation(hand).rotate(new Quaternionf().setFromNormalized(new Matrix3f(cut, up, flat))).scale(SIZE).translate(0, along, 0);
    }
}
