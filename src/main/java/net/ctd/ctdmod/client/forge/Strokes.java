package net.ctd.ctdmod.client.forge;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Round and slanted shapes, which {@link GuiGraphics} cannot draw. */
final class Strokes {
    private static final int PARTS = 28;

    private Strokes() {
    }

    /** Between two circles; a disc when {@code inner} is 0. */
    static void ring(GuiGraphics graphics, float x, float y, float inner, float outer, int color) {
        for (int i = 0; i < PARTS; i++) {
            float from = i * Mth.TWO_PI / PARTS;
            float to = (i + 1) * Mth.TWO_PI / PARTS;
            quad(graphics, color, x + outer * Mth.cos(from), y + outer * Mth.sin(from), x + inner * Mth.cos(from), y + inner * Mth.sin(from),
                    x + inner * Mth.cos(to), y + inner * Mth.sin(to), x + outer * Mth.cos(to), y + outer * Mth.sin(to));
        }
    }

    static void line(GuiGraphics graphics, float x, float y, float toX, float toY, float half, int color) {
        float far = Math.max(0.01f, Mth.sqrt(Mth.square(toX - x) + Mth.square(toY - y)));
        float asideX = (toY - y) / far * half;
        float asideY = -(toX - x) / far * half;
        quad(graphics, color, x + asideX, y + asideY, x - asideX, y - asideY, toX - asideX, toY - asideY, toX + asideX, toY + asideY);
    }

    /** The head of an arrow that comes from a place and touches another. */
    static void arrow(GuiGraphics graphics, float x, float y, float toX, float toY, float size, int color) {
        float far = Math.max(0.01f, Mth.sqrt(Mth.square(toX - x) + Mth.square(toY - y)));
        float wayX = (toX - x) / far * size;
        float wayY = (toY - y) / far * size;
        float footX = toX - wayX;
        float footY = toY - wayY;
        quad(graphics, color, toX, toY, footX + wayY * 0.6f, footY - wayX * 0.6f, footX, footY, footX - wayY * 0.6f, footY + wayX * 0.6f);
    }

    /** Corners in the order the game shows, whichever way they are given. */
    private static void quad(GuiGraphics graphics, int color, float... at) {
        Matrix4f pose = graphics.pose().last().pose();
        VertexConsumer out = graphics.bufferSource().getBuffer(RenderType.gui());
        float turns = 0;
        for (int i = 0; i < 4; i++) {
            int next = (i + 1) % 4;
            turns += at[2 * i] * at[2 * next + 1] - at[2 * next] * at[2 * i + 1];
        }
        for (int i = 0; i < 4; i++) {
            int corner = turns < 0 ? i : 3 - i;
            out.addVertex(pose, at[2 * corner], at[2 * corner + 1], 0).setColor(color);
        }
    }
}
