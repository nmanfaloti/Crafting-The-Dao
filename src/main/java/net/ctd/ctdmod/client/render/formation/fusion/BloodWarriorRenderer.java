package net.ctd.ctdmod.client.render.formation.fusion;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.fusion.BloodWarrior;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.Optional;

/** Draws a warrior as the enemy it was, dark red, with veins over it and a sabre. */
public final class BloodWarriorRenderer extends EntityRenderer<BloodWarrior> {
    private static final ResourceLocation VEINS =
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/entity/formation/army_skin.png");
    private static final RenderType COVER = RenderType.entityTranslucent(VEINS);
    private static final RenderType BLADE = SceneCanvas.glow("army_blade");
    private static final int DYE = 0xFFFF6068;
    private static final float BLADE_LENGTH = 1.35f;
    /** Turn of the sabre in a hit, in degrees. */
    private static final float BLADE_SWING = 1.6f;
    private static final float SHADOW = 0.8f;

    private final Map<BloodWarrior, Optional<Likeness>> bodies = new MapMaker().weakKeys().makeMap();

    public BloodWarriorRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BloodWarrior warrior, float yaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light) {
        float risen = warrior.risen(partialTick);
        bodies.computeIfAbsent(warrior, one -> Likeness.of((ClientLevel) one.level(), one.look())).ifPresent(body -> {
            body.turn(warrior.getPosition(partialTick), Mth.rotLerp(partialTick, warrior.yBodyRotO, warrior.yBodyRot),
                    Mth.rotLerp(partialTick, warrior.yHeadRotO, warrior.yHeadRot), warrior.getViewXRot(partialTick),
                    warrior.tickCount);
            body.walk(warrior.walkAnimation.position(partialTick),
                    Math.min(1, warrior.walkAnimation.speed(partialTick)), partialTick);
            body.hit(warrior.getAttackAnim(partialTick));
            draw(body, poseStack, new DyedBuffers(buffers, DYE), light, risen, partialTick);
            draw(body, poseStack, DyedBuffers.covered(buffers, COVER), LightTexture.FULL_BRIGHT, risen, partialTick);
        });
        drawBlade(warrior, partialTick, poseStack, buffers, risen);
        super.render(warrior, yaw, partialTick, poseStack, buffers, light);
    }

    private static void draw(Likeness body, PoseStack poseStack, MultiBufferSource buffers, int light, float risen,
            float partialTick) {
        if (risen < 1) {
            body.drawRising(poseStack, buffers, light, risen);
        } else {
            body.draw(poseStack, buffers, light, partialTick);
        }
    }

    /** It floats on its right side, and goes forwards when it hits. */
    private static void drawBlade(BloodWarrior warrior, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, float risen) {
        SceneCanvas canvas = SceneCanvas.around(warrior, partialTick, poseStack, buffers);
        float body = Mth.rotLerp(partialTick, warrior.yBodyRotO, warrior.yBodyRot) * Mth.DEG_TO_RAD;
        float swing = Mth.sin(warrior.getAttackAnim(partialTick) * Mth.PI) * BLADE_SWING;
        float side = warrior.getBbWidth() / 2 + 0.25f;
        float ahead = warrior.getBbWidth() / 2 + 0.3f * swing;
        float size = BLADE_LENGTH * Mth.clamp(warrior.getBbHeight() / 1.95f, 0.5f, 2);
        float bottom = warrior.getBbHeight() * 0.35f - swing * 0.15f;
        canvas.standing(BLADE, -side * Mth.cos(body) - ahead * Mth.sin(body),
                -side * Mth.sin(body) + ahead * Mth.cos(body), bottom, bottom + size, size / 3, SceneCanvas.WHITE,
                risen);
    }

    @Override
    protected float getShadowRadius(BloodWarrior warrior) {
        return warrior.getBbWidth() * SHADOW * warrior.risen(0);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodWarrior warrior) {
        return VEINS;
    }
}
