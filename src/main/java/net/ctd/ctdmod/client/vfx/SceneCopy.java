package net.ctd.ctdmod.client.vfx;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;

/** What is on the screen at this moment, for shaders that bend what is behind them. */
public final class SceneCopy {
    private static RenderTarget copy;

    private SceneCopy() {
    }

    /** Copies the screen, and gives the texture. Drawing goes on where it was. */
    public static int take() {
        RenderSystem.assertOnRenderThread();
        RenderTarget screen = Minecraft.getInstance().getMainRenderTarget();
        if (copy == null) {
            copy = new TextureTarget(screen.width, screen.height, false, Minecraft.ON_OSX);
        } else if (copy.width != screen.width || copy.height != screen.height) {
            copy.resize(screen.width, screen.height, Minecraft.ON_OSX);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, screen.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, screen.width, screen.height, 0, 0, copy.width, copy.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        screen.bindWrite(false);
        return copy.getColorTextureId();
    }
}
