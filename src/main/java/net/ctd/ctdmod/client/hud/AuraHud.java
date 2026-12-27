package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.alchemy.flame.FlameTargets;
import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.pouvoir.AuraSuppression;
import net.ctd.ctdmod.pouvoir.Pouvoirs;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * L'{@link AuraSuppression}, à gauche de la barre d'objets : deux cercles et le nombre de créatures qu'elle retient. Rien
 * quand elle n'agit sur personne. Un joueur ennemi n'y est pas compté : seul le serveur sait qui se bat contre qui.
 */
public final class AuraHud {
    private static final int DEMI_BARRE_OBJETS = 91;
    private static final int ECART = 14;
    /** Place de la seconde main ou de l'indicateur d'attaque, quand ils sont de ce côté. */
    private static final int PLACE_PRISE = 26;
    private static final int BAS = 11;
    private static final float RAYON = 7;
    private static final int LUMIERE = 0xFFC9B4FF;
    private static final float FONDU_MS = 400;
    /** Temps d'une onde, du centre au bord. */
    private static final int ONDE_MS = 2400;
    private static final int TICKS_ENTRE_COMPTES = 10;

    private static boolean agit;
    private static int retenus;
    private static int dernierTick;
    private static float opacite;
    private static long derniereImageMs;

    private AuraHud() {
    }

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight, LocalPlayer player) {
        long maintenant = Util.getMillis();
        float ecoule = Math.min(100, maintenant - derniereImageMs);
        derniereImageMs = maintenant;
        if (Math.abs(player.tickCount - dernierTick) >= TICKS_ENTRE_COMPTES) {
            dernierTick = player.tickCount;
            int compte = compter(player);
            // Le dernier nombre reste écrit pendant que le signe s'efface.
            agit = compte > 0;
            retenus = agit ? compte : retenus;
        }
        opacite = Mth.clamp(opacite + (agit ? ecoule : -ecoule) / FONDU_MS, 0, 1);
        // Sous une opacité de 4/255, Minecraft dessine le texte opaque.
        if (opacite <= .05F) {
            return;
        }
        int x = screenWidth / 2 - DEMI_BARRE_OBJETS - ECART - (ReserveHud.prise(player, false) ? PLACE_PRISE : 0);
        int y = screenHeight - BAS;
        RoundPainter cercles = new RoundPainter(graphics, x, y);
        float onde = maintenant % ONDE_MS / (float) ONDE_MS;
        int clair = UiSkin.fade(LUMIERE, opacite);
        cercles.band(RAYON, RAYON + .7F, 0, 1, clair, clair);
        cercles.arc(RAYON * onde, .7F, 0, 1, UiSkin.fade(LUMIERE, opacite * (1 - onde)));
        cercles.band(0, 1.6F, 0, 1, clair, clair);
        cercles.finish();
        Font font = Minecraft.getInstance().font;
        Component nombre = UiSkin.texte(Component.literal(Integer.toString(retenus)));
        graphics.drawString(font, nombre, x - (int) RAYON - 4 - font.width(nombre), y - 4, UiSkin.fade(UiTheme.TEXT, opacite), true);
    }

    private static int compter(LocalPlayer player) {
        if (!player.isAlive() || player.isSpectator() || !Pouvoirs.aAtteint(player, CultivationTier.DAO_REFINEMENT)) {
            return 0;
        }
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(AuraSuppression.RAYON),
            autre -> !(autre instanceof Player) && autre.closerThan(player, AuraSuppression.RAYON) && FlameTargets.isFoe(player, autre)).size();
    }
}
