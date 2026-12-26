package net.ctd.ctdmod.client.render.formation.rift;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The round frame of the gate of a secret room: its two halves have the colours of the two formations, and grains of
 * sand turn around it.
 *
 * @param isMirrored whether the half of the Storage formation is on the right of the front
 */
record GateFrame(boolean isMirrored) implements RiftLook.RiftFrame {
    /** Of the pictures, in blocks. */
    static final float HALF_SIZE = 2.9f;
    /** Height of the middle of the gate. */
    static final float MIDDLE = 1.62f;
    private static final String RING = "grain_gate";
    private static final String SAYING = "grain_saying";
    private static final String SAND = "grain_sand";
    /** In front of the opening. */
    private static final double LIFT = 0.03;
    private static final float SAND_TURN_MILLIS = 90_000;
    private static final float SECOND_SAND = 0.8f;

    @Override
    public void draw(ClientRift rift, Vec3 camera, Matrix4f modelView) {
        boolean isBehind = rift.plane().ahead(camera) < 0;
        float turn = Util.getMillis() % (long) SAND_TURN_MILLIS / SAND_TURN_MILLIS * Mth.TWO_PI;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        // Read from left to right on both sides, but each colour stays on the side of its formation
        drawPicture(SAND, rift, camera, modelView, isBehind, 0, 1);
        drawPicture(SAND, rift, camera, modelView, isBehind, turn, SECOND_SAND);
        drawPicture(RING, rift, camera, modelView, isMirrored, 0, 1);
        drawPicture(SAYING, rift, camera, modelView, isBehind, 0, 1);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void drawPicture(String texture, ClientRift rift, Vec3 camera, Matrix4f modelView,
            boolean isFlipped, float turn, float alpha) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        SmoothTexture.use(texture);
        RenderSystem.setShaderColor(1, 1, 1, alpha * rift.opening());
        RiftPlane plane = rift.plane();
        double ahead = plane.ahead(camera) < 0 ? -LIFT : LIFT;
        float size = HALF_SIZE * rift.opening();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_TEX);
        for (int corner = 0; corner < 4; corner++) {
            float aside = corner == 0 || corner == 3 ? -1 : 1;
            float up = corner < 2 ? -1 : 1;
            float x = aside * Mth.cos(turn) - up * Mth.sin(turn);
            float y = aside * Mth.sin(turn) + up * Mth.cos(turn);
            buffer.addVertex(plane.at(ahead, x * size, MIDDLE + y * size).subtract(camera).toVector3f())
                    .setUv((isFlipped ? 1 - aside : 1 + aside) / 2, (1 - up) / 2);
        }
        RiftRenderer.drawWith(modelView, buffer);
    }
}
