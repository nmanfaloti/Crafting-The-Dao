package net.ctd.ctdmod.client.boss;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;

import net.ctd.ctdmod.client.vfx.DragonBody;
import net.ctd.ctdmod.client.vfx.Spirit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** The azure dragon of the Namgung: it comes out of the storm of veil_dragon.fsh, looks at the one who looks, and flies off before them. */
final class DragonVeil {
    private static final int AZURE = 0x1F66EE;
    private static final int GLOW = 0x6FB6FF;
    /** At any distance, the screen is as high as this distance. */
    private static final float VIEW = 2 * (float) Math.atan(0.5);
    private static final float SIZE = 1.5f;
    /** Behind its head, whose length is this, its body is drawn out and thinner. */
    private static final float HEAD = 2.4f * SIZE;
    private static final float DRAWN_OUT = 2;
    private static final float THIN = 0.72f;
    /** When it is there, of the cover. */
    private static final float THERE = 0.96f;
    /** How much it waves, in blocks, and how tight. */
    private static final float WAVES = 0.22f;
    private static final float TIGHT = 0.55f;

    private DragonVeil() {
    }

    /** The way of its snout, and how long it is from its start to each of its places. */
    private static final class Way {
        private static final int STEPS = 24;
        /** Out of the eye of the storm, waving, until it looks at the one who looks: where on the screen, in its heights from the middle, and how far. */
        private static final float[][] COMES = {
                {0, 0.16f, 74}, {0, 0.16f, 62}, {0.20f, 0.22f, 49}, {0.02f, 0.30f, 38}, {-0.40f, 0.22f, 30}, {-0.46f, -0.06f, 24}, {-0.08f, -0.22f, 19.5f},
                {0.44f, -0.12f, 16}, {0.46f, 0.15f, 13}, {0.16f, 0.22f, 10.2f}, {0, 0.02f, 7}};
        /** Then it turns away before them and climbs, in blocks from the eye: seen from its side, never from below. */
        private static final float[][] GOES = {{-2, 0.6f, -6}, {-6, 2.6f, -6}, {-13, 6.5f, -8}, {-26, 13, -14}, {-45, 23, -24}, {-70, 36, -38}};

        private final Vector3f[] places;
        private final float[] far;

        private Way() {
            Vector3f[] knots = new Vector3f[COMES.length + GOES.length];
            for (int i = 0; i < COMES.length; i++) {
                knots[i] = new Vector3f(COMES[i][0] * COMES[i][2], COMES[i][1] * COMES[i][2], -COMES[i][2]);
            }
            for (int i = 0; i < GOES.length; i++) {
                knots[COMES.length + i] = new Vector3f(GOES[i]);
            }
            places = new Vector3f[(knots.length - 1) * STEPS + 1];
            far = new float[places.length];
            for (int i = 0; i < places.length; i++) {
                int k = Math.min(i / STEPS, knots.length - 2);
                places[i] = between(knots[Math.max(k - 1, 0)], knots[k], knots[k + 1], knots[Math.min(k + 2, knots.length - 1)], (float) i / STEPS - k);
                far[i] = i == 0 ? 0 : far[i - 1] + places[i].distance(places[i - 1]);
            }
        }

        /** A smooth way from {@code b} to {@code c}. */
        private static Vector3f between(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float t) {
            return new Vector3f(Mth.catmullrom(t, a.x, b.x, c.x, d.x), Mth.catmullrom(t, a.y, b.y, c.y, d.y), Mth.catmullrom(t, a.z, b.z, c.z, d.z));
        }

        private Vector3f at(float along) {
            int i = java.util.Arrays.binarySearch(far, along);
            i = Mth.clamp(i < 0 ? -i - 2 : i, 0, places.length - 2);
            return new Vector3f(places[i]).lerp(places[i + 1], Mth.clamp((along - far[i]) / (far[i + 1] - far[i]), 0, 1));
        }

        private float arrived() {
            return far[(COMES.length - 1) * STEPS];
        }

        private float whole() {
            return far[far.length - 1];
        }
    }

    private static final Way WAY = new Way();

    private static float drawn(float behind) {
        return behind < HEAD ? behind : HEAD + (behind - HEAD) * DRAWN_OUT;
    }

    static void paint(float wide, float cover, boolean leaving) {
        float left = Mth.clamp(1 - cover / THERE, 0, 1);
        float gone = leaving ? 1 - cover : 0;
        float snout = leaving ? Mth.lerp(gone * gone, WAY.arrived(), WAY.whole()) : WAY.arrived() * (1 - left * left);
        float time = System.nanoTime() / 1_000_000L % 1_000_000L / 1000f;

        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setPerspective(VIEW, wide, 0.05f, 200), VertexSorting.DISTANCE_TO_ORIGIN);
        Matrix4fStack seen = RenderSystem.getModelViewStack();
        seen.pushMatrix().identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        DragonBody.render(new PoseStack(), buffers, behind -> {
            float along = snout - drawn(behind);
            float wave = WAVES * Mth.clamp(behind / HEAD, 0.4f, 1);
            return WAY.at(along).add(0.6f * wave * Mth.cos(along * TIGHT * 0.7f + time * 2), wave * Mth.sin(along * TIGHT + time * 2.6f), 0);
        }, null, SIZE, behind -> snout < drawn(behind) ? 0 : Mth.lerp(Mth.clamp(behind / HEAD * 2 - 1, 0, 1), 1, THIN),
                false, Spirit.Matter.AZURE, AZURE, GLOW, Math.min(1, cover * 12), 7);
        buffers.endBatch();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        seen.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }
}
