package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/** The sign of a skill, {@code textures/gui/skill/<name>.png}: white lines, that take a colour here. */
public final class SkillIcon {
    public static final int KNOWN = 0xFF8FF0D0;
    public static final int UNKNOWN = 0xFF5D6478;
    private static final int TEXTURE = 128;

    private SkillIcon() {
    }

    public static void draw(GuiGraphics graphics, ResourceLocation skill, int x, int y, int side, int color) {
        ResourceLocation texture = skill.withPath(name -> "textures/gui/skill/" + name + ".png");
        graphics.setColor(FastColor.ARGB32.red(color) / 255f, FastColor.ARGB32.green(color) / 255f, FastColor.ARGB32.blue(color) / 255f, FastColor.ARGB32.alpha(color) / 255f);
        RenderSystem.enableBlend();
        graphics.blit(texture, x, y, side, side, 0, 0, TEXTURE, TEXTURE, TEXTURE, TEXTURE);
        RenderSystem.disableBlend();
        graphics.setColor(1, 1, 1, 1);
    }
}
