package net.ctd.ctdmod.client.hud;

import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.CTDClientState;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.ctd.ctdmod.client.vfx.TribulationClient;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.tribulation.Tribulation;
import net.ctd.ctdmod.tribulation.TribulationBlessing;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;

/**
 * Affichage discret en haut de l'écran, pendant la méditation et la Tribulation céleste : ce qui se passe, une
 * fine jauge, les pilules qui agissent et l'avancement. Il se déplie depuis le milieu de la jauge puis s'atténue ; un
 * changement de palier ou de pilule le ravive. La vie de la jauge est dans {@link JaugeQi}.
 */
public final class CultivationPanel {

    private static final int LARGEUR_JAUGE = 150;
    private static final int MARGE_ECRAN = 8;
    /** Débordement du voile autour du contenu, où il s'efface. */
    private static final int VOILE_X = 50;
    private static final int VOILE_Y = 12;
    private static final int HAUTEUR = 30;
    private static final int Y_JAUGE = 13;
    private static final int ECART = 10;
    private static final int COTE_ICONE = 8;

    private static final float DEPLIAGE_MS = 1400;
    private static final float REPLIAGE_MS = 650;
    private static final float DUREE_FONDU_MS = 900;
    /** Pour que l'ancien titre laisse la place au nouveau. */
    private static final float DUREE_TITRE_MS = 900;
    /** Chemin d'un texte qui arrive ou qui part. */
    private static final int GLISSE = 5;
    /** Temps passé bien visible avant de s'atténuer. */
    private static final long DUREE_VIVE_MS = 4000;
    private static final float OPACITE_CALME = .55F;

    /** Une pilule qui agit, et son effet. */
    private record Pastille(ItemStack icone, Component texte) {
    }

    /** @param progression de la Tribulation ; négative en méditation, où {@link JaugeQi} suit le Qi */
    private record Contenu(Component titre, float progression, List<Pastille> pastilles, Component statut) {
    }

    private final JaugeQi jauge = new JaugeQi();
    /** Gardé pendant le repliage. */
    private Contenu contenu;
    private Component ancienTitre;
    /** De 0 (rien) à 1 (tout est en place). */
    private float depliage;
    /** 1 : bien visible ; {@link #OPACITE_CALME} : en retrait. */
    private float vivacite;
    private long derniereImageMs;
    private long raviveMs;
    private long titreMs;

    /** Vrai si le panneau remplace en ce moment la petite barre de Qi. */
    public static boolean estActif(LocalPlayer player) {
        return CTDClientState.isMeditating() || TribulationClient.tickLocal() >= 0;
    }

    public void render(GuiGraphics graphics, int screenWidth, LocalPlayer player) {
        long maintenant = Util.getMillis();
        float ecoule = Math.min(100, maintenant - derniereImageMs);
        derniereImageMs = maintenant;

        float tick = TribulationClient.tickLocal();
        boolean actif = estActif(player);
        if (actif) {
            CultivationData data = player.getData(CTDAttachments.CULTIVATION);
            jauge.suivre(data, ecoule);
            Contenu nouveau = tick >= 0 ? tribulation(player, tick) : meditation(player, data);
            if (depliage == 0 || contenu == null) {
                raviveMs = maintenant;
                ancienTitre = null;
                vivacite = 1;
            } else if (!nouveau.titre.equals(contenu.titre)) {
                raviveMs = maintenant;
                titreMs = maintenant;
                ancienTitre = contenu.titre;
            } else if (nouveau.pastilles.size() != contenu.pastilles.size()) {
                raviveMs = maintenant;
            }
            contenu = nouveau;
        }
        depliage = Mth.clamp(depliage + (actif ? ecoule / DEPLIAGE_MS : -ecoule / REPLIAGE_MS), 0, 1);
        // Pendant la Tribulation, l'avancement reste bien lisible.
        float cible = tick >= 0 || maintenant - raviveMs < DUREE_VIVE_MS ? 1 : OPACITE_CALME;
        float pas = ecoule / DUREE_FONDU_MS;
        vivacite = vivacite < cible ? Math.min(cible, vivacite + pas) : Math.max(cible, vivacite - pas);

        if (depliage == 0) {
            contenu = null;
            jauge.oublier();
        } else if (contenu != null) {
            dessiner(graphics, screenWidth, player, contenu, maintenant);
        }
    }

    /** Avancement adouci d'une étape du dépliage, qui commence et finit à ces instants (de 0 à 1). */
    private float etape(float debut, float fin) {
        return (float) Mth.smoothstep(Mth.clamp((depliage - debut) / (fin - debut), 0, 1));
    }

    private Contenu meditation(LocalPlayer player, CultivationData data) {
        List<Pastille> pastilles = new ArrayList<>();
        MobEffectInstance accumulation = player.getEffect(CTDMobEffects.ACCUMULATION);
        if (accumulation != null) {
            pastilles.add(new Pastille(CTDItems.ACCUMULATION_PILL.stack(), Component.translatable(
                "hud.ctdmod.panel.accumulation", (int) CTDMobEffects.toPercent(accumulation.getAmplifier()))));
        }
        return new Contenu(
            Component.translatable("hud.ctdmod.panel.meditation", CultivationTier.getDisplayNameForSublevel(data.level())),
            -1,
            pastilles,
            Component.translatable("hud.ctdmod.panel.qi", abreger(jauge.compte()), abreger(data.maxQi())));
    }

    /** Vrai si remplir la barre attirera la Tribulation. */
    private static boolean menace(int palier) {
        return palier == (CultivationSettings.TIER_TRIBULATION - 1) * CultivationSettings.PALIERS_PER_TIER;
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
            Component.translatable("hud.ctdmod.panel.strikes", coups, Tribulation.ECLAIRS_FRAPPANTS.length + 1));
    }

    private void dessiner(GuiGraphics graphics, int screenWidth, LocalPlayer player, Contenu c, long maintenant) {
        Font font = Minecraft.getInstance().font;
        Component titre = UiSkin.titre(c.titre);
        Component statut = UiSkin.texte(c.statut);

        int largeurBas = font.width(statut);
        for (Pastille p : c.pastilles) {
            largeurBas += ECART + largeur(font, p);
        }
        int largeur = Math.max(LARGEUR_JAUGE, Math.max(font.width(titre), largeurBas));

        // Petit écran ou grande échelle d'interface : tout rétrécit, rien ne déborde.
        float echelle = Math.min(1, (screenWidth - 2F * MARGE_ECRAN) / largeur);
        graphics.pose().pushPose();
        graphics.pose().translate(screenWidth / 2F, MARGE_ECRAN, 0);
        graphics.pose().scale(echelle, echelle, 1);

        float voile = etape(0, .5F);
        int largeurVoile = Math.round((largeur + 2 * VOILE_X) * Mth.lerp(voile, .5F, 1));
        UiSkin.voile(graphics, -largeurVoile / 2, -VOILE_Y, largeurVoile, HAUTEUR + 2 * VOILE_Y, voile * vivacite);

        float ouverture = etape(.1F, .7F);
        if (ouverture > 0 && c.progression < 0) {
            int palier = player.getData(CTDAttachments.CULTIVATION).level();
            jauge.dessiner(graphics, Y_JAUGE, LARGEUR_JAUGE, ouverture, MeditationClient.souffle(), menace(palier), vivacite);
        } else if (ouverture > 0) {
            UiSkin.jauge(graphics, -LARGEUR_JAUGE * ouverture / 2, Y_JAUGE, LARGEUR_JAUGE * ouverture, 2, c.progression, 14, vivacite * ouverture);
        }

        float entree = etape(.35F, .85F);
        // L'ancien titre s'efface d'abord, puis le nouveau arrive en or et reprend sa couleur.
        float passage = ancienTitre == null ? 2 : 2 * Mth.clamp((maintenant - titreMs) / DUREE_TITRE_MS, 0, 1);
        if (passage < 1) {
            float depart = (float) Mth.smoothstep(passage);
            ecrire(graphics, font, UiSkin.titre(ancienTitre), -GLISSE * depart, UiTheme.TEXT, entree * (1 - depart) * vivacite);
        } else {
            float arrivee = (float) Mth.smoothstep(passage - 1);
            ecrire(graphics, font, titre, GLISSE * (1 - entree * arrivee), FastColor.ARGB32.lerp(arrivee, UiTheme.PROGRESS, UiTheme.TEXT),
                entree * arrivee * vivacite);
        }

        float bas = etape(.5F, 1);
        float alpha = bas * vivacite;
        // Sous une opacité de 4/255, Minecraft dessine le texte opaque.
        if (alpha > .05F) {
            graphics.pose().translate(0, -GLISSE * (1 - bas), 0);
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

    private static void ecrire(GuiGraphics graphics, Font font, Component texte, float y, int couleur, float alpha) {
        if (alpha > .05F) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, y, 0);
            graphics.drawString(font, texte, -font.width(texte) / 2, 0, couleur(couleur, alpha), false);
            graphics.pose().popPose();
        }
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
    public static String abreger(float valeur) {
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
