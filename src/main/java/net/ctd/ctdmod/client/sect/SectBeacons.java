package net.ctd.ctdmod.client.sect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.sect.SectPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Dessine le bicon bleu du centre d'origine, le bicon doré du centre dynamique et le cercle du coeur de la secte. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class SectBeacons {
    private static final int BLUE = 0xFF2F7BFF, GOLD = 0xFFFFC23D, HEIGHT = 384;
    private static SectPayload target;
    private static double x, z, radius;
    private static final double[] ring = new double[SectPayload.POINTS];
    private static long last;

    private SectBeacons() {}

    public static void receive(SectPayload payload) {
        if (payload.ring().length == 0) { target = null; return; }
        if (target == null || !target.origin().equals(payload.origin())) {
            x = payload.x(); z = payload.z(); radius = payload.radius();
            for (int i = 0; i < ring.length; i++) ring[i] = payload.ring()[i];
        }
        target = payload;
    }

    @SubscribeEvent
    static void leave(ClientPlayerNetworkEvent.LoggingOut event) { target = null; }

    @SubscribeEvent
    static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || target == null || minecraft.level == null) return;
        long now = System.nanoTime();
        double k = 1 - Math.exp(-Math.min(.25, (now - last) / 1e9) * 2.5);      // le centre glisse au lieu de sauter
        last = now;
        x += (target.x() - x) * k; z += (target.z() - z) * k; radius += (target.radius() - radius) * k;
        for (int i = 0; i < ring.length; i++) ring[i] += (target.ring()[i] - ring[i]) * k;

        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long time = minecraft.level.getGameTime();
        int low = minecraft.level.getMinBuildHeight();
        beam(pose, buffers, camera, target.origin().getX(), target.origin().getZ(), low, partial, time, BLUE, .35f);
        if (radius > .5) {
            beam(pose, buffers, camera, x - .5, z - .5, low, partial, time, GOLD, .5f);
            circle(pose, buffers, camera);
        }
        buffers.endBatch();
    }

    private static void beam(PoseStack pose, MultiBufferSource buffers, Vec3 camera, double bx, double bz, int low, float partial, long time, int color, float size) {
        pose.pushPose();
        pose.translate(bx - camera.x, low - camera.y, bz - camera.z);
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partial, 1, time, 0, HEIGHT * 2, color, size, size * 1.4f);
        pose.popPose();
    }

    /** Un rideau doré qui suit le sol : plein en bas, transparent en haut. */
    private static void circle(PoseStack pose, MultiBufferSource buffers, Vec3 camera) {
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f m = pose.last().pose();
        int n = ring.length;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double a = i * Math.PI * 2 / n, b = j * Math.PI * 2 / n;
            float x0 = (float) (x + Math.cos(a) * radius - camera.x), z0 = (float) (z + Math.sin(a) * radius - camera.z), y0 = (float) (ring[i] + 1.05 - camera.y);
            float x1 = (float) (x + Math.cos(b) * radius - camera.x), z1 = (float) (z + Math.sin(b) * radius - camera.z), y1 = (float) (ring[j] + 1.05 - camera.y);
            quad(out, m, x0, y0, z0, x1, y1, z1, 1, 0xF0FFC23D, 0xB0FFC23D);
            quad(out, m, x0, y0 + 1, z0, x1, y1 + 1, z1, 7, 0x80FFC23D, 0x00FFC23D);
        }
    }

    private static void quad(VertexConsumer out, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float h, int low, int high) {
        out.addVertex(m, x0, y0, z0).setColor(low);
        out.addVertex(m, x1, y1, z1).setColor(low);
        out.addVertex(m, x1, y1 + h, z1).setColor(high);
        out.addVertex(m, x0, y0 + h, z0).setColor(high);
    }
}
