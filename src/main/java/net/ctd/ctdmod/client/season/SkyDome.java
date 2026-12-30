package net.ctd.ctdmod.client.season;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.ctd.ctdmod.client.vfx.Aura;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/** A box round the eye on which a shader paints a sky over the usual one, once that one is drawn. */
public final class SkyDome {
    private static final float SKY = 10;

    private SkyDome() {
    }

    /** @param under what becomes of the sky that is already there; the colours of the shader are added to it */
    public static void draw(Matrix4f camera, ShaderInstance shader, GlStateManager.DestFactor under) {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, under);
        RenderSystem.disableCull();
        // The game has not turned the world to the camera yet
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.mul(camera);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, Aura.NOISE);
        BufferBuilder box = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int corner = 0; corner < 4; corner++) {
                    float a = corner == 1 || corner == 2 ? SKY : -SKY;
                    float b = corner >= 2 ? SKY : -SKY;
                    float c = side * SKY;
                    box.addVertex(axis == 0 ? c : a, axis == 1 ? c : axis == 0 ? a : b, axis == 2 ? c : b);
                }
            }
        }
        BufferUploader.drawWithShader(box.buildOrThrow());
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
