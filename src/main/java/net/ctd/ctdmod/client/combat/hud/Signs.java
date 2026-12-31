package net.ctd.ctdmod.client.combat.hud;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;


import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ui.PixelArt;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The signs of the styles and of their techniques, white pictures of {@code textures/gui/combat/sign} named after the style: another style only
 * has to bring its own. Made by {@code tools/ui/signs.py}.
 */
public final class Signs {
    public static final String TECHNIQUE = "_technique";
    public static final String SECRET = "_secret";
    private static final String NONE = "none";
    /** Pixels of a picture. */
    private static final int SIDE = 16;
    private static final Map<String, Optional<ResourceLocation>> KNOWN = new HashMap<>();

    private Signs() {
    }

    /** That of a style, else of its weapon. */
    public static ResourceLocation of(Optional<String> style) {
        return style.flatMap(name -> find(name).or(() -> find(CombatStyles.weapon(name)))).orElseGet(() -> find(NONE).orElseThrow());
    }

    /** That of a technique, else of its style. */
    public static ResourceLocation of(String style, String technique) {
        return find(style + technique).orElseGet(() -> of(Optional.of(style)));
    }

    private static Optional<ResourceLocation> find(String name) {
        return KNOWN.computeIfAbsent(name, path -> Optional.of(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/gui/combat/sign/" + path + ".png"))
                .filter(place -> Minecraft.getInstance().getResourceManager().getResource(place).isPresent()));
    }

    /** Around this side: each pixel of the sign takes a whole number of those of the screen, or its strokes would be uneven. */
    public static void draw(GuiGraphics graphics, ResourceLocation sign, float x, float y, float side, int color) {
        float screen = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float pixel = Math.max(1, Math.round(side * screen / SIDE)) / screen;
        float half = pixel * SIDE / 2;
        graphics.pose().pushPose();
        graphics.pose().translate(Math.round((x - half) * screen) / screen, Math.round((y - half) * screen) / screen, 0);
        graphics.pose().scale(pixel, pixel, 1);
        PixelArt.draw(graphics, sign, PixelArt.Kind.SOFT, 0, 0, SIDE, SIDE, color);
        graphics.pose().popPose();
    }
}
