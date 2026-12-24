package net.ctd.ctdmod.client.flame;

import java.util.Optional;
import java.util.function.BooleanSupplier;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.vfx.Aura;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** An ordinary fire in the interface, burning like those of the world ({@link FlamePainter}); low until its condition holds. */
public final class FlameSign extends UiElement {
    private static final ResourceLocation ORDINARY = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "ordinary");
    private static final float LOW = 0.4f;
    /** Height of the flame at the end of a gauge, and how far its foot goes under the line. */
    private static final int TIP_HEIGHT = 18;
    private static final int TIP_FOOT = 3;

    private final BooleanSupplier lit;

    public FlameSign(int width, int height, BooleanSupplier lit) {
        this.lit = lit;
        size(width, height);
    }

    @Override
    public void render(UiContext context) {
        ordinary().ifPresent(flame ->
                draw(context.graphics(), flame, x() + width / 2f, y() + height, height, lit.getAsBoolean() ? 1 : LOW));
    }

    /** The end of a gauge, burning like a fuse. */
    public static UiSkin.Pointe tip() {
        return (graphics, x, y, color) -> ordinary().ifPresent(flame -> drawTip(graphics, flame, x, y));
    }

    /** The end of a gauge, with this flame. */
    static UiSkin.Pointe tip(AlchemyFlame flame) {
        return (graphics, x, y, color) -> drawTip(graphics, flame, x, y);
    }

    private static Optional<AlchemyFlame> ordinary() {
        return FlameFx.flame(ORDINARY);
    }

    private static void drawTip(GuiGraphics graphics, AlchemyFlame flame, float x, float y) {
        draw(graphics, flame, x, y + TIP_FOOT, TIP_HEIGHT, 1);
    }

    private static void draw(GuiGraphics graphics, AlchemyFlame flame, float x, float foot, float height, float strength) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, foot, 0);
        pose.scale(height, -height, 1);                              // the flame grows upwards, the screen counts downwards
        FlamePainter.burning(flame, FlamePainter.upright(pose, graphics.bufferSource(), 0, 0, 0), 0.5f, 1, strength * UiSkin.opacite(), 0);
        Aura.flush(graphics.bufferSource());
        pose.popPose();
    }
}
