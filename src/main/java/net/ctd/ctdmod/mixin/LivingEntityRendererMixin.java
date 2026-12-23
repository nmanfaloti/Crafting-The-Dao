package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.client.vfx.PerceeClient;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rend un joueur en transition de royaume : corps translucide, et pas d'ombre s'il est caché ou affiché ailleurs. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {

    @Unique
    private static final String CTDMOD$RENDER = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    /** Opacité de l'entité en cours de rendu. */
    @Unique
    private float ctdmod$opacite = 1;

    @Inject(method = "getShadowRadius(Lnet/minecraft/world/entity/LivingEntity;)F", at = @At("HEAD"), cancellable = true)
    private void ctdmod$ombre(LivingEntity entity, CallbackInfoReturnable<Float> cir) {
        if (PerceeClient.sansOmbre(entity)) {
            cir.setReturnValue(0F);
        }
    }

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void ctdmod$rendu(LivingEntity entity, boolean visible, boolean translucide, boolean brillant, CallbackInfoReturnable<RenderType> cir) {
        ctdmod$opacite = visible ? PerceeClient.opacite(entity) : 1;
        if (ctdmod$opacite < 1) {
            @SuppressWarnings("unchecked")
            LivingEntityRenderer<LivingEntity, ?> moi = (LivingEntityRenderer<LivingEntity, ?>) (Object) this;
            cir.setReturnValue(RenderType.entityTranslucent(moi.getTextureLocation(entity)));
        }
    }

    @ModifyArg(method = CTDMOD$RENDER, index = 4, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private int ctdmod$couleur(int couleur) {
        return ctdmod$opacite < 1 ? FastColor.ARGB32.color(Math.round(255 * ctdmod$opacite), couleur) : couleur;
    }

    /** Un corps translucide ne porte ni armure ni objet visibles : ils resteraient opaques. */
    @Redirect(method = CTDMOD$RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSpectator()Z"))
    private boolean ctdmod$sansCouches(LivingEntity entity) {
        return entity.isSpectator() || ctdmod$opacite < 1;
    }
}
