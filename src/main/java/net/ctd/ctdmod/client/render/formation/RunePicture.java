package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.blockentity.formation.AnimatedRune;
import net.ctd.ctdmod.blockentity.formation.RuneAnimation;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Look of a rune: ink on the ground, or light while its formation runs.
 *
 * @param sign   the picture of the light
 * @param radius of the picture, in blocks
 */
record RunePicture(RenderType ink, RenderType lit, ResourceLocation sign, float radius) {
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
                FormationRenderTypes.glow(FormationVertices.formationTexture(name.withSuffix("_lit"))),
                FormationVertices.formationTexture(name.withSuffix("_lit")), radius);
    }

    <T extends BlockEntity & AnimatedRune> void draw(PoseStack poseStack, MultiBufferSource buffers, T rune,
            float partialTick, int light) {
        if (HiddenPartsView.isHidden(rune)) {
            return;
        }
        RuneAnimation animation = rune.animation();
        boolean glowing = animation.isGlowing() && !AttackBlink.isOut(rune);
        FormationVertices.addDisc(buffers.getBuffer(glowing ? lit : ink), poseStack.last(), radius,
                animation.drawn(partialTick), 1, glowing ? LightTexture.FULL_BRIGHT : light);
    }

    /** Draws the light of a rune that is not there. */
    void drawGhost(PoseStack poseStack, MultiBufferSource buffers, float alpha) {
        FormationVertices.addDisc(buffers.getBuffer(lit), poseStack.last(), radius, 1, alpha, LightTexture.FULL_BRIGHT);
    }
}
