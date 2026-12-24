package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.weapon.Domains;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.minecraft.client.Minecraft;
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
    private final WeaponKind kind;
    private final int code;
    private final int rgb;
    private final float lean;
    private int age;

    DomainStrike(Entity target, int code) {
        this.target = target;
        this.code = code;
        this.kind = WeaponKind.values()[code / 6];
        this.rgb = DomainScene.color(code);
        this.lean = target.getRandom().nextFloat() * Mth.TWO_PI;
    }

    @Override
    public void tick() {
        if (age == 0 && kind == WeaponKind.BOW) {
            WorldEffects.sound(center(), SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.5f);
        } else if (age == 0 && kind == WeaponKind.AXE) {
            WorldEffects.sound(center(), SoundEvents.MACE_SMASH_GROUND, 0.9f, 0.7f);
        } else if (age == 0 && kind == WeaponKind.DAGGER) {
            WorldEffects.sound(center(), SoundEvents.PLAYER_ATTACK_CRIT, 1, 0.6f);
        } else if (age == 0 && (kind == WeaponKind.SABRE || kind == WeaponKind.SCYTHE || kind == WeaponKind.FAN)) {
            WorldEffects.sound(center(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 0.7f);
        } else if (age == 0 && kind == WeaponKind.GAUNTLETS) {
            WorldEffects.sound(center(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 0.6f);
        } else if (age == 0 && kind == WeaponKind.SPEAR) {
            WorldEffects.sound(center(), SoundEvents.TRIDENT_THUNDER.value(), 0.4f, 1.6f);
        } else if (age == Domains.BLADE_FALLS && kind == WeaponKind.SWORD) {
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
        switch (kind) {
            case SWORD -> {
                float falls = Mth.clamp(t / Domains.BLADE_FALLS, 0, 1);
                float y = 0.5f + 11 * (1 - falls * falls);
                Matrix4f sword = new Matrix4f(frame).rotateY(lean).rotateX(0.35f).translate(0, y + 1.6f, 0).rotateZ(Mth.PI).scale(2.4f);
                if (left > 0.15f) {
                    WeaponMeshes.drawWeapon(code, sword, 1);
                }
                Vector3f tip = v(0, y, 0);
                b.line(Light.CUT, tip, v(0, y + 6 * (1 - 0.7f * falls), 0), 0.22f, rgb, 0.8f * left, 1);
                if (falls >= 1) {
                    float open = Anime.vif((t - Domains.BLADE_FALLS) / 6);
                    b.ground(Light.SHOCK, 0, 0.06f, 0, 2.2f * open, rgb, left, 2);
                    b.facing(Light.STAR, v(0, middle, 0), 1.2f, 0.3f, rgb, left, 3);
                }
            }
            case AXE -> {
                float open = Anime.vif(t / 8);
                b.ground(Light.SHOCK, 0, 0.06f, 0, 3.8f * open, rgb, left, 2);
                b.ground(Light.GROUND, 0, 0.07f, 0, 3.4f, rgb, left, 5);
            }
            case BOW -> {
                Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
                Vector3f way = eye.subtract(target.position()).multiply(1, 0, 1).normalize().toVector3f();
                float open = Math.min(1, t / 3) * Math.min(1, 3 * left);
                b.oval(Light.RIFT, new Vector3f(way).mul(3).add(0, middle, 0), 0.7f * open, 1.2f * open, 0.3f, rgb, open, 2);
                Vector3f out = new Vector3f(way).mul(3 - 4 * Math.min(1, t / 4)).add(0, middle, 0);
                b.line(Light.CUT, new Vector3f(way).mul(1.4f).add(out), out, 0.12f, 0xE8DCFF, left, 4);
                b.facing(Light.STAR, v(0, middle, 0), 1.1f, 0.2f, rgb, 0.8f * left, 3);
            }
            case SPEAR -> {
                float falls = Math.min(1, t / 3);
                b.line(Light.PILLAR, v(0, 14 * (1 - falls), 0), v(0.4, 14, 0.3), 0.55f, rgb, left * left, 1);
                b.ground(Light.SHOCK, 0, 0.06f, 0, 2.4f * Anime.vif(t / 8), rgb, left, 2);
                b.facing(Light.STAR, v(0, middle, 0), 1.5f, 0.2f, 0xFFE2C8, left, 3);
            }
            case GAUNTLETS -> {
                float drop = Anime.vif(t / 4);
                WeaponMeshes.spirit(WeaponMeshes.SPIRITS + Esprit.POING, new Matrix4f(frame).translate(0, 6 - 4.4f * drop, 0).rotateX(Mth.HALF_PI).scale(1.8f), rgb, 0.9f * left);
                b.ground(Light.SHOCK, 0, 0.06f, 0, 2.6f * drop, rgb, left, 2);
            }
            case SABRE, FAN, SCYTHE -> {                                          // cuts out of nowhere, each its own way
                for (int i = 0; i < 4; i++) {
                    float seen = Mth.clamp((t - 1.5f * i) / 1.5f, 0, 1) * Math.max(0, 1 - (t - 1.5f * i) / 11);
                    float turn = lean + 2.1f * i;
                    float tilt = Modele.alea(i + (int) (10 * lean), -0.9f, 0.9f);
                    Vector3f way = v(Mth.cos(turn) * Mth.cos(tilt), Mth.sin(tilt), Mth.sin(turn) * Mth.cos(tilt)).mul(2.2f);
                    b.line(Light.CUT, v(0, middle, 0).sub(way), v(0, middle, 0).add(way), 0.20f, i % 2 == 0 ? rgb : 0xFFF0E8, seen, i);
                }
                b.facing(Light.STAR, v(0, middle, 0), 1.0f, lean, rgb, 0.6f * left, 3);
            }
            default -> b.oval(Light.EYE, v(0, target.getBbHeight() + 0.7f, 0), 0.8f, 0.8f * Mth.sin(Mth.PI * Math.min(1, t / TICKS)) + 0.02f, 0, rgb, left, 1);
        }
        b.paint();
    }
}
