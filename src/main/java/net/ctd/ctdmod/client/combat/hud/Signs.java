package net.ctd.ctdmod.client.combat.hud;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.mojang.blaze3d.systems.RenderSystem;

import net.ctd.ctdmod.CTDMod;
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

    public static void draw(GuiGraphics graphics, ResourceLocation sign, float x, float y, float side, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x - side / 2, y - side / 2, 0);
        graphics.pose().scale(side, side, 1);
        RenderSystem.enableBlend();
        graphics.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, (color >>> 24) / 255f);
        graphics.blit(sign, 0, 0, 1, 1, 0, 0, 1, 1, 1, 1);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }
}
