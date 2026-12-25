package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.blockentity.formation.SwordAnimation;
import net.ctd.ctdmod.blockentity.formation.SwordAnimation.Flight;
import net.ctd.ctdmod.formation.effect.SwordOrbit;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the swords of a formation, in the colour of its runes. The picture comes from
 * {@code art/formations/sword_textures.py}.
 */
final class SwordLayer {
    private static final RenderType SWORD = CirclePainter.glow("sword_qi");
    private static final float LENGTH = 1.5f;
    private static final float WIDTH = LENGTH / 4;
    private static final Vec3 DOWN = new Vec3(0, -1, 0);

    private SwordLayer() {}

    /**
     * @param color  see {@link RuneLayers#mixedColor()}
     * @param shown  from 0 to 1, the swords appear one after the other
     * @param all    whether to draw all of them, or only those that attack
     * @param sight  how well the player sees each of them
     */
    static void draw(CirclePainter painter, SwordAnimation swords, int radius, BlockPos center, Level level, int color,
            float shown, boolean all, SwordSight sight) {
        Vec3 origin = Vec3.atBottomCenterOf(center);
        for (int i = 0; i < swords.count(); i++) {
            float alpha = Mth.clamp(shown * swords.count() - i, 0, 1);
            if (alpha > 0 && (all || swords.flight(i) != null)) {
                Vec3 orbit = SwordOrbit.position(i, swords.count(), radius, painter.time(), painter.partialTick());
                drawSword(painter, swords.flight(i), orbit, origin, level, color, alpha, sight);
            }
        }
    }

    private static void drawSword(CirclePainter painter, Flight flight, Vec3 orbit, Vec3 origin, Level level,
            int color, float alpha, SwordSight sight) {
        Vec3 goal = flight == null ? null : goalOf(flight, level, origin, painter.partialTick());
        if (goal == null) {
            drawBlade(painter, orbit, DOWN, color, alpha * sight.of(orbit));
            return;
        }
        float progress = flight.progress(painter.partialTick());
        Vec3 way = goal.subtract(orbit).normalize();
        // It turns to the enemy as it leaves, and points down again once back
        Vec3 direction = flight.isGoing() ? way : DOWN.lerp(way, progress);
        Vec3 place = orbit.lerp(goal, progress);
        drawBlade(painter, place, direction.normalize(), color, alpha * sight.of(place));
    }

    /** The middle of the enemy from the centre, or the last place where it was. */
    private static Vec3 goalOf(Flight flight, Level level, Vec3 origin, float partialTick) {
        Entity target = flight.isGoing() ? level.getEntity(flight.target()) : null;
        if (target != null) {
            flight.setGoal(target.getPosition(partialTick).add(0, target.getBbHeight() / 2, 0).subtract(origin));
        }
        return flight.goal();
    }

    /** Two crossed pictures, the point of the blade first. */
    private static void drawBlade(CirclePainter painter, Vec3 middle, Vec3 direction, int color, float alpha) {
        if (alpha <= 0) {
            return;
        }
        Vec3 side = direction.cross(Math.abs(direction.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 half = direction.scale(LENGTH / 2);
        drawSide(painter, middle, half, side.scale(WIDTH / 2), color, alpha);
        drawSide(painter, middle, half, side.cross(direction).scale(WIDTH / 2), color, alpha);
    }

    private static void drawSide(CirclePainter painter, Vec3 middle, Vec3 half, Vec3 side, int color, float alpha) {
        VertexConsumer buffer = painter.buffers().getBuffer(SWORD);
        point(painter, buffer, middle.add(half).subtract(side), 0, 0, color, alpha);
        point(painter, buffer, middle.add(half).add(side), 1, 0, color, alpha);
        point(painter, buffer, middle.subtract(half).add(side), 1, 1, color, alpha);
        point(painter, buffer, middle.subtract(half).subtract(side), 0, 1, color, alpha);
    }

    private static void point(CirclePainter painter, VertexConsumer buffer, Vec3 at, float u, float v, int color,
            float alpha) {
        painter.point(buffer, (float) at.x, (float) at.y, (float) at.z, u, v, color, alpha);
    }
}
