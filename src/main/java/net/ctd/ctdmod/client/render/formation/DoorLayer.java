package net.ctd.ctdmod.client.render.formation;


import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.trap.LabyrinthEffect;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Draws the lights of the doors around a labyrinth: those of the good door go up, the others go down. The picture
 * comes from {@code art/formations/labyrinth_textures.py}.
 */
final class DoorLayer {
    static final float HEIGHT = 2.6f;
    private static final RenderType LIGHTS = CirclePainter.glow("labyrinth_door");
    private static final float HALF_WIDTH = 0.9f;
    /** Ticks for a light to go from one end of the picture to the other. */
    private static final int MOVE_TICKS = 50;
    /** Strength of the lights, which the runes can lower. */
    private static final float BRIGHTNESS = 0.8f;

    private DoorLayer() {}

    /** @param shown from 0 to 1 */
    static void draw(CirclePainter painter, BlockEntity center, int radius, float shown) {
        if (!(center instanceof FormationCenter formation)) {
            return;
        }
        FormationRunner runner = formation.runner();
        if (!runner.isActive() || runner.shape() == null || !(runner.effect() instanceof LabyrinthEffect effect)) {
            return;
        }
        int good = effect.goodDoor(runner);
        float alpha = BRIGHTNESS * Math.min(1, LabyrinthEffect.hintStrength(runner))
                * CirclePainter.part(shown, 0.8f, 1);
        float move = (painter.time() % MOVE_TICKS + painter.partialTick()) / MOVE_TICKS;
        for (int door = 0; door < LabyrinthEffect.DOORS; door++) {
            drawDoor(painter, radius, (float) door / LabyrinthEffect.DOORS, door == good ? move : -move, alpha);
        }
    }

    /** A wall of lights across the edge of the zone, seen from both sides. */
    private static void drawDoor(CirclePainter painter, int radius, float turn, float move, float alpha) {
        float wayX = Mth.cos(turn * Mth.TWO_PI);
        float wayZ = Mth.sin(turn * Mth.TWO_PI);
        // The doors are on the square of the zone
        float distance = (radius + 0.5f) / Math.max(Math.abs(wayX), Math.abs(wayZ));
        float x = wayX * distance;
        float z = wayZ * distance;
        float sideX = -wayZ * HALF_WIDTH;
        float sideZ = wayX * HALF_WIDTH;
        VertexConsumer buffer = painter.buffers().getBuffer(LIGHTS);
        painter.point(buffer, x - sideX, 0, z - sideZ, 0, 1 + move, alpha);
        painter.point(buffer, x + sideX, 0, z + sideZ, 1, 1 + move, alpha);
        painter.point(buffer, x + sideX, HEIGHT, z + sideZ, 1, move, 0);
        painter.point(buffer, x - sideX, HEIGHT, z - sideZ, 0, move, 0);
    }
}
