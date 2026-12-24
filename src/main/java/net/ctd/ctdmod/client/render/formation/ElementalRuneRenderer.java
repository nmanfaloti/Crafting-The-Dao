package net.ctd.ctdmod.client.render.formation;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.formation.ElementalRuneEntity;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.AABB;

/** Draws a rune added to a formation. */
public class ElementalRuneRenderer implements BlockEntityRenderer<ElementalRuneEntity> {
    private static final float RADIUS = 0.8f;
    private static final Map<ResourceKey<FormationRune>, RunePicture> PICTURES = new HashMap<>();

    public ElementalRuneRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ElementalRuneEntity rune, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight, int packedOverlay) {
        if (rune.rune() == null) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.5, RunePicture.HEIGHT, 0.5);
        PICTURES.computeIfAbsent(rune.rune(), key -> RunePicture.of(key.location().withPrefix("rune_"), RADIUS))
                .draw(poseStack, buffers, rune.animation(), partialTick, packedLight);
        poseStack.popPose();
    }

    /** The halo goes a little out of the block. */
    @Override
    public AABB getRenderBoundingBox(ElementalRuneEntity rune) {
        return new AABB(rune.getBlockPos()).inflate(RADIUS, 0, RADIUS);
    }
}
