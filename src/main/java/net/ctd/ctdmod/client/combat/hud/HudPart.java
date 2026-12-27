package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** One thing the interface of the fight tells. To add one: a class, and a line in {@link CombatHud}. */
interface HudPart {
    void draw(Frame frame);

    /**
     * Where and how all of it is drawn.
     *
     * @param middle of the screen, in pixels
     * @param bottom of the screen, or higher if something else is there
     * @param narrow whether nothing fits beside the bars
     */
    record Frame(GuiGraphics graphics, LocalPlayer player, int middle, int bottom, boolean narrow, float alpha, float partialTick) {
        /** The bars of life and Qi: on each side, from {@code SIDE_NEAR} to {@code SIDE_FAR} of the middle. */
        static final int SIDE_NEAR = 23;
        static final int SIDE_FAR = 133;
        /** The beams of life and Qi come out of the sign. */
        private static final int BEAM_NEAR = 18;
        private static final float BEAM_TOP = 46.5f;
        private static final float BEAM_HEIGHT = 3.5f;
        /** What is written over the bars. */
        static final int LINE_TOP = 58;
        /** Under this opacity the game draws a text opaque. */
        private static final float READABLE = 0.05f;

        /** @param right whether it goes to the right of the sign */
        UiBlade.Place beam(boolean right) {
            float width = SIDE_FAR - BEAM_NEAR;
            return new UiBlade.Place(right ? middle + BEAM_NEAR : middle - SIDE_FAR, bottom - BEAM_TOP, width, BEAM_HEIGHT, !right);
        }

        void write(Component text, float x, float y, int color) {
            if (alpha > READABLE) {
                Font font = Minecraft.getInstance().font;
                graphics.drawString(font, text.getVisualOrderText(), x, y, UiSkin.fade(color, alpha), true);
            }
        }

        void writeMiddle(Component text, float x, float y, int color) {
            write(text, x - Minecraft.getInstance().font.width(text) / 2f, y, color);
        }
    }
}
