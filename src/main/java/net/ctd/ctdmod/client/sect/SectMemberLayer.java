package net.ctd.ctdmod.client.sect;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** The hair and the whole outfit of a member of a sect, or of one who found armour. */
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
        one.outfit().ifPresent(outfit -> OutfitModel.of(outfit).ifPresent(model -> {
            ResourceLocation texture = OutfitItem.texture(outfit);
            RenderType type = RenderType.entityCutoutNoCull(texture);
            OutfitPose pose = OutfitPose.of(one, getParentModel());
            int overlay = LivingEntityRenderer.getOverlayCoords(one, 0);
            if (model.person() != null) {
                model.person().draw(stack, buffers, type, texture, pose, light, overlay);
            }
            model.pieces().forEach(piece -> piece.draw(stack, buffers, type, texture, pose, light, overlay));
            model.pieces().forEach(piece -> piece.drawInked(stack, buffers, texture, pose, light, overlay));
        }));
    }
}
