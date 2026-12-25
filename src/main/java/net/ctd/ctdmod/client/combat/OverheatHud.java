package net.ctd.ctdmod.client.combat;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;

import net.ctd.ctdmod.combat.CombatQi;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** The edge of the screen trembles while the Qi of the player runs out: see {@link CombatQi#isOverheated}. */
public final class OverheatHud {
    private static final ResourceLocation EDGE = ResourceLocation.withDefaultNamespace("textures/misc/vignette.png");
    /** Seconds to come and to go. */
    private static final float FADE = 0.5f;
    /** Pixels it moves by. */
    private static final float SHAKE = 3;
    private static final int MARGIN = 6;

    private static float shown;
    private static long last;

    private OverheatHud() {
    }

    public static void render(GuiGraphics graphics, int width, int height, Player player) {
        long now = Util.getMillis();
        float passed = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        shown = Mth.clamp(shown + (CombatQi.isOverheated(player) && CombatControls.isFighting(player) ? passed : -passed) / FADE, 0, 1);
        if (shown <= 0) {
            return;
        }
        float time = (now % 100_000) / 1000f;
        float beat = shown * (0.42f + 0.12f * Mth.sin(time * 7));
        // the texture is dark where it has to be seen: it takes from the green and the blue only
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        graphics.pose().pushPose();
        graphics.pose().translate(SHAKE * Mth.sin(time * 41) * shown, SHAKE * Mth.cos(time * 53) * shown, 0);
        graphics.setColor(beat * 0.25f, beat, beat, 1);
        graphics.blit(EDGE, -MARGIN, -MARGIN, 0, 0, 0, width + 2 * MARGIN, height + 2 * MARGIN, width + 2 * MARGIN, height + 2 * MARGIN);
        graphics.setColor(1, 1, 1, 1);
        graphics.pose().popPose();
        RenderSystem.defaultBlendFunc();
    }
}
