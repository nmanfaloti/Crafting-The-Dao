package net.ctd.ctdmod.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Client-side rendering of a block entity while it crafts. A recipe refers to one by id
 * (e.g. {@code "animation": "ctdmod:spiral"}), see {@link CraftingAnimations}.
 *
 * @param <T> the block entity it animates
 */
@FunctionalInterface
public interface CraftingAnimation<T extends BlockEntity> {
    void render(T blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource,
            int packedLight, int packedOverlay);
}
