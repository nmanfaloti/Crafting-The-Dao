package net.ctd.ctdmod.client.vfx;

import java.util.function.Function;
import java.util.function.IntBinaryOperator;

import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** Reads a skin back from the graphics card: the game keeps no copy of it. Slow: what is learnt from it is to be kept. */
final class SkinPixels {
    /** Places in a skin are told as if it had this width, however fine it is. */
    private static final int WIDTH = 64;
    private static final int LEAST_HEIGHT = 32;

    private SkinPixels() {
    }

    /**
     * To call on the render thread.
     *
     * @param look     is given the ARGB colour of each place
     * @param fallback for what is not a skin
     */
    static <T> T read(ResourceLocation skin, Function<IntBinaryOperator, T> look, T fallback) {
        Minecraft.getInstance().getTextureManager().getTexture(skin).bind();
        int width = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int height = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (width < WIDTH || height < LEAST_HEIGHT) {
            return fallback;
        }
        try (NativeImage image = new NativeImage(width, height, false)) {
            image.downloadTexture(0, false);
            int step = width / WIDTH;
            return look.apply((x, y) -> argb(image.getPixelRGBA(x * step, y * step)));
        }
    }

    /** Pictures keep alpha, blue, green, red. */
    private static int argb(int abgr) {
        return abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF;
    }
}
