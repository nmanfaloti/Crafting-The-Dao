package net.ctd.ctdmod.client.page;

import java.util.Locale;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/** A small sign in the middle of a square. */
public final class PageSign extends UiElement {
    /** Draws a sign around a point. */
    @FunctionalInterface
    public interface Drawing {
        void draw(GuiGraphics graphics, float x, float y, float side, int color);

        static Drawing of(UiSkin.Motif sign) {
            return (graphics, x, y, side, color) -> UiSkin.motif(graphics, sign, x, y, side, side, color);
        }
    }

    /** The signs of the pages, white, given their colour once drawn. */
    public enum Sign implements Drawing {
        /** Points to the right. */
        ARROW,
        PENCIL,
        CROSS;

        private final ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID,
                "textures/gui/page/" + name().toLowerCase(Locale.ROOT) + ".png");

        @Override
        public void draw(GuiGraphics graphics, float x, float y, float side, int color) {
            graphics.setColor(FastColor.ARGB32.red(color) / 255f, FastColor.ARGB32.green(color) / 255f,
                    FastColor.ARGB32.blue(color) / 255f, FastColor.ARGB32.alpha(color) / 255f);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            graphics.pose().pushPose();
            graphics.pose().translate(x - side / 2, y - side / 2, 0);
            graphics.pose().scale(side, side, 1);
            graphics.blit(texture, 0, 0, 1, 1, 0, 0, 1, 1, 1, 1);
            graphics.pose().popPose();
            RenderSystem.disableBlend();
            graphics.setColor(1, 1, 1, 1);
        }

        /** The same, turned to point down. */
        public Drawing down() {
            return (graphics, x, y, side, color) -> {
                graphics.pose().pushPose();
                graphics.pose().translate(x, y, 0);
                graphics.pose().mulPose(Axis.ZP.rotationDegrees(90));
                draw(graphics, 0, 0, side, color);
                graphics.pose().popPose();
            };
        }
    }

    private final Drawing drawing;
    private final int color;

    public PageSign(Drawing drawing, int side, int color) {
        this.drawing = drawing;
        this.color = color;
        size(side, side);
    }

    @Override
    public void render(UiContext context) {
        // What is under it may still wait to be drawn
        context.graphics().flush();
        drawing.draw(context.graphics(), x() + width / 2f, y() + height / 2f, width, color);
    }
}
