package net.ctd.ctdmod.client.render.formation.rift;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Shows where a secret room ends: a line of light around its floor, and a veil of grains on its walls. */
final class RoomEdges {
    private static final String VEIL = "grain_veil";
    /** The width of a wall one picture covers, in blocks. */
    private static final float VEIL_WIDTH = 9;
    /** How high its light goes, in blocks. */
    private static final double VEIL_HEIGHT = 5;
    private static final float VEIL_ALPHA = 0.55f;
    private static final int LINE_COLOR = 0xFFFFDE96;
    private static final int GLOW_COLOR = 0x60FFDE96;
    private static final double LINE_WIDTH = 0.1;
    private static final double GLOW_WIDTH = 0.4;
    /** Away from the walls, or both would be at the same place as the gate. */
    private static final double INSET = 0.02;
    /** Longer than any room. */
    private static final int MAX_LENGTH = 64;

    private RoomEdges() {
    }

    /**
     * @param exit the gate of the room, with its front inside
     * @param eye  where it is seen from, in the room
     */
    static void draw(BlockGetter level, RiftPlane exit, Vec3 eye, Matrix4f modelView) {
        BlockPos start = BlockPos.containing(exit.at(0.5, 0, 0.5));
        Direction ahead = exit.facing();
        double depth = distanceToWall(level, start, ahead);
        double side = distanceToWall(level, start, ahead.getClockWise()) - 0.5;
        double height = distanceToWall(level, start, Direction.UP);
        if (depth >= MAX_LENGTH || side >= MAX_LENGTH || height >= MAX_LENGTH) {
            return; // Not here yet
        }
        double[][] corners = {{INSET, -side + INSET}, {INSET, side - INSET}, {depth - INSET, side - INSET},
                {depth - INSET, -side + INSET}};
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        drawVeil(exit, eye, modelView, corners, Math.min(height, VEIL_HEIGHT));
        drawLines(exit, eye, modelView, corners);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static int distanceToWall(BlockGetter level, BlockPos start, Direction way) {
        BlockPos.MutableBlockPos pos = start.mutable();
        int length = 0;
        while (length < MAX_LENGTH && !level.getBlockState(pos).is(Blocks.BARRIER)) {
            pos.move(way);
            length++;
        }
        return length;
    }

    private static void drawVeil(RiftPlane exit, Vec3 eye, Matrix4f modelView, double[][] corners, double height) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        SmoothTexture.use(VEIL);
        RenderSystem.setShaderColor(1, 1, 1, VEIL_ALPHA);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_TEX);
        for (int i = 0; i < corners.length; i++) {
            double[] from = corners[i];
            double[] to = corners[(i + 1) % corners.length];
            double length = Math.abs(to[0] - from[0]) + Math.abs(to[1] - from[1]);
            float pictures = Math.max(1, Math.round(length / VEIL_WIDTH));
            buffer.addVertex(exit.at(from[0], from[1], 0).subtract(eye).toVector3f()).setUv(0, 1);
            buffer.addVertex(exit.at(to[0], to[1], 0).subtract(eye).toVector3f()).setUv(pictures, 1);
            buffer.addVertex(exit.at(to[0], to[1], height).subtract(eye).toVector3f()).setUv(pictures, 0);
            buffer.addVertex(exit.at(from[0], from[1], height).subtract(eye).toVector3f()).setUv(0, 0);
        }
        RiftRenderer.drawWith(modelView, buffer);
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static void drawLines(RiftPlane exit, Vec3 eye, Matrix4f modelView, double[][] corners) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < corners.length; i++) {
            double[] from = corners[i];
            double[] to = corners[(i + 1) % corners.length];
            addLine(buffer, exit, eye, from, to, GLOW_WIDTH, GLOW_COLOR);
            addLine(buffer, exit, eye, from, to, LINE_WIDTH, LINE_COLOR);
        }
        RiftRenderer.drawWith(modelView, buffer);
    }

    /** Lies on the floor, and fades towards the inside of the room. */
    private static void addLine(BufferBuilder buffer, RiftPlane exit, Vec3 eye, double[] from, double[] to,
            double width, int color) {
        double length = Math.abs(to[0] - from[0]) + Math.abs(to[1] - from[1]);
        double inAhead = -(to[1] - from[1]) / length * -width;
        double inAside = (to[0] - from[0]) / length * -width;
        double[][] strip = {from, to, {to[0] + inAhead, to[1] + inAside}, {from[0] + inAhead, from[1] + inAside}};
        for (int i = 0; i < strip.length; i++) {
            buffer.addVertex(exit.at(strip[i][0], strip[i][1], INSET).subtract(eye).toVector3f())
                    .setColor(i < 2 ? color : FastColor.ARGB32.color(0, color));
        }
    }
}
