package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.blockentity.formation.RuneAnimation;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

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
        return of(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name), radius);
    }

    /** The same, also for a rune of another mod. */
    static RunePicture of(ResourceLocation name, float radius) {
        return new RunePicture(
                RenderType.entityTranslucent(FormationVertices.formationTexture(name.withSuffix("_ink"))),
                FormationRenderTypes.glow(FormationVertices.formationTexture(name.withSuffix("_lit"))), radius);
    }

    void draw(PoseStack poseStack, MultiBufferSource buffers, RuneAnimation animation, float partialTick, int light) {
        boolean glowing = animation.isGlowing();
        FormationVertices.addDisc(buffers.getBuffer(glowing ? lit : ink), poseStack.last(), radius,
                animation.drawn(partialTick), 1, glowing ? LightTexture.FULL_BRIGHT : light);
    }
}
