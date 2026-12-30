package net.ctd.ctdmod.client.ui;

import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/**
 * Draws the pictures of the interface with the pixels of the game. They are kept big and smooth in the assets: each one is
 * redrawn here once for each size it is shown at, one of its pixels for one of the interface.
 */
public final class PixelArt {
    /** Beyond it, the picture not seen for the longest time is forgotten. */
    private static final int KEPT = 600;
    private static final int LARGEST = 512;
    /** A thin line spread over whole pixels would fade away. */
    private static final float INK = 1.7f;
    /** Below it, a pixel of a sign is left empty. */
    private static final float FAINT = 0.2f;
    private static final int SHADES = 4;

    /** How a picture is redrawn. */
    public enum Kind {
        /** Clean lines, in a few shades. */
        SIGN,
        /** A light that fades. */
        SOFT
    }

    private record Drawn(ResourceLocation picture, int width, int height, Kind kind) {
    }

    private static final Map<Drawn, ResourceLocation> DRAWN = new LinkedHashMap<>(64, 0.75f, true);
    private static final Map<ResourceLocation, Optional<NativeImage>> PICTURES = new HashMap<>();
    private static int made;

    private PixelArt() {
    }

    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> forget());
    }

    private static void forget() {
        DRAWN.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        DRAWN.clear();
        PICTURES.values().forEach(picture -> picture.ifPresent(NativeImage::close));
        PICTURES.clear();
    }

    /** Draws a picture in a box, both put on whole pixels, tinted and with the opacity of the colour. */
    public static void draw(GuiGraphics graphics, ResourceLocation picture, Kind kind, float x, float y, float width, float height, int color) {
        int across = Mth.clamp(Math.round(width), 1, LARGEST);
        int down = Mth.clamp(Math.round(height), 1, LARGEST);
        int left = Math.round(x + (width - across) / 2);
        int top = Math.round(y + (height - down) / 2);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(FastColor.ARGB32.red(color) / 255f, FastColor.ARGB32.green(color) / 255f, FastColor.ARGB32.blue(color) / 255f,
                FastColor.ARGB32.alpha(color) / 255f * UiSkin.opacite());
        graphics.blit(texture(new Drawn(picture, across, down, kind)), left, top, 0, 0, across, down, across, down);
        graphics.setColor(1, 1, 1, UiSkin.opacite());
        RenderSystem.disableBlend();
    }

    private static ResourceLocation texture(Drawn wanted) {
        ResourceLocation known = DRAWN.get(wanted);
        if (known != null) {
            return known;
        }
        ResourceLocation place = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "pixel_art/" + made++);
        NativeImage image = PICTURES.computeIfAbsent(wanted.picture, PixelArt::read)
                .map(picture -> redraw(picture, wanted)).orElseGet(() -> new NativeImage(wanted.width, wanted.height, true));
        Minecraft.getInstance().getTextureManager().register(place, new DynamicTexture(image));
        DRAWN.put(wanted, place);
        if (DRAWN.size() > KEPT) {
            Iterator<ResourceLocation> oldest = DRAWN.values().iterator();
            Minecraft.getInstance().getTextureManager().release(oldest.next());
            oldest.remove();
        }
        return place;
    }

    private static Optional<NativeImage> read(ResourceLocation picture) {
        try (var stream = Minecraft.getInstance().getResourceManager().open(picture)) {
            return Optional.of(NativeImage.read(stream));
        } catch (IOException e) {
            LogUtils.getLogger().warn("No picture {}", picture, e);
            return Optional.empty();
        }
    }

    private static NativeImage redraw(NativeImage picture, Drawn wanted) {
        NativeImage image = new NativeImage(wanted.width, wanted.height, true);
        float across = (float) picture.getWidth() / wanted.width;
        float down = (float) picture.getHeight() / wanted.height;
        for (int y = 0; y < wanted.height; y++) {
            for (int x = 0; x < wanted.width; x++) {
                image.setPixelRGBA(x, y, pixel(picture, x * across, y * down, across, down, wanted.kind));
            }
        }
        return image;
    }

    /** The mean of what a pixel covers, where what is clear does not count in the colour. */
    private static int pixel(NativeImage picture, float left, float top, float across, float down, Kind kind) {
        int x1 = Math.min((int) left, picture.getWidth() - 1);
        int y1 = Math.min((int) top, picture.getHeight() - 1);
        int x2 = Mth.clamp(Mth.ceil(left + across - 0.01f), x1 + 1, picture.getWidth());
        int y2 = Mth.clamp(Mth.ceil(top + down - 0.01f), y1 + 1, picture.getHeight());
        long red = 0, green = 0, blue = 0, alpha = 0;
        for (int y = y1; y < y2; y++) {
            for (int x = x1; x < x2; x++) {
                int color = picture.getPixelRGBA(x, y);
                int a = FastColor.ABGR32.alpha(color);
                alpha += a;
                red += (long) a * FastColor.ABGR32.red(color);
                green += (long) a * FastColor.ABGR32.green(color);
                blue += (long) a * FastColor.ABGR32.blue(color);
            }
        }
        if (alpha == 0) {
            return 0;
        }
        float opacity = alpha / 255f / ((x2 - x1) * (y2 - y1));
        if (kind == Kind.SIGN) {
            float inked = Math.min(1, opacity * INK);
            opacity = inked < FAINT ? 0 : (float) Mth.ceil(inked * SHADES - 0.5f) / SHADES;
        }
        return FastColor.ABGR32.color(Math.round(255 * opacity), (int) (blue / alpha), (int) (green / alpha), (int) (red / alpha));
    }
}
