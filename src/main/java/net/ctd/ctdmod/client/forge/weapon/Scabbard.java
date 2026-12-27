package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * What a weapon is put away in. It hangs at the left hip, and it is around the blade while a movement says so: from 0, the blade out, to 1, the guard
 * against its mouth. Between both it slides along the curve of the blade. All of it is told in the frame of the weapon held: the blade along y, the edge
 * towards x, in blocks.
 */
public final class Scabbard {
    /** What one looks like, by the code of its weapon. */
    private static final Map<Integer, WeaponLook> LOOKS = SectLooks.scabbards();

    static {
        LOOKS.put(SpiritWeaponItem.code(WeaponKind.KATANA, WeaponRank.MORTAL), new WeaponLook(PlainScabbard::new, 0xD4E0F0, 0, 1, 0));
    }

    /** The size of a weapon in a fist: see {@link WeaponHold}. */
    private static final float SIZE = 1.2f;

    // Where it is worn, in the frame of the chest, from the neck, in blocks: x to the left, y down, z back.
    private static final Vector3f HIP = new Vector3f(5.2f, 10.2f, -2.0f).div(16);
    private static final Vector3f ALONG = new Vector3f(0.15f, 0.46f, 0.87f).normalize();

    /** A blade that goes back in: until the first it hangs at the hip, from the second on it has come to meet the point. */
    private static final float ENTERS = 0.1f;
    private static final float LEAVES = 0.3f;
    /** From here on the blade holds it, wherever it goes. */
    private static final float HELD = 0.7f;
    /** From here on the blade is home; what is left of it stays under the mouth. Blocks for the second one. */
    private static final float HOME = 0.93f;
    private static final float INSIDE = 0.24f;
    /** A blade that is this far from the hip has left it there, and further it does so for sure. Blocks. */
    private static final float NEAR = 9 / 16f;
    private static final float FAR = 17 / 16f;

    /** The one the player sees of themself. */
    private static final ShownScabbard OWN = new ShownScabbard();

    private Scabbard() {
    }

    public static boolean has(ItemStack stack) {
        return stack.getItem() instanceof SpiritWeaponItem weapon && LOOKS.containsKey(weapon.code());
    }

    /** Draws the weapon in the hand; once it is home, without the blade: it would show through the wood at some angles. */
    public static void holding(ItemStack stack, float deep, Runnable draw) {
        holding(stack, deep, 1, draw);
    }

    /** @param longer how many times longer than its model its blade is shown */
    public static void holding(ItemStack stack, float deep, float longer, Runnable draw) {
        WeaponMeshes.longer = longer;
        WeaponMeshes.hidden = deep > HOME && has(stack) ? INSIDE : WeaponMeshes.WHOLE;
        draw.run();
        WeaponMeshes.longer = 1;
        WeaponMeshes.hidden = WeaponMeshes.WHOLE;
    }

    /** Its look is asked with the code of its weapon turned over: it is not a weapon. */
    static int code(int weapon) {
        return -1 - weapon;
    }

    static WeaponLook look(int code) {
        return LOOKS.get(code(code));
    }

    /** Where it hangs, from the frame of the chest: its origin is at the neck, in blocks. */
    private static Matrix4f worn(Matrix4f chest) {
        Vector3f up = new Vector3f(0, -1, 0);
        Vector3f edge = up.fma(-up.dot(ALONG), ALONG).normalize();
        Matrix3f turn = new Matrix3f(edge, ALONG, new Vector3f(edge).cross(ALONG));
        return new Matrix4f(chest).translate(HIP).rotate(new Quaternionf().setFromNormalized(turn)).scale(SIZE);
    }

    /** The weapon as its model is told, from the fist that holds it. */
    private static Matrix4f model(Matrix4f held, WeaponLook weapon) {
        return new Matrix4f(held).scale(SIZE * weapon.size()).translate(0, -weapon.grip(), 0);
    }

    /** Around the blade of a weapon that is not in a hand. */
    public static void around(Matrix4f held, ItemStack stack, int light) {
        int code = ((SpiritWeaponItem) stack.getItem()).code();
        draw(code, model(held, WeaponLook.of(code)), light);
    }

    /** Empty, at the hip. */
    public static void empty(Matrix4f chest, ItemStack stack, int light) {
        draw(((SpiritWeaponItem) stack.getItem()).code(), worn(chest), light);
    }

    /**
     * @param held the weapon in the fist
     * @param deep how far in the blade is, and {@code draws} whether it is on its way out
     */
    public static void draw(LivingEntity wearer, Matrix4f chest, Matrix4f held, ItemStack stack, float deep, boolean draws, int light) {
        int code = ((SpiritWeaponItem) stack.getItem()).code();
        Matrix4f fromChest = new Matrix4f(chest).invert();
        Matrix4f place = worn(new Matrix4f());
        if (deep > 0 && !draws) {
            Matrix4f sliding = fromChest.mul(model(held, WeaponLook.of(code)).mul(PlainKatana.slid(1 - deep)));
            float gap = sliding.getTranslation(new Vector3f()).distance(place.getTranslation(new Vector3f())) / place.getScale(new Vector3f()).x * SIZE;
            float meets = (float) Mth.smoothstep(Mth.clamp((deep - ENTERS) / (LEAVES - ENTERS), 0, 1));
            float follows = (float) (meets * Math.max(Mth.smoothstep(Mth.clamp((deep - HELD) / (1 - HELD) * 2, 0, 1)), 1 - Mth.smoothstep(Mth.clamp((gap - NEAR) / (FAR - NEAR), 0, 1))));
            place = between(place, sliding, follows);
        }
        draw(code, new Matrix4f(chest).mul(HungScabbard.of(wearer).place(place, draws)), light);
    }

    /** Before the eyes of the one who wears it. @param held the weapon in the fist, from {@code eyes}  @param longer as in {@link #holding}; the rest is told in the other {@link #draw} */
    public static void seen(Matrix4f eyes, Matrix4f held, ItemStack stack, float longer, float deep, boolean draws, int light) {
        int code = ((SpiritWeaponItem) stack.getItem()).code();
        // it must be there at the first blow
        WeaponMeshes.prepare(code(code));
        Matrix4f place = OWN.place(model(held, WeaponLook.of(code)), longer, deep, draws);
        if (place != null) {
            WeaponMeshes.longer = longer;
            draw(code, new Matrix4f(eyes).mul(place), light);
            WeaponMeshes.longer = 1;
        }
    }

    private static void draw(int weapon, Matrix4f place, int light) {
        WeaponMeshes.drawWeapon(code(weapon), place, WeaponClient.light(LightTexture.block(light), LightTexture.sky(light), Minecraft.getInstance().level));
    }

    static Matrix4f between(Matrix4f from, Matrix4f to, float amount) {
        Quaternionf turn = from.getNormalizedRotation(new Quaternionf()).slerp(to.getNormalizedRotation(new Quaternionf()), amount);
        return new Matrix4f().translation(from.getTranslation(new Vector3f()).lerp(to.getTranslation(new Vector3f()), amount)).rotate(turn)
                .scale(from.getScale(new Vector3f()).lerp(to.getScale(new Vector3f()), amount));
    }
}
