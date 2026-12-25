package net.ctd.ctdmod.client.render.formation;


import java.util.List;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.ProtectorEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the arcs of light from a formation to those it protects. Only its owner sees them: they would lead others to a
 * hidden base. The picture comes from {@code art/formations/protection_textures.py}.
 */
final class LinkLayer {
    private static final RenderType LINK = CirclePainter.glow("protection_link");
    private static final int SEGMENTS = 48;
    private static final float WIDTH = 0.5f;
    /** Over the centres, where the arcs start and end. */
    private static final float START = 1.2f;
    /** Height of an arc: at least the first one, and more for each block of distance. */
    private static final float MIN_HEIGHT = 3;
    private static final float HEIGHT_SHARE = 0.12f;
    /** Blocks covered by the picture. */
    private static final float LENGTH = 8;
    private static final int FLOW_TICKS = 40;

    private LinkLayer() {}

    /** @param shown from 0 to 1 */
    static void draw(CirclePainter painter, BlockEntity center, float shown) {
        float alpha = CirclePainter.part(shown, 0.7f, 1);
        if (alpha > 0) {
            for (BlockPos link : linksOf(center)) {
                drawArc(painter, Vec3.atLowerCornerOf(link.subtract(center.getBlockPos())), alpha);
            }
        }
    }

    /** Makes room for the arcs in the space taken by a formation. */
    static AABB extend(AABB bounds, BlockEntity center) {
        for (BlockPos link : linksOf(center)) {
            bounds = bounds.minmax(new AABB(link)
                    .expandTowards(0, START + heightOf(Math.sqrt(link.distSqr(center.getBlockPos()))), 0));
        }
        return bounds;
    }

    private static List<BlockPos> linksOf(BlockEntity center) {
        Player player = Minecraft.getInstance().player;
        if (!(center instanceof FormationCenter formation) || player == null) {
            return List.of();
        }
        FormationRunner runner = formation.runner();
        return runner.isActive() && runner.isOwner(player.getUUID())
                && runner.effect() instanceof ProtectorEffect effect ? effect.protectedBy(runner) : List.of();
    }

    private static double heightOf(double distance) {
        return MIN_HEIGHT + distance * HEIGHT_SHARE;
    }

    private static void drawArc(CirclePainter painter, Vec3 way, float alpha) {
        double length = way.length();
        double height = heightOf(length);
        Vec3 side = new Vec3(-way.z, 0, way.x).normalize().scale(WIDTH / 2);
        float flow = (painter.time() % FLOW_TICKS + painter.partialTick()) / FLOW_TICKS;
        VertexConsumer buffer = painter.buffers().getBuffer(LINK);
        Vec3 from = pointOf(way, height, 0);
        for (int i = 1; i <= SEGMENTS; i++) {
            Vec3 to = pointOf(way, height, (float) i / SEGMENTS);
            float u0 = (float) (length / LENGTH * (i - 1) / SEGMENTS) - flow;
            float u1 = (float) (length / LENGTH * i / SEGMENTS) - flow;
            drawStrip(painter, buffer, from, to, side, u0, u1, alpha);
            drawStrip(painter, buffer, from, to, new Vec3(0, WIDTH / 2, 0), u0, u1, alpha);
            from = to;
        }
    }

    private static Vec3 pointOf(Vec3 way, double height, float share) {
        return way.scale(share).add(0, START + height * Mth.sin(share * Mth.PI), 0);
    }

    private static void drawStrip(CirclePainter painter, VertexConsumer buffer, Vec3 from, Vec3 to, Vec3 side, float u0,
            float u1, float alpha) {
        point(painter, buffer, from.add(side), u0, 0, alpha);
        point(painter, buffer, from.subtract(side), u0, 1, alpha);
        point(painter, buffer, to.subtract(side), u1, 1, alpha);
        point(painter, buffer, to.add(side), u1, 0, alpha);
    }

    private static void point(CirclePainter painter, VertexConsumer buffer, Vec3 at, float u, float v, float alpha) {
        painter.point(buffer, (float) at.x, (float) at.y, (float) at.z, u, v, alpha);
    }
}
