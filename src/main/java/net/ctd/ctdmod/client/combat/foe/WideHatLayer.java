package net.ctd.ctdmod.client.combat.foe;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.foe.path.CultivatorPath;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** The wide pointed hat of those whose path has one, unless they wear armour. */
final class WideHatLayer extends RenderLayer<WanderingCultivator, PlayerModel<WanderingCultivator>> {
    private static final int SHEET = 64;

    private final ModelPart hat = shape();

    WideHatLayer(RenderLayerParent<WanderingCultivator, PlayerModel<WanderingCultivator>> parent) {
        super(parent);
    }

    /** Four steps, each narrower than the one below. */
    private static ModelPart shape() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8, -7.2f, -8, 16, 1, 16)
                .texOffs(0, 17).addBox(-6, -9.2f, -6, 12, 2, 12)
                .texOffs(0, 31).addBox(-4, -10.7f, -4, 8, 2, 8)
                .texOffs(32, 31).addBox(-2, -12.2f, -2, 4, 2, 4), PartPose.ZERO);
        return LayerDefinition.create(mesh, SHEET, SHEET).bakeRoot();
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, WanderingCultivator one, float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw,
            float headPitch) {
        if (one.isInvisible() || one.outfit().isPresent()) {
            return;
        }
        one.path().flatMap(CultivatorPath::hat).ifPresent(texture -> {
            stack.pushPose();
            getParentModel().head.translateAndRotate(stack);
            hat.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, LivingEntityRenderer.getOverlayCoords(one, 0));
            stack.popPose();
        });
    }
}
