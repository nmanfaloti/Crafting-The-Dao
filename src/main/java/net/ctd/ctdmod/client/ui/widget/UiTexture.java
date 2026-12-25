package net.ctd.ctdmod.client.ui.widget;

import com.mojang.blaze3d.systems.RenderSystem;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.minecraft.resources.ResourceLocation;

/**
 * An image: either a GUI sprite ({@code assets/<ns>/textures/gui/sprites/<path>.png}, stretched or
 * nine-sliced as its {@code .mcmeta} says), or a region of a texture file.
 */
public class UiTexture extends UiElement {
    private final ResourceLocation location;
    private final boolean sprite;
    private final int u;
    private final int v;
    private final int textureWidth;
    private final int textureHeight;

    private UiTexture(ResourceLocation location, boolean sprite, int width, int height, int u, int v,
            int textureWidth, int textureHeight) {
        this.location = location;
        this.sprite = sprite;
        this.u = u;
        this.v = v;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        size(width, height);
    }

    /** A sprite of the GUI atlas, e.g. {@code ctdmod:alchemy/flame} for {@code textures/gui/sprites/alchemy/flame.png}. */
    public static UiTexture sprite(ResourceLocation sprite, int width, int height) {
        return new UiTexture(sprite, true, width, height, 0, 0, 0, 0);
    }

    /** A {@code width}×{@code height} region at ({@code u}, {@code v}) of a texture file of the given size. */
    public static UiTexture region(ResourceLocation texture, int u, int v, int width, int height,
            int textureWidth, int textureHeight) {
        return new UiTexture(texture, false, width, height, u, v, textureWidth, textureHeight);
    }

    @Override
    public void render(UiContext context) {
        if (sprite) {
            context.graphics().blitSprite(location, x(), y(), width, height);
        } else {
            RenderSystem.enableBlend();
            context.graphics().blit(location, x(), y(), u, v, width, height, textureWidth, textureHeight);
            RenderSystem.disableBlend();
        }
    }
}
