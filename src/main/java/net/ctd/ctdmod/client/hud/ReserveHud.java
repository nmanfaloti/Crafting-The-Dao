package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.combat.hud.CombatHud;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.data.ReserveQi;
import net.minecraft.Util;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * Réserve de Qi, à droite de la barre d'objets : une fine jauge bleue et ce qu'il reste. Elle n'apparaît que si la
 * réserve est entamée, et s'efface une fois pleine, ou quand l'interface de combat la montre.
 */
public final class ReserveHud {

    private static final int DEMI_BARRE_OBJETS = 91;
    private static final int ECART = 12;
    /** Place de la seconde main ou de l'indicateur d'attaque, quand ils sont de ce côté. */
    private static final int PLACE_PRISE = 26;
    private static final int LARGEUR = 56;
    private static final int MARGE_ECRAN = 8;
    private static final int BAS = 8;
    public static final int BLEU = 0xFF8FC8FF;

    private static final float FONDU_MS = 400;
    private static final float RATTRAPAGE_MS = 180;
    /** Temps passé pleine avant de s'effacer. */
    private static final long PLEINE_MS = 1200;

    private static float affichee = -1;
    private static float opacite;
    private static long derniereImageMs;
    private static long entameeMs = -PLEINE_MS;

    private ReserveHud() {
    }

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight, LocalPlayer player) {
        long maintenant = Util.getMillis();
        float ecoule = Math.min(100, maintenant - derniereImageMs);
        derniereImageMs = maintenant;

        float max = ReserveQi.max(player);
        if (max == 0 || player.isSpectator()) {
            opacite = 0;
            affichee = -1;
            return;
        }
        float valeur = ReserveQi.valeur(player);
        if (valeur < max) {
            entameeMs = maintenant;
        }
        affichee = affichee < 0 ? valeur : valeur + (affichee - valeur) * (float) Math.exp(-ecoule / RATTRAPAGE_MS);
        boolean visible = maintenant - entameeMs < PLEINE_MS && !CombatHud.isShown();
        opacite = Mth.clamp(opacite + (visible ? ecoule : -ecoule) / FONDU_MS, 0, 1);
        if (opacite == 0) {
            return;
        }

        int x = screenWidth / 2 + DEMI_BARRE_OBJETS + ECART + (prise(player, true) ? PLACE_PRISE : 0);
        int y = screenHeight - BAS;
        int largeur = Math.min(LARGEUR, screenWidth - MARGE_ECRAN - x);
        UiSkin.avecOpacite(graphics, (float) Mth.smoothstep(opacite),
            () -> UiSkin.traitFin(graphics, UiSkin.Motif.STAR, x, y, largeur, 2, affichee / max, BLEU));

        // Sous une opacité de 4/255, Minecraft dessine le texte opaque.
        if (opacite > .05F) {
            Font font = Minecraft.getInstance().font;
            Component reste = UiSkin.texte(Component.translatable("hud.ctdmod.reserve", (int) valeur));
            graphics.drawString(font, reste, x, y - 14, UiSkin.fade(UiTheme.TEXT, opacite), true);
        }
    }

    /** La seconde main est à l'opposé de la première, et l'indicateur d'attaque du même côté qu'elle. */
    static boolean prise(LocalPlayer player, boolean droite) {
        HumanoidArm cote = droite ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
        return player.getMainArm() != cote && !player.getOffhandItem().isEmpty()
            || player.getMainArm() == cote
                && Minecraft.getInstance().options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR;
    }
}
