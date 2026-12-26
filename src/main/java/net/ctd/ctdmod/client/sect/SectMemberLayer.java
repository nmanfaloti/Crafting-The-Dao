package net.ctd.ctdmod.client.sect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** The hair and the whole outfit of a member of a sect. */
public final class SectMemberLayer extends RenderLayer<WanderingCultivator, PlayerModel<WanderingCultivator>> {
    public SectMemberLayer(RenderLayerParent<WanderingCultivator, PlayerModel<WanderingCultivator>> parent) {
        super(parent);
    }

    /** The bare body that goes with an outfit. */
    public static ResourceLocation skin(ResourceLocation outfit) {
        return outfit.withPath(path -> "textures/entity/outfit/" + path + "_skin.png");
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, WanderingCultivator one, float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw,
            float headPitch) {
        if (one.isInvisible()) {
            return;
        }
        one.member().flatMap(place -> place.rules(one.registryAccess())).map(Sect.Member::outfit).ifPresent(outfit -> OutfitModel.of(outfit).ifPresent(model -> {
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(OutfitItem.texture(outfit)));
            OutfitPose pose = OutfitPose.of(one, getParentModel());
            int overlay = LivingEntityRenderer.getOverlayCoords(one, 0);
            if (model.person() != null) {
                model.person().draw(stack, out, pose, light, overlay, -1);
            }
            model.pieces().forEach(piece -> piece.draw(stack, out, pose, light, overlay, -1));
        }));
    }
}
