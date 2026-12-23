package net.ctd.ctdmod.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Everything an element needs to draw itself during one frame. */
public record UiContext(GuiGraphics graphics, Font font, int mouseX, int mouseY, float partialTick) {
}
