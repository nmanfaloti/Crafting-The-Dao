package net.ctd.ctdmod.client.render.formation;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.network.BoltPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Draws the lightnings that runes give: a broken line of light that soon goes out, without any flash. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class BoltRenderer {
    private static final int TICKS = 9;
    private static final float HEIGHT = 14;
    private static final int BENDS = 11;
    private static final float BEND_SIZE = 1.3f;
    /** The first bend is this much closer to the line, for it to end on its target. */
    private static final float FOOT = 0.3f;
    // The light around the line, then its heart
    private static final float[] WIDTHS = {0.55f, 0.16f};
    private static final int[] COLORS = {0xB46BFF, 0xF4E8FF};
    private static final RenderType LIGHT = CirclePainter.glow("bolt");

    /** @param points of the line, from its foot and next to it */
    private record Bolt(Vec3 place, long start, List<Vector3f> points) {
    }

    private static final List<Bolt> BOLTS = new ArrayList<>();

    private BoltRenderer() {
    }

    public static void handle(BoltPayload payload, Level level) {
        RandomSource random = level.getRandom();
        List<Vector3f> points = new ArrayList<>();
        points.add(new Vector3f());
        for (int bend = 1; bend <= BENDS; bend++) {
            float size = bend == 1 ? BEND_SIZE * FOOT : BEND_SIZE;
            points.add(new Vector3f((random.nextFloat() - 0.5f) * size, HEIGHT * bend / BENDS,
                    (random.nextFloat() - 0.5f) * size));
        }
        BOLTS.add(new Bolt(payload.place(), level.getGameTime(), points));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || BOLTS.isEmpty()) {
            return;
        }
        long time = event.getCamera().getEntity().level().getGameTime();
        BOLTS.removeIf(bolt -> time - bolt.start() >= TICKS || time < bolt.start());
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(LIGHT);
        for (Bolt bolt : BOLTS) {
            float age = (time - bolt.start() + event.getPartialTick().getGameTimeDeltaPartialTick(false)) / TICKS;
            draw(bolt, 1 - age * age, event.getCamera().getPosition(), event.getPoseStack(), buffer);
        }
        buffers.endBatch(LIGHT);
    }

    private static void draw(Bolt bolt, float alpha, Vec3 camera, PoseStack poseStack, VertexConsumer buffer) {
        Vector3f eye = camera.subtract(bolt.place()).toVector3f();
        poseStack.pushPose();
        poseStack.translate(-eye.x, -eye.y, -eye.z);
        for (int layer = 0; layer < WIDTHS.length; layer++) {
            int color = FastColor.ARGB32.color(Math.round(Mth.clamp(alpha, 0, 1) * 255), COLORS[layer]);
            for (int i = 1; i < bolt.points().size(); i++) {
                addPart(buffer, poseStack.last(), bolt.points().get(i - 1), bolt.points().get(i), eye, WIDTHS[layer],
                        color);
            }
        }
        poseStack.popPose();
    }

    /** One straight part of the line, turned to the eye. */
    private static void addPart(VertexConsumer buffer, PoseStack.Pose pose, Vector3f from, Vector3f to, Vector3f eye,
            float width, int color) {
        Vector3f side = new Vector3f(to).sub(from).cross(new Vector3f(eye).sub(from)).normalize(width / 2);
        add(buffer, pose, from.x + side.x, from.y + side.y, from.z + side.z, 0, color);
        add(buffer, pose, from.x - side.x, from.y - side.y, from.z - side.z, 1, color);
        add(buffer, pose, to.x - side.x, to.y - side.y, to.z - side.z, 1, color);
        add(buffer, pose, to.x + side.x, to.y + side.y, to.z + side.z, 0, color);
    }

    private static void add(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float across,
            int color) {
        FormationVertices.addColored(buffer, pose, x, y, z, 0.5f, across, color, LightTexture.FULL_BRIGHT);
    }
}
