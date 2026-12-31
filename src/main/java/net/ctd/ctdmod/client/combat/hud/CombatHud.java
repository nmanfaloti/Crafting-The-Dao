package net.ctd.ctdmod.client.combat.hud;

import java.util.List;

import net.ctd.ctdmod.client.CTDClientState;
import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/**
 * Life, Qi and needs around the sign of the style, at the same place at all times. A fight only adds to it: posture, skills, techniques. They come
 * with the first blow and leave a while after the last one.
 */
public final class CombatHud {
    private static final float FADE_MS = 300;
    /** Half of the screen under which the techniques go over the bars. */
    private static final int NARROW = 202;
    /** How much higher goes what is shown over it. */
    private static final int RAISES = 18;
    private static final int VEIL_WIDTH = 330;
    private static final int VEIL_HEIGHT = 62;
    private static final int VEIL_TOP = 74;

    private static final float CALM_VEIL = 0.5f;
    private static final float FIGHT_VEIL = 0.8f;

    private static final List<HudPart> ALWAYS = List.of(new LifePart(), new QiPart(), new SignPart(), new NeedsPart(), new ToxicityPart());
    private static final List<HudPart> CALM = List.of(new ExperiencePart());
    private static final List<HudPart> FIGHT = List.of(new PosturePart(), new StyleNamePart(), new TechniquesPart(), new SkillsPart(), new MasteryPart());

    /** How far what a fight adds is there, and all of it. */
    private static float fight;
    private static float shown;
    private static long last;

    private CombatHud() {
    }

    public static boolean isShown() {
        return shown > 0;
    }

    /** Whether what a fight adds is there too. */
    public static boolean showsFight() {
        return fight > 0;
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
        fight = Mth.clamp(fight + (isFightWanted(player) ? passed : -passed), 0, 1);
        shown = isCalmWanted(player) ? 1 : fight;
        if (!isShown()) {
            return;
        }
        float alpha = (float) Mth.smoothstep(shown);
        float added = (float) Mth.smoothstep(fight);
        int bottom = height - VanillaBars.lift();
        UiSkin.voile(graphics, (width - VEIL_WIDTH) / 2, bottom - VEIL_TOP, VEIL_WIDTH, VEIL_HEIGHT, Mth.lerp(added, CALM_VEIL, FIGHT_VEIL) * alpha);
        draw(ALWAYS, new HudPart.Frame(graphics, player, width / 2, bottom, width / 2 < NARROW, alpha, partialTick));
        if (showsFight()) {
            draw(FIGHT, new HudPart.Frame(graphics, player, width / 2, bottom, width / 2 < NARROW, added, partialTick));
        } else {
            draw(CALM, new HudPart.Frame(graphics, player, width / 2, bottom, width / 2 < NARROW, alpha, partialTick));
        }
    }

    private static void draw(List<HudPart> parts, HudPart.Frame frame) {
        parts.forEach(part -> part.draw(frame));
    }

    /** Out of a fight, for who can be hurt. */
    private static boolean isCalmWanted(LocalPlayer player) {
        Minecraft minecraft = Minecraft.getInstance();
        return ClientConfig.BODY_BARS.get() && !ClientConfig.KEEP_VANILLA_BARS.get() && minecraft.getCameraEntity() == player && minecraft.gameMode != null && minecraft.gameMode.canHurtPlayer();
    }

    private static boolean isFightWanted(LocalPlayer player) {
        return ClientConfig.COMBAT_HUD.get() && (FightWatch.isFighting() || QiShortage.isTold()) && player.isAlive() && !player.isSpectator() && !CTDClientState.isMeditating();
    }
}
