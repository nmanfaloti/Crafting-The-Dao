package net.ctd.ctdmod.client.forge;

import java.util.Optional;
import java.util.function.Supplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.forge.ForgeElement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** The five elements in a circle, and a star whose arrows go to the one each of them defeats. */
final class Pentagram extends UiElement {
    private static final int SIZE = 92;
    private static final float FAR = 35;
    private static final float DISC = 9;

    /** The one that is being forged. */
    private final Supplier<Optional<ForgeElement>> own;

    Pentagram(Supplier<Optional<ForgeElement>> own) {
        this.own = own;
        size(SIZE, SIZE - 4);
    }

    private float atX(ForgeElement element) {
        return x() + SIZE / 2f + FAR * Mth.sin(element.ordinal() * Mth.TWO_PI / 5);
    }

    private float atY(ForgeElement element) {
        return y() + SIZE / 2f - FAR * Mth.cos(element.ordinal() * Mth.TWO_PI / 5);
    }

    @Override
    public void render(UiContext context) {
        GuiGraphics graphics = context.graphics();
        ForgeElement forged = own.get().orElse(null);
        Strokes.ring(graphics, x() + SIZE / 2f, y() + SIZE / 2f, FAR - 0.5f, FAR + 0.5f, 0x60D9C9A0);
        for (ForgeElement element : ForgeElement.values()) {
            ForgeElement beaten = element.defeats();
            boolean own = element == forged || beaten == forged;
            int color = (forged == null || own ? 0xFF000000 : 0x60000000) | element.color();
            float back = DISC / Mth.sqrt(Mth.square(atX(beaten) - atX(element)) + Mth.square(atY(beaten) - atY(element)));
            float toX = Mth.lerp(back, atX(beaten), atX(element));
            float toY = Mth.lerp(back, atY(beaten), atY(element));
            Strokes.line(graphics, atX(element), atY(element), toX, toY, own ? 1 : 0.5f, color);
            Strokes.arrow(graphics, atX(element), atY(element), toX, toY, 6, color);
        }
        for (ForgeElement element : ForgeElement.values()) {
            Strokes.ring(graphics, atX(element), atY(element), 0, DISC, 0xFF17100C);
            Strokes.ring(graphics, atX(element), atY(element), DISC - 1.5f, DISC, 0xFF000000 | element.color());
            graphics.pose().pushPose();
            graphics.pose().translate(atX(element), atY(element), 0);
            graphics.pose().scale(0.7f, 0.7f, 1);
            graphics.renderItem(element.icon(), -8, -8);
            graphics.pose().popPose();
            if (element == forged) {
                Strokes.ring(graphics, atX(element), atY(element), DISC, DISC + 1.5f, 0xFFFFF4D0);
            }
        }
    }
}
