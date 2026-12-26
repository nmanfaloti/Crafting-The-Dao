package net.ctd.ctdmod.client.formation;

import javax.annotation.Nullable;

import com.mojang.blaze3d.systems.RenderSystem;

import net.ctd.ctdmod.client.render.formation.FormationVertices;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** One of the places for runes of a formation, with the sign of its rune if it has one. */
public final class RuneSlotView extends UiElement {
    static final int SIZE = 20;

    @Nullable
    private final ResourceLocation sign;

    private RuneSlotView(@Nullable ResourceLocation sign) {
        this.sign = sign;
        size(SIZE, SIZE);
    }

    public static RuneSlotView empty() {
        return new RuneSlotView(null);
    }

    /** @param works whether the formation uses the rune, which is then lit */
    public static RuneSlotView of(ResourceKey<FormationRune> rune, boolean works) {
        return new RuneSlotView(FormationVertices.formationTexture(
                rune.location().withPath(path -> "rune_" + path + (works ? "_lit" : "_ink"))));
    }

    @Override
    public void render(UiContext context) {
        UiTheme.drawFrame(context.graphics(), x(), y(), SIZE, SIZE, UiTheme.SLOT_BORDER, UiTheme.SLOT_BACKGROUND);
        if (sign != null) {
            RenderSystem.enableBlend();
            context.graphics().blit(sign, x() + 1, y() + 1, 0, 0, SIZE - 2, SIZE - 2, SIZE - 2, SIZE - 2);
            RenderSystem.disableBlend();
        }
    }
}
