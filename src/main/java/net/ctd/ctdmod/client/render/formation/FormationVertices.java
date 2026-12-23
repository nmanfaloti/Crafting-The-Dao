package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Drawing shared by the renderers of the formation blocks. Positions are in pixels of a block model. */
final class FormationVertices {
    static final float PIXEL = 1 / 16f;

    private FormationVertices() {}

    /** Both sides of a texture, without its transparent pixels. */
    static RenderType renderType(String texture) {
        return RenderType.entityCutoutNoCull(
                ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/" + texture + ".png"));
    }

    /** The normal always points up, so that only {@code shade} darkens the texture. */
    static void add(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
            float shade, int light) {
        buffer.addVertex(pose, x, y, z)
                .setColor(shade, shade, shade, 1f)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0, 1, 0);
    }
}
