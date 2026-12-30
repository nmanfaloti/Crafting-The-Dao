package net.ctd.ctdmod.client.combat.hud;

import java.util.List;

import net.ctd.ctdmod.client.CTDClientState;
import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** The interface of a fight: it comes with the first blow, takes the place of the bars of the game, and leaves a while after the last one. */
public final class CombatHud {
    private static final float FADE_MS = 300;
    /** Half of the screen under which the techniques go over the bars. */
    private static final int NARROW = 202;
    /** How much higher goes what is shown over it. */
    private static final int RAISES = 14;
    private static final int VEIL_WIDTH = 330;
    private static final int VEIL_HEIGHT = 62;
    private static final int VEIL_TOP = 74;

    private static final List<HudPart> PARTS = List.of(new LifePart(), new QiPart(), new PosturePart(), new SignPart(), new TechniquesPart(), new SkillsPart(), new NeedsPart(), new ToxicityPart(), new MasteryPart());

    private static float shown;
    private static long last;

    private CombatHud() {
    }

    public static boolean isShown() {
        return shown > 0;
    }

    /** What the other displays over the hotbar go up by, to leave it its place. */
    public static int raise() {
        return isShown() ? Math.round(RAISES * shown) + VanillaBars.lift() : VanillaBars.over();
    }

    /** To call before all that asks whether it is shown. */
    public static void render(GuiGraphics graphics, int width, int height, LocalPlayer player, float partialTick) {
        long now = Util.getMillis();
        float passed = Math.min(1, (now - last) / FADE_MS);
        last = now;
        shown = Mth.clamp(shown + (wanted(player) ? passed : -passed), 0, 1);
        if (!isShown()) {
            return;
        }
        float alpha = (float) Mth.smoothstep(shown);
        int bottom = height - VanillaBars.lift();
        UiSkin.voile(graphics, (width - VEIL_WIDTH) / 2, bottom - VEIL_TOP, VEIL_WIDTH, VEIL_HEIGHT, 0.8f * alpha);
        HudPart.Frame frame = new HudPart.Frame(graphics, player, width / 2, bottom, width / 2 < NARROW, alpha, partialTick);
        PARTS.forEach(part -> part.draw(frame));
    }

    private static boolean wanted(LocalPlayer player) {
        return ClientConfig.COMBAT_HUD.get() && (FightWatch.isFighting() || QiShortage.isTold()) && player.isAlive() && !player.isSpectator() && !CTDClientState.isMeditating();
    }
}
