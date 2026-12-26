package net.ctd.ctdmod.client.forge.weapon;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.anim.FirstPersonBow;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The point of an arrow shines as the string goes further: once for each stage of a great shot, a little more each time. */
final class ArrowGlint implements WorldEffect {
    private static final float LENGTH = 7;
    /** Before the grip, in blocks. */
    private static final float POINT = 0.32f;
    private static final float SIZE = 0.42f;

    private final LivingEntity body;
    private final float size;
    private final int rgb;
    private int age;

    ArrowGlint(LivingEntity body, float size) {
        this.body = body;
        this.size = size;
        rgb = ArrowFlight.light(body);
        WorldEffects.sound(center(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 0.7f + 0.45f * size);
        WorldEffects.sound(center(), SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 0.5f, 0.6f + 0.3f * size);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH || body.isRemoved();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        Vector3f at = place(fx, partialTick);
        if (at == null) {
            return;
        }
        float time = Math.min(1, (age + partialTick) / LENGTH);
        float strength = Math.min(1, time * 8) * (1 - time) * (1 - time);
        LightBrush light = new LightBrush(new Matrix4f());
        light.facing(LightBrush.Light.STAR, at, SIZE * size * (0.6f + 0.4f * time), 0.35f * time, rgb, strength, 3);
        Vector3f right = new Vector3f(at).cross(0, 1, 0).normalize(SIZE * size * (0.9f + 0.8f * time));
        light.line(LightBrush.Light.CUT, new Vector3f(at).sub(right), new Vector3f(at).add(right), 0.03f * size, rgb, strength, 2);
        light.paint();
    }

    @Nullable
    private Vector3f place(FxBrush fx, float partialTick) {
        Minecraft game = Minecraft.getInstance();
        if (body == game.getCameraEntity() && game.options.getCameraType().isFirstPerson()) {
            return FirstPersonBow.point().rotate(game.gameRenderer.getMainCamera().rotation());
        }
        BodyPose pose = CombatAnimator.shown(body);
        return pose == null ? null : BladeTrail.body(body, fx.camera(), partialTick).mul(pose.weapon(false)).transformPosition(new Vector3f(POINT, 0, 0));
    }

    @Override
    public Vec3 center() {
        return body.getEyePosition();
    }

    @Override
    public double reach() {
        return 40;
    }
}
