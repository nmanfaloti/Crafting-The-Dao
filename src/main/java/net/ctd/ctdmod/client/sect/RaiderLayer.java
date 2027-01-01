package net.ctd.ctdmod.client.sect;

import java.util.Optional;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.event.raid.Raider;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** The clothes and the head of those who attack a village, unless they dress as their path tells. */
public final class RaiderLayer extends RenderLayer<WanderingCultivator, PlayerModel<WanderingCultivator>> {
    public RaiderLayer(RenderLayerParent<WanderingCultivator, PlayerModel<WanderingCultivator>> parent) {
        super(parent);
    }

    private static Optional<Raider.Look> look(WanderingCultivator one) {
        return one.getExistingData(CTDAttachments.RAIDER).flatMap(Raider::look);
    }

    /** The bare body under them. */
    public static Optional<ResourceLocation> skin(WanderingCultivator one) {
        return look(one).map(Raider.Look::head).map(SectMemberLayer::skin);
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, WanderingCultivator one, float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw,
            float headPitch) {
        if (!one.isInvisible()) {
            look(one).ifPresent(look -> Wardrobe.draw(stack, buffers, light, LivingEntityRenderer.getOverlayCoords(one, 0), OutfitPose.of(one, getParentModel()), look.clothes(), look.head()));
        }
    }
}
