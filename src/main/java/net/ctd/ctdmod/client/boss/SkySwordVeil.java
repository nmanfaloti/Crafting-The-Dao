package net.ctd.ctdmod.client.boss;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;

import net.ctd.ctdmod.client.vfx.GreatSwords;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** The sword of the sky of the Namgung, as it falls among the clouds of veil_sword.fsh, which follows the same times. */
final class SkySwordVeil {
    private static final int AZURE = 0x4A9BFF;
    /** At this distance, in blocks, the screen is as many blocks high. */
    private static final float AWAY = 4.4f;
    private static final float VIEW = 2 * (float) Math.atan(0.5);
    /** Where its point stops, in heights of the screen from the middle. */
    private static final float POINT = -0.43f;
    /** Its grip is further than its point: it towers over the one who looks. */
    private static final float LEAN = 0.36f;
    private static final float FACING = 0.38f;
    /** When it falls, and when it hits, of the cover. */
    private static final float FALLS = 0.58f;
    private static final float HITS = 0.82f;
    private static final float FROM = 1.5f;
    private static final float TURNS = 2.2f;
    /** When it turns to light, of the way out. */
    private static final float FADES = 0.18f;
    private static final float GONE = 0.50f;

    private SkySwordVeil() {
    }

    static void paint(float wide, float cover, boolean leaving) {
        float falls = leaving ? 1 : Mth.clamp((cover - FALLS) / (HITS - FALLS), 0, 1);
        if (falls <= 0) {
            return;
        }
        float fades = leaving ? Mth.clamp((1 - cover - FADES) / (GONE - FADES), 0, 1) : 0;
        float heat = leaving ? Mth.clamp((1 - cover) / FADES, 0, 1) : 0.15f;
        float left = 1 - falls * falls;
        Vector3f grip = new Vector3f(0, 1, 0).rotateX(-LEAN);
        Vector3f across = new Vector3f(1, 0, 0).rotateAxis(FACING + left * TURNS, grip.x, grip.y, grip.z);
        Vector3f point = new Vector3f(0, (POINT + FROM * left) * AWAY, -AWAY);

        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setPerspective(VIEW, wide, 0.05f, 100), VertexSorting.DISTANCE_TO_ORIGIN);
        Matrix4fStack seen = RenderSystem.getModelViewStack();
        seen.pushMatrix().identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        GreatSwords.paint(new PoseStack(), point, grip, across, 1, AZURE, heat, 1 - fades);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        seen.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }
}
