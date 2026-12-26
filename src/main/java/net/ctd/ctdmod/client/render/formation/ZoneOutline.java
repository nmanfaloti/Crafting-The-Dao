package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.ZoneForm;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Draws the edges of a zone, also on the ground around the core. */
final class ZoneOutline {
    /** Length of the lines that make a circle, in blocks. */
    private static final float LINE_LENGTH = 1;
    /** Lines from the bottom to the top of a round zone: one over each corner. */
    private static final int COLUMNS = 4;

    /** Over the ground, for the line not to be in it. */
    private static final float GROUND_GAP = 0.03f;

    private final PoseStack.Pose pose;
    private final VertexConsumer buffer;
    private final int color;

    private ZoneOutline(PoseStack.Pose pose, VertexConsumer buffer, int color) {
        this.pose = pose;
        this.buffer = buffer;
        this.color = color;
    }

    /** @param buffer for lines, in the space of the world */
    static void draw(FormationShape zone, PoseStack poseStack, VertexConsumer buffer, int color) {
        ZoneOutline outline = new ZoneOutline(poseStack.last(), buffer, color);
        if (zone.form() == ZoneForm.ROUND) {
            outline.drawRound(zone);
        } else {
            outline.drawSquareGround(zone);
            LevelRenderer.renderLineBox(poseStack, buffer, zone.bounds(), FastColor.ARGB32.red(color) / 255f,
                    FastColor.ARGB32.green(color) / 255f, FastColor.ARGB32.blue(color) / 255f,
                    FastColor.ARGB32.alpha(color) / 255f);
        }
    }

    private static float groundOf(FormationShape zone) {
        return zone.core().getY() + GROUND_GAP;
    }

    private void drawSquareGround(FormationShape zone) {
        AABB box = zone.bounds();
        float minX = (float) box.minX;
        float minZ = (float) box.minZ;
        float maxX = (float) box.maxX;
        float maxZ = (float) box.maxZ;
        float ground = groundOf(zone);
        line(minX, ground, minZ, maxX, ground, minZ);
        line(maxX, ground, minZ, maxX, ground, maxZ);
        line(maxX, ground, maxZ, minX, ground, maxZ);
        line(minX, ground, maxZ, minX, ground, minZ);
    }

    private void drawRound(FormationShape zone) {
        AABB box = zone.bounds();
        float centerX = (float) box.getCenter().x;
        float centerZ = (float) box.getCenter().z;
        float reach = (float) zone.reach();
        float ground = groundOf(zone);
        int count = Mth.ceil(Mth.TWO_PI * reach / LINE_LENGTH);
        for (int i = 0; i < count; i++) {
            float x = centerX + reach * Mth.cos(Mth.TWO_PI * i / count);
            float z = centerZ + reach * Mth.sin(Mth.TWO_PI * i / count);
            float nextX = centerX + reach * Mth.cos(Mth.TWO_PI * (i + 1) / count);
            float nextZ = centerZ + reach * Mth.sin(Mth.TWO_PI * (i + 1) / count);
            line(x, (float) box.minY, z, nextX, (float) box.minY, nextZ);
            line(x, ground, z, nextX, ground, nextZ);
            line(x, (float) box.maxY, z, nextX, (float) box.maxY, nextZ);
        }
        for (int i = 0; i < COLUMNS; i++) {
            float angle = Mth.TWO_PI * (i + 0.5f) / COLUMNS;
            float x = centerX + reach * Mth.cos(angle);
            float z = centerZ + reach * Mth.sin(angle);
            line(x, (float) box.minY, z, x, (float) box.maxY, z);
        }
    }

    private void line(float x, float y, float z, float toX, float toY, float toZ) {
        float length = Mth.sqrt(Mth.square(toX - x) + Mth.square(toY - y) + Mth.square(toZ - z));
        float normalX = (toX - x) / length;
        float normalY = (toY - y) / length;
        float normalZ = (toZ - z) / length;
        buffer.addVertex(pose, x, y, z).setColor(color).setNormal(pose, normalX, normalY, normalZ);
        buffer.addVertex(pose, toX, toY, toZ).setColor(color).setNormal(pose, normalX, normalY, normalZ);
    }
}
