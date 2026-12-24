package net.ctd.ctdmod.client.hud;

import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.CTDClientState;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.vfx.TribulationClient;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.tribulation.Tribulation;
import net.ctd.ctdmod.tribulation.TribulationBlessing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;

/**
 * Affichage discret en haut de l'écran, pendant la méditation et la Tribulation céleste : ce qui se passe, une
 * fine jauge, les pilules qui agissent et l'avancement. Il apparaît en fondu puis s'atténue ; un changement de
 * palier ou de pilule le ravive.
 */
public final class CultivationPanel {

    private static final int LARGEUR_JAUGE = 150;
    private static final int MARGE_ECRAN = 8;
    /** Débordement du voile autour du contenu, où il s'efface. */
    private static final int VOILE_X = 50;
    private static final int VOILE_Y = 12;
    private static final int HAUTEUR = 41;
    private static final int ECART = 10;
    private static final int COTE_ICONE = 8;

    /** Durée d'un fondu complet. */
    private static final float DUREE_FONDU_MS = 900;
    /** Temps passé bien visible avant de s'atténuer. */
    private static final long DUREE_VIVE_MS = 4000;
    private static final float OPACITE_CALME = .55F;

    /** Une pilule qui agit, et son effet. */
    private record Pastille(ItemStack icone, Component texte) {
    }

    private record Contenu(Component titre, float progression, List<Pastille> pastilles, Component statut, Component suite) {
    }

    /** Gardé pendant le fondu de sortie. */
    private Contenu contenu;
    private float opacite;
    private long derniereImageMs;
    private long raviveMs;

    /** Vrai si le panneau remplace en ce moment la petite barre de Qi. */
    public static boolean estActif(LocalPlayer player) {
        return CTDClientState.isMeditating() || TribulationClient.tickLocal() >= 0;
    }

    /**
     * @param qiAffiche Qi animé par {@link QiHudOverlay}, qui rejoint peu à peu le vrai Qi
     */
    public void render(GuiGraphics graphics, int screenWidth, LocalPlayer player, float qiAffiche) {
        long maintenant = System.currentTimeMillis();
        float pas = Math.min(100, maintenant - derniereImageMs) / DUREE_FONDU_MS;
        derniereImageMs = maintenant;

        float cible = 0;
        if (estActif(player)) {
            float tick = TribulationClient.tickLocal();
            Contenu nouveau = tick >= 0 ? tribulation(player, tick) : meditation(player, qiAffiche);
            if (opacite == 0 || contenu == null || !nouveau.titre.equals(contenu.titre)
                || nouveau.pastilles.size() != contenu.pastilles.size()) {
                raviveMs = maintenant;
            }
            contenu = nouveau;
            // Pendant la Tribulation, l'avancement reste bien lisible.
            cible = tick >= 0 || maintenant - raviveMs < DUREE_VIVE_MS ? 1 : OPACITE_CALME;
        }
        opacite = opacite < cible ? Math.min(cible, opacite + pas) : Math.max(cible, opacite - pas);
        if (contenu != null && opacite > 0) {
            dessiner(graphics, screenWidth, contenu, (float) Mth.smoothstep(opacite));
        }
    }

    private static Contenu meditation(LocalPlayer player, float qiAffiche) {
        CultivationData data = player.getData(CTDAttachments.CULTIVATION);
        List<Pastille> pastilles = new ArrayList<>();
        MobEffectInstance accumulation = player.getEffect(CTDMobEffects.ACCUMULATION);
        if (accumulation != null) {
            pastilles.add(new Pastille(CTDItems.ACCUMULATION_PILL.stack(), Component.translatable(
                "hud.ctdmod.panel.accumulation", (int) CTDMobEffects.toPercent(accumulation.getAmplifier()))));
        }
        return new Contenu(
            Component.translatable("hud.ctdmod.panel.meditation", CultivationTier.getDisplayNameForSublevel(data.level())),
            data.maxQi() > 0 ? qiAffiche / data.maxQi() : 0,
            pastilles,
            Component.translatable("hud.ctdmod.panel.qi", abreger(data.qi()), abreger(data.maxQi())),
            suite(data.level()));
    }

    /** Ce qui arrive quand la barre est pleine. */
    private static Component suite(int palier) {
        if (palier >= CultivationSettings.MAX_SUBLEVEL) {
            return Component.empty();
        }
        int royaume = CultivationTier.getTierIndexFromSublevel(palier + 1);
        if (royaume > CultivationTier.getTierIndexFromSublevel(palier) && royaume == CultivationSettings.TIER_TRIBULATION) {
            return Component.translatable("hud.ctdmod.panel.next_tribulation").withColor(UiTheme.WARNING & 0xFFFFFF);
        }
        return Component.translatable("hud.ctdmod.panel.next", CultivationTier.getDisplayNameForSublevel(palier + 1));
    }

    private static Contenu tribulation(LocalPlayer player, float tick) {
        TribulationBlessing benediction = TribulationClient.benedictionLocale();
        List<Pastille> pastilles = new ArrayList<>();
        if (benediction.damageReduction() > 0) {
            pastilles.add(new Pastille(CTDItems.CELESTIAL_PROTECTION_PILL_1.stack(),
                Component.translatable("hud.ctdmod.panel.protection", (int) (benediction.damageReduction() * 100 + .01F))));
        }
        if (benediction.resistChance() > 0) {
            pastilles.add(new Pastille(CTDItems.BREAKTHROUGH_PILL_1.stack(),
                Component.translatable("hud.ctdmod.panel.breakthrough", (int) (benediction.resistChance() * 100 + .01F))));
        }

        int coups = tick >= Tribulation.TICK_CHATIMENT ? 1 : 0;
        for (int eclair : Tribulation.ECLAIRS_FRAPPANTS) {
            if (tick >= Tribulation.TICKS_FOUDRE[eclair]) {
                coups++;
            }
        }
        int royaume = CultivationTier.getTierIndexFromSublevel(player.getData(CTDAttachments.CULTIVATION).level());
        return new Contenu(
            Component.translatable("hud.ctdmod.panel.tribulation", royaume),
            tick / Tribulation.TICK_CHATIMENT,
            pastilles,
            Component.translatable("hud.ctdmod.panel.strikes", coups, Tribulation.ECLAIRS_FRAPPANTS.length + 1),
            Component.empty());
    }

    private static void dessiner(GuiGraphics graphics, int screenWidth, Contenu c, float alpha) {
        Font font = Minecraft.getInstance().font;
        Component titre = UiSkin.titre(c.titre);
        Component statut = UiSkin.texte(c.statut);
        Component suite = UiSkin.texte(c.suite);

        int largeurBas = font.width(statut);
        for (Pastille p : c.pastilles) {
            largeurBas += ECART + largeur(font, p);
        }
        int largeur = Math.max(LARGEUR_JAUGE, Math.max(Math.max(font.width(titre), font.width(suite)), largeurBas));

        // Petit écran ou grande échelle d'interface : tout rétrécit, rien ne déborde.
        float echelle = Math.min(1, (screenWidth - 2F * MARGE_ECRAN) / largeur);
        graphics.pose().pushPose();
        graphics.pose().translate(screenWidth / 2F, MARGE_ECRAN, 0);
        graphics.pose().scale(echelle, echelle, 1);

        UiSkin.voile(graphics, -largeur / 2 - VOILE_X, -VOILE_Y, largeur + 2 * VOILE_X, HAUTEUR + 2 * VOILE_Y, alpha);
        UiSkin.jauge(graphics, -LARGEUR_JAUGE / 2, 13, LARGEUR_JAUGE, 2, c.progression, alpha);
        // Sous une opacité de 4/255, Minecraft dessine le texte opaque.
        if (alpha > .05F) {
            graphics.drawString(font, titre, -font.width(titre) / 2, 0, couleur(UiTheme.TEXT, alpha), false);
            graphics.drawString(font, suite, -font.width(suite) / 2, 31, couleur(UiTheme.TEXT_HINT, alpha), false);
            int x = -largeurBas / 2;
            graphics.drawString(font, statut, x, 20, couleur(UiTheme.TEXT_HINT, alpha), false);
            x += font.width(statut);
            for (Pastille p : c.pastilles) {
                x += ECART;
                pastille(graphics, font, p, x, 20, alpha);
                x += largeur(font, p);
            }
        }
        graphics.pose().popPose();
    }

    private static int largeur(Font font, Pastille p) {
        return COTE_ICONE + 3 + font.width(UiSkin.texte(p.texte));
    }

    private static void pastille(GuiGraphics graphics, Font font, Pastille p, int x, int y, float alpha) {
        // Un objet ne se dessine pas en transparence : il apparaît au milieu du fondu.
        if (alpha > .5F) {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(COTE_ICONE / 16F, COTE_ICONE / 16F, COTE_ICONE / 16F);
            graphics.renderItem(p.icone, 0, 0);
            graphics.pose().popPose();
        }
        graphics.drawString(font, UiSkin.texte(p.texte), x + COTE_ICONE + 3, y, couleur(UiTheme.TEXT_TITLE, alpha), false);
    }

    private static int couleur(int rgb, float alpha) {
        return rgb & 0xFFFFFF | (int) (alpha * 255) << 24;
    }

    /** Nombre court : 950, 12.3k, 4.5M... Tronqué, jamais arrondi : un Qi presque plein ne s'affiche pas plein. */
    static String abreger(float valeur) {
        String[] unites = {"", "k", "M", "G", "T", "P", "E"};
        double v = valeur;
        int i = 0;
        while (v >= 1000 && i < unites.length - 1) {
            v /= 1000;
            i++;
        }
        if (i == 0) {
            return Integer.toString((int) v);
        }
        long dixiemes = (long) (v * 10);
        return dixiemes / 10 + "." + dixiemes % 10 + unites[i];
    }
}
