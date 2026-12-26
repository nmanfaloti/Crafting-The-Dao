package net.ctd.ctdmod.client.combat.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.LivingEntity;

/** The body of someone who fights, all in one colour, in any pose and anywhere: it does not matter whether they are drawn themself. */
public final class Silhouette {
    private static final BentLimbs WIDE = new BentLimbs(false);
    private static final BentLimbs SLIM = new BentLimbs(true);

    private Silhouette() {
    }

    public static boolean isSlim(LivingEntity body) {
        return body instanceof AbstractClientPlayer player && player.getSkin().model() == PlayerSkin.Model.SLIM;
    }

    /** From the frame of the model of the body. @param argb its colour, that darkens its skin, and how much of it is seen */
    public static void draw(LivingEntity body, BodyPose pose, PoseStack stack, MultiBufferSource buffers, int argb) {
        EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body);
        if (!(renderer instanceof LivingEntityRenderer<?, ?> living) || !(living.getModel() instanceof PlayerModel<?> model)) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(renderer.getTextureLocation(body)));
        CombatBodyLayer.reset(model);
        pose.apply(model);
        CombatBodyLayer.dress(model);
        model.head.render(stack, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, argb);
        model.body.render(stack, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, argb);
        (isSlim(body) ? SLIM : WIDE).skin(model, pose, stack, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, argb);
        CombatBodyLayer.reset(model);
    }
}
