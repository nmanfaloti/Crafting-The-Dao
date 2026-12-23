package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.formation.RuneAnimation;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/**
 * Look of a rune: ink on the ground, or light while its formation runs.
 *
 * @param radius of the picture, in blocks
 */
record RunePicture(RenderType ink, RenderType lit, float radius) {
    /** Height over the floor, in blocks, so that the pictures do not mix with it. */
    static final float HEIGHT = 0.02f;

    /** @param name start of the names of the two textures */
    static RunePicture of(String name, float radius) {
        return new RunePicture(
                RenderType.entityTranslucent(FormationVertices.texture("entity/formation/" + name + "_ink")),
                FormationRenderTypes.glow(FormationVertices.texture("entity/formation/" + name + "_lit")), radius);
    }

    void draw(PoseStack poseStack, MultiBufferSource buffers, RuneAnimation animation, float partialTick, int light) {
        boolean glowing = animation.isGlowing(partialTick);
        FormationVertices.addDisc(buffers.getBuffer(glowing ? lit : ink), poseStack.last(), radius,
                animation.drawn(partialTick), 1, glowing ? LightTexture.FULL_BRIGHT : light);
    }
}
