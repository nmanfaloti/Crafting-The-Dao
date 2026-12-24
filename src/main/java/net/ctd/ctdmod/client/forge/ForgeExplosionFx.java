package net.ctd.ctdmod.client.forge;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.forge.ForgeFxPayload;
import net.ctd.ctdmod.forge.ForgingGame;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Water and Fire fight in the metal: it turns blue, steam rises, then everything bursts and the hammer is thrown away. */
final class ForgeExplosionFx implements WorldEffect {
    private static final int STEAM = 0xC8D8E4;
    private static final int LENGTH = 85;
    private static final int FUSE = ForgingGame.FUSE;
    private static final int FLIGHT = 34;
    private static final double GRAVITY = 0.035;

    private final Vec3 metal;
    private final Vec3 ground;
    private final List<Vec3> pieces = StrikeFx.sparks(26, 0.3, 0.42);
    private int age;

    ForgeExplosionFx(ForgeFxPayload what) {
        this.ground = Vec3.atBottomCenterOf(what.pos());
        this.metal = ground.add(0, 0.95, 0);
    }

    @Override
    public void tick() {
        age++;
        if (age == 1) {
            WorldEffects.sound(metal, SoundEvents.BEACON_DEACTIVATE, 1.5f, 1.6f);
            WorldEffects.sound(metal, SoundEvents.LAVA_EXTINGUISH, 1.2f, 0.7f);
        } else if (age == FUSE) {
            WorldEffects.sound(metal, SoundEvents.DRAGON_FIREBALL_EXPLODE, 2, 0.9f);
            WorldEffects.sound(metal, SoundEvents.ANVIL_DESTROY, 1, 0.7f);
        }
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH;
    }

    @Override
    public Vec3 center() {
        return metal;
    }

    @Override
    public double reach() {
        return ForgeFxPayload.RADIUS;
    }

    @Override
    public float shake(float partialTick) {
        float time = age + partialTick;
        return time < FUSE ? 0.25f * time / FUSE : StrikeFx.hit(time, FUSE, 22);
    }

    @Override
    public float flash(float partialTick) {
        return 0.3f * StrikeFx.hit(age + partialTick, FUSE, 7);
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float time = age + partialTick;
        if (time < FUSE) {
            gather(brush, time / FUSE);
        } else {
            blast(brush, time - FUSE);
        }
    }

    private void gather(FxBrush brush, float t) {
        int color = SpiritAnvilRenderer.mix(t, SpiritAnvilRenderer.HOT, SpiritAnvilRenderer.MAD);
        brush.facing(Effect.GLOW, metal, 0.8f + 1.2f * t, color, 0.4f + 0.6f * t, 1);
        brush.facing(Effect.WAVE, metal, 3.4f * (1 - t) + 0.2f, SpiritAnvilRenderer.MAD, t, 2);
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 + t;
            brush.facing(Effect.MIST, metal.add(Math.cos(angle) * 0.45, 0.2 + 1.1 * t * (0.6 + 0.1 * i), Math.sin(angle) * 0.45),
                    0.35f + 0.5f * t, STEAM, 0.7f * t, 3 + i);
        }
        for (int i = 0; i < 12; i++) {                                       // the Qi rushes in, blue and orange
            double angle = i * 2.4;
            double height = 1.6 * Math.sin(i * 1.7);
            List<Vec3> path = new ArrayList<>(8);
            for (int k = 0; k < 8; k++) {
                double u = Math.max(0, t - 0.4 + 0.4 * k / 7);
                double far = 3.2 * (1 - u);
                path.add(metal.add(Math.cos(angle + 1.4 * u) * far, height * (1 - u), Math.sin(angle + 1.4 * u) * far));
            }
            brush.ribbon(Effect.RIBBON, path, along -> 0.04f + 0.06f * along, i % 2 == 0 ? SpiritAnvilRenderer.MAD : SpiritAnvilRenderer.HOT,
                    along -> along * t, i);
        }
    }

    private void blast(FxBrush brush, float time) {
        float fire = StrikeFx.hit(time, 0, 18);
        float wave = StrikeFx.hit(time, 0, 26);
        float cold = StrikeFx.hit(time, 4, 30);
        brush.facing(Effect.FIREBALL, metal, 0.7f + 1.8f * (1 - fire), SpiritAnvilRenderer.HOT, fire, 20);
        brush.facing(Effect.GLOW, metal, 5, SpiritAnvilRenderer.HOT, fire, 21);
        brush.facing(Effect.RAYS, metal, 4.5f, 0xFFC87A, fire, 22);
        brush.flat(Effect.WAVE, ground.add(0, 0.08, 0), 1 + 8 * (1 - wave), SpiritAnvilRenderer.HOT, wave, 23);
        brush.flat(Effect.WAVE, ground.add(0, 0.1, 0), 0.6f + 7 * (1 - cold), SpiritAnvilRenderer.MAD, cold, 24);
        brush.facing(Effect.WAVE, metal, 0.5f + 4 * (1 - wave), 0xD8F0FF, wave, 25);
        float steam = Math.min(1, time / 8) * Math.clamp((LENGTH - FUSE - time) / 35, 0f, 1f);
        for (int i = 0; i < 9; i++) {
            double angle = i * 2.4;
            double out = 0.4 + 0.03 * time * (0.6 + 0.1 * (i % 5));
            brush.facing(Effect.MIST, metal.add(Math.cos(angle) * out, 0.2 + 0.032 * time * (0.6 + 0.1 * (i % 7)), Math.sin(angle) * out),
                    0.9f + 0.018f * time, STEAM, 0.75f * steam, 26 + i);
        }
        for (int i = 0; i < pieces.size(); i++) {
            StrikeFx.drawSpark(brush, metal, pieces.get(i), time, 26 + i % 12, 0.07f, i % 3 == 0 ? SpiritAnvilRenderer.MAD : SpiritAnvilRenderer.HOT, 40 + i);
        }
        if (time < FLIGHT) {
            drawHammer(brush, time);
        }
    }

    private void drawHammer(FxBrush brush, float time) {
        Vec3 away = pieces.getFirst().normalize();
        Vector3f at = brush.local(metal.add(away.x * 0.12 * time, 0.42 * time - GRAVITY * time * time / 2, away.z * 0.12 * time));
        PoseStack pose = brush.pose();
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(time * 11));
        pose.mulPose(Axis.XP.rotationDegrees(time * 23));
        pose.translate(0, -0.6, 0);
        Meshes.render(SpiritAnvilRenderer.HAMMER, false, pose, brush.buffers(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
