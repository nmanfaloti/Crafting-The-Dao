package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A dagger that nobody holds any more, and the thread it hangs from: what the hidden hands of the Tang throw and plant. */
final class HiddenBlade {
    /** Poison and night, the colours of the Tang. */
    static final ArtColor COLOR = new ArtColor(0x35D67A, 0xC58BFF);
    /** As in the hands. */
    private static final float SIZE = 1.2f;
    /** Half of a thread and of its glow, in blocks. */
    private static final float THREAD = 0.028f;
    private static final float GLOW = 0.10f;
    private static final int WHITE = 0xF4EAFF;

    private HiddenBlade() {
    }

    /** The weapon someone holds, by its code; -1 if it is none. */
    static int code(LivingEntity body) {
        return body.getMainHandItem().getItem() instanceof SpiritWeaponItem weapon ? weapon.code() : -1;
    }

    /** @param at the middle of its handle, from the camera @param way where it points, of length 1 @param roll about itself, in radians */
    static void draw(FxBrush fx, int code, Vec3 at, Vector3f way, float roll, float size) {
        if (code >= 0) {
            WeaponLook look = WeaponLook.of(code);
            Matrix4f pose = new Matrix4f(fx.pose().last().pose()).translate(fx.local(at)).rotate(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way)).rotateY(roll)
                    .scale(SIZE * size * look.size()).translate(0, -look.grip(), 0);
            WeaponMeshes.drawWeapon(code, pose, WeaponClient.light(at));
        }
    }

    /** A tense thread, always seen: a hair of silver in a green glow. */
    static void thread(LightBrush light, Vector3f from, Vector3f to, float shown, int seed) {
        light.line(LightBrush.Light.SPARK, from, to, GLOW, COLOR.deep(), 0.75f * shown, seed);
        light.line(LightBrush.Light.CUT, from, to, THREAD, WHITE, shown, seed);
    }
}
