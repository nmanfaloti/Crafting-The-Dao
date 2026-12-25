package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.weapon.Domains;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** What a domain does by itself to someone its owner strikes. */
final class DomainStrike implements WorldEffect {
    private static final int TICKS = 18;

    private final Entity target;
    private final int code;
    private final float lean;
    private int age;

    DomainStrike(Entity target, int code) {
        this.target = target;
        this.code = code;
        this.lean = target.getRandom().nextFloat() * Mth.TWO_PI;
    }

    @Override
    public void tick() {
        if (age == Domains.BLADE_FALLS) {
            WorldEffects.sound(center(), SoundEvents.TRIDENT_HIT_GROUND, 1, 0.8f);
        }
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= TICKS;
    }

    @Override
    public Vec3 center() {
        return target.position();
    }

    @Override
    public double reach() {
        return 48;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float t = age + partialTick;
        Vec3 at = target.getPosition(partialTick).subtract(fx.camera());
        Matrix4f frame = new Matrix4f().translate((float) at.x, (float) at.y, (float) at.z);
        LightBrush b = new LightBrush(frame);
        float left = 1 - t / (TICKS + 1);
        float middle = 0.6f * target.getBbHeight();
        float falls = Mth.clamp(t / Domains.BLADE_FALLS, 0, 1);
        float y = 0.5f + 11 * (1 - falls * falls);
        Matrix4f sword = new Matrix4f(frame).rotateY(lean).rotateX(0.35f).translate(0, y + 1.6f, 0).rotateZ(Mth.PI).scale(2.4f);
        if (left > 0.15f) {
            WeaponMeshes.drawWeapon(code, sword, 1);
        }
        Vector3f tip = v(0, y, 0);
        b.line(Light.CUT, tip, v(0, y + 6 * (1 - 0.7f * falls), 0), 0.22f, DomainScene.COLOR, 0.8f * left, 1);
        if (falls >= 1) {
            float open = Anime.vif((t - Domains.BLADE_FALLS) / 6);
            b.ground(Light.SHOCK, 0, 0.06f, 0, 2.2f * open, DomainScene.COLOR, left, 2);
            b.facing(Light.STAR, v(0, middle, 0), 1.2f, 0.3f, DomainScene.COLOR, left, 3);
        }
        b.paint();
    }
}
