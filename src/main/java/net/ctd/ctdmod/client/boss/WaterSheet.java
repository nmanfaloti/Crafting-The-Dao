package net.ctd.ctdmod.client.boss;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.client.vfx.Aura;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;

/** A flat sheet as good as endless, painted by a shader, for the worlds whose ground is a water that only the clients know. */
final class WaterSheet {
    /** How far it goes, in blocks. */
    private static final float SHEET = 400;

    private WaterSheet() {
    }

    /** Before anyone who stands on it. @param y from the eye, in blocks */
    static void lay(RenderLevelStageEvent event, ShaderInstance shader, float y) {
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, Aura.NOISE);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        BufferBuilder flat = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        flat.addVertex(-SHEET, y, -SHEET);
        flat.addVertex(-SHEET, y, SHEET);
        flat.addVertex(SHEET, y, SHEET);
        flat.addVertex(SHEET, y, -SHEET);
        // the game has not turned the world to the camera at this stage
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        BufferUploader.drawWithShader(flat.buildOrThrow());
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableCull();
    }
}
