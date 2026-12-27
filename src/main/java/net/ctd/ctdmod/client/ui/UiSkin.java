package net.ctd.ctdmod.client.ui;

import java.util.Locale;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.NeoForgeRenderTypes;

/**
 * Habillage discret du mod : pan de ciel nocturne aux bords fondus, étoiles, fine jauge lumineuse et polices.
 * Les textures viennent de {@code tools/ui/panneau.py}.
 */
public final class UiSkin {

    private static final ResourceLocation VOILE = texture("veil");
    private static final ResourceLocation JAUGE_RAIL = texture("gauge_rail");
    private static final ResourceLocation JAUGE_QI = texture("gauge_fill");
    private static final ResourceLocation AURA = texture("aura");
    private static final ResourceLocation TRAIT = texture("line_fill");
    private static final ResourceLocation LUEUR = texture("glow");
    /** Taille du voile d'un panneau et de ses bords fondus. */
    private static final int COTE_VOILE = 48;
    private static final int BORD_VOILE = 16;
    /** Débordement du voile d'un panneau, où il s'efface. */
    private static final int DEBORD = 16;
    /** Largeur du fondu à l'écran. */
    private static final int FONDU = 30;

    /** Côté du signe à la pointe d'une jauge. */
    private static final int POINTE = 14;
    /** Une étoile du fond pour tant de pixels. */
    private static final int CIEL_PAR_ETOILE = 700;
    private static final int BRAISES = 12;

    /** Ce qui vit derrière un panneau : le ciel étoilé de la cultivation, la suie et les braises de l'alchimie, ou rien que la nuit. */
    public enum Fond {
        CIEL(texture("veil_panel")), ALCHIMIE(texture("veil_alchemy")), NUIT(texture("veil_panel"));

        private final ResourceLocation voile;

        Fond(ResourceLocation voile) {
            this.voile = voile;
        }
    }

    /** Ce qui brille au bout d'une jauge. */
    @FunctionalInterface
    public interface Pointe {
        void dessiner(GuiGraphics graphics, float x, float y, int couleur);
    }

    /** Signes blancs, teintés au dessin. */
    public enum Motif implements Pointe {
        STAR, GLOW, CAPSULE, CAPSULE_FILL, LEAF, ESSENCES, PILL, CAULDRON, FROST, POT, SHIELD, TOXIC_PILL, DANGER, LOCK;

        private final ResourceLocation texture = texture(name().toLowerCase(Locale.ROOT));

        @Override
        public void dessiner(GuiGraphics graphics, float x, float y, int couleur) {
            motif(graphics, this, x, y, POINTE, POINTE, couleur);
        }
    }

    /**
     * Une version de chaque police par échelle d'interface (1 à 8) : les lettres vectorielles sont converties en
     * pixels à leur taille exacte à l'écran, donc toujours nettes.
     */
    private static final ResourceLocation[] POLICE_TITRE = polices("hud_title");
    private static final ResourceLocation[] POLICE_GRAND_TITRE = polices("hud_heading");
    private static final ResourceLocation[] POLICE_PAGE = polices("hud_page");
    private static final ResourceLocation[] POLICE_NOTE_DE_PAGE = polices("hud_page_note");
    private static final ResourceLocation[] POLICE_TEXTE = polices("hud_text");
    private static final ResourceLocation[] POLICE_NOTE = polices("hud_note");
    private static final ResourceLocation[] POLICE_NOMBRE = polices("hud_value");
    private static final ResourceLocation[] POLICE_NOMBRE_MOYEN = polices("hud_medium");
    private static final ResourceLocation[] POLICE_PETIT_NOMBRE = polices("hud_small");

    /** Opacité de tout ce qui se dessine dans {@link #avecOpacite}. */
    private static float opacite = 1;
    /** Agrandissement de ce qui se dessine dans {@link #avecEchelle}. */
    private static float agrandissement = 1;

    private UiSkin() {
    }

    private static ResourceLocation id(String chemin) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, chemin);
    }

    private static ResourceLocation[] polices(String nom) {
        ResourceLocation[] polices = new ResourceLocation[8];
        for (int i = 0; i < polices.length; i++) {
            polices[i] = id(nom + "_" + (i + 1));
        }
        return polices;
    }

    private static ResourceLocation selonEchelle(ResourceLocation[] polices) {
        int echelle = (int) Math.ceil(Minecraft.getInstance().getWindow().getGuiScale() * agrandissement - .01);
        return polices[Mth.clamp(echelle, 1, polices.length) - 1];
    }

    private static ResourceLocation texture(String nom) {
        return id("textures/gui/cultivation/" + nom + ".png");
    }

    /** Met un texte dans la police des titres. */
    public static MutableComponent titre(Component texte) {
        return texte.copy().withStyle(style -> style.withFont(selonEchelle(POLICE_TITRE)));
    }

    /** Met un texte dans la police des titres, en plus grand. */
    public static MutableComponent grandTitre(Component texte) {
        return texte.copy().withStyle(style -> style.withFont(selonEchelle(POLICE_GRAND_TITRE)));
    }

    /** Met un texte dans la police des titres, pour le nom de toute une page. */
    public static MutableComponent titreDePage(Component texte) {
        return texte.copy().withStyle(style -> style.withFont(selonEchelle(POLICE_PAGE)));
    }

    /** Met un texte dans la police courante, pour les explications de toute une page. */
    public static MutableComponent noteDePage(Component texte) {
        return texte.copy().withStyle(style -> style.withFont(selonEchelle(POLICE_NOTE_DE_PAGE)));
    }

    /** Met un texte dans la police courante, en petit. */
    public static MutableComponent note(Component texte) {
        return texte.copy().withStyle(style -> style.withFont(selonEchelle(POLICE_NOTE)));
    }

    /** Met un nombre dans la police des titres, pour une valeur à lire d'un coup d'œil. */
    public static MutableComponent nombre(Component texte) {
        return texte.copy().withStyle(style -> style.withFont(selonEchelle(POLICE_NOMBRE)));
    }

    /** Le même, un peu plus petit, pour une valeur secondaire. */
    public static MutableComponent nombreMoyen(Component texte) {
        return texte.copy().withStyle(style -> style.withFont(selonEchelle(POLICE_NOMBRE_MOYEN)));
    }

    /** Le même en petit, pour ce qui l'accompagne. */
    public static MutableComponent petitNombre(Component texte) {
        return texte.copy().withStyle(style -> style.withFont(selonEchelle(POLICE_PETIT_NOMBRE)));
    }

    /** Met un texte dans la police courante de l'habillage. */
    public static MutableComponent texte(Component texte) {
        return texte.copy().withStyle(style -> style.withFont(selonEchelle(POLICE_TEXTE)));
    }

    /** Opacité du fondu en cours, pour ce qui se dessine sans passer par ici. */
    public static float opacite() {
        return opacite;
    }

    /** Dessine une page agrandie, d'un facteur qui peut ne pas être entier : ses lettres restent nettes. */
    public static void avecEchelle(GuiGraphics graphics, float facteur, Runnable dessin) {
        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().scale(facteur, facteur, 1);
        agrandissement = facteur;
        NeoForgeRenderTypes.enableTextTextureLinearFiltering = true;
        dessin.run();
        graphics.flush();
        NeoForgeRenderTypes.enableTextTextureLinearFiltering = false;
        agrandissement = 1;
        graphics.pose().popPose();
    }

    /** Dessine des éléments avec une opacité commune, pour un fondu ; peut s'imbriquer. */
    public static void avecOpacite(GuiGraphics graphics, float alpha, Runnable dessin) {
        float avant = opacite;
        opacite = avant * Mth.clamp(alpha, 0, 1);
        // Presque invisible : rien, plutôt qu'un objet qui resterait opaque.
        if (opacite > .02F) {
            graphics.setColor(1, 1, 1, opacite);
            dessin.run();
        }
        opacite = avant;
        graphics.setColor(1, 1, 1, opacite);
    }

    /** Fond d'un panneau : le même voile, plein au centre, qui déborde un peu et s'efface. */
    public static void voilePanneau(GuiGraphics graphics, Fond fond, int x, int y, int largeur, int hauteur) {
        int x0 = x - DEBORD;
        int y0 = y - DEBORD;
        int l = largeur + 2 * DEBORD;
        int h = hauteur + 2 * DEBORD;
        int bx = Math.min(FONDU, l / 2);
        int by = Math.min(FONDU, h / 2);
        int[] dx = {0, bx, l - bx, l};
        int[] dy = {0, by, h - by, h};
        teindre(graphics, 0xFFFFFFFF);
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if (dx[i + 1] > dx[i] && dy[j + 1] > dy[j]) {
                    graphics.blit(fond.voile, x0 + dx[i], y0 + dy[j], dx[i + 1] - dx[i], dy[j + 1] - dy[j],
                        i * BORD_VOILE, j * BORD_VOILE, BORD_VOILE, BORD_VOILE, COTE_VOILE, COTE_VOILE);
                }
            }
        }
        finir(graphics);
        switch (fond) {
            case CIEL -> ciel(graphics, x, y, largeur, hauteur, 1);
            case ALCHIMIE -> braises(graphics, x, y, largeur, hauteur);
            case NUIT -> { }
        }
    }

    /** Braises qui montent du bas du panneau et s'éteignent. */
    private static void braises(GuiGraphics graphics, int x, int y, int largeur, int hauteur) {
        for (int i = 0; i < BRAISES; i++) {
            int periode = 3400 + 530 * (i % 5);
            float vie = Mth.frac(Util.getMillis() % periode / (float) periode + i * .618034F);
            float px = Mth.frac(.13F + i * .7548777F) * largeur + 4 * onde(2900 + 410 * (i % 3), i * .37F);
            float eclat = .75F * Mth.sin(vie * Mth.PI);
            int couleur = FastColor.ARGB32.lerp(vie, 0xFFFFC860, 0xFFE0482F) & 0xFFFFFF;
            motif(graphics, Motif.GLOW, x + px, y + hauteur + 8 - vie * (hauteur + 12), 5, 5, (int) (255 * eclat) << 24 | couleur);
        }
    }

    /** Étoiles lointaines qui scintillent, toujours aux mêmes endroits. */
    private static void ciel(GuiGraphics graphics, int x, int y, int largeur, int hauteur, float alpha) {
        int nombre = largeur * hauteur / CIEL_PAR_ETOILE;
        for (int i = 0; i < nombre; i++) {
            // Suites du nombre d'or : bien réparties, sans hasard à retenir.
            float px = Mth.frac(.31F + i * .7548777F);
            float py = Mth.frac(.17F + i * .5698403F);
            float cote = 3 + 3 * Mth.frac(i * .618034F);
            float eclat = .22F + .18F * onde(2600 + 370 * (i % 5), i * .37F);
            motif(graphics, Motif.STAR, x + px * largeur, y + py * hauteur, cote, cote, (int) (255 * eclat * alpha) << 24 | 0xDCE6FF);
        }
    }

    /** La même couleur, moins opaque. */
    public static int fade(int couleur, float part) {
        return (int) ((couleur >>> 24) * part) << 24 | couleur & 0xFFFFFF;
    }

    /** Va et vient entre -1 et 1. */
    public static float onde(int periodeMs, float phase) {
        return Mth.sin((Util.getMillis() % periodeMs / (float) periodeMs + phase) * Mth.TWO_PI);
    }

    /** Un signe centré sur un point, placé au plus fin que permet l'écran. */
    public static void motif(GuiGraphics graphics, Motif motif, float x, float y, float largeur, float hauteur, int couleur) {
        graphics.pose().pushPose();
        graphics.pose().translate(x - largeur / 2, y - hauteur / 2, 0);
        graphics.pose().scale(largeur, hauteur, 1);
        etirer(graphics, motif.texture, 0, 0, 1, 1, couleur);
        graphics.pose().popPose();
    }

    /** Bande lumineuse fondue en haut et en bas, mais aux limites nettes à gauche et à droite. */
    public static void aura(GuiGraphics graphics, int x, int milieu, int largeur, int hauteur, int couleur) {
        etirer(graphics, AURA, x, milieu - hauteur / 2, largeur, hauteur, couleur);
    }

    /** Fil de lumière entre deux points. */
    public static void fil(GuiGraphics graphics, float x1, float y1, float x2, float y2, float epaisseur, int couleur) {
        graphics.pose().pushPose();
        graphics.pose().translate(x1, y1, 0);
        graphics.pose().mulPose(Axis.ZP.rotation((float) Mth.atan2(y2 - y1, x2 - x1)));
        graphics.pose().scale(Mth.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1)), epaisseur, 1);
        graphics.pose().translate(0, -.5F, 0);
        etirer(graphics, AURA, 0, 0, 1, 1, couleur);
        graphics.pose().popPose();
    }

    /** Un signe qui file, et sa traînée depuis l'endroit d'où elle vient. */
    public static void filer(GuiGraphics graphics, Motif motif, float depuis, float x, int y, int cote, int couleur) {
        float longueur = Math.abs(x - depuis);
        if (longueur > 1) {
            teindre(graphics, couleur);
            graphics.pose().pushPose();
            graphics.pose().translate(Math.min(depuis, x), y - 1, 0);
            graphics.pose().scale(longueur, 2, 1);
            // La texture va du transparent au plein : elle se lit à l'envers quand on va vers la gauche.
            boolean versLaDroite = x > depuis;
            graphics.blit(TRAIT, 0, 0, 1, 1, versLaDroite ? 0 : 1, 0, versLaDroite ? 1 : -1, 1, 1, 1);
            graphics.pose().popPose();
            finir(graphics);
        }
        motif(graphics, motif, x, y, cote, cote, couleur);
    }

    /** Comme {@link #jauge}, d'une autre couleur, avec un autre signe à sa pointe. */
    public static void trait(GuiGraphics graphics, Pointe pointe, int x, int y, int largeur, int hauteur, float progression, int couleur) {
        int longueur = Math.round(largeur * Mth.clamp(progression, 0, 1));
        etirer(graphics, JAUGE_RAIL, x, y, largeur, hauteur, 1);
        if (longueur > 0) {
            etirer(graphics, TRAIT, x, y, longueur, hauteur, couleur);
            pointe.dessiner(graphics, x + longueur, y + hauteur / 2F, couleur);
        }
    }

    /** Comme {@link #trait}, avec un rail visible, et placé au plus fin que permet l'écran : il avance sans à-coups. */
    public static void traitFin(GuiGraphics graphics, Pointe pointe, float x, float y, float largeur, float hauteur, float progression, int couleur) {
        float longueur = largeur * Mth.clamp(progression, 0, 1);
        etirerFin(graphics, JAUGE_RAIL, x, y, largeur, hauteur, 0xFFFFFFFF);
        if (longueur > 0) {
            etirerFin(graphics, TRAIT, x, y, longueur, hauteur, couleur);
            pointe.dessiner(graphics, x + longueur, y + hauteur / 2, couleur);
        }
    }

    /** Nom d'une barre à sa gauche, valeur ou effet à sa droite : une barre seule ne dit pas ce qu'elle mesure. */
    public static void legende(GuiGraphics graphics, Component nom, Component valeur, int x, int y, int largeur, int couleur, float alpha) {
        // Sous une opacité de 4/255, Minecraft dessine le texte opaque.
        if (alpha <= .05F) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        int teinte = couleur & 0xFFFFFF | (int) (alpha * 255) << 24;
        Component gauche = texte(nom);
        graphics.drawString(font, gauche, x - 6 - font.width(gauche), y - 4, teinte, true);
        graphics.drawString(font, texte(valeur), x + largeur + 6, y - 4, teinte, true);
    }

    /** Halo centré sur un point. */
    public static void lueur(GuiGraphics graphics, int x, int y, int largeur, int hauteur, int couleur) {
        etirer(graphics, LUEUR, x - largeur / 2, y - hauteur / 2, largeur, hauteur, couleur);
    }

    /** Ombre douce, sans bord visible, qui garde un texte lisible sur n'importe quel décor. */
    public static void voile(GuiGraphics graphics, int x, int y, int largeur, int hauteur, float alpha) {
        etirer(graphics, VOILE, x, y, largeur, hauteur, alpha);
        // Loin des bords, où le voile s'efface.
        ciel(graphics, x + largeur / 6, y + hauteur / 5, largeur * 2 / 3, hauteur * 3 / 5, alpha);
    }

    /**
     * Fine jauge horizontale : un rail à peine visible, une traînée dorée et une étoile à sa pointe.
     *
     * @param progression remplissage, de 0 à 1
     */
    public static void jauge(GuiGraphics graphics, int x, int y, int largeur, int hauteur, float progression, float alpha) {
        jauge(graphics, x, y, largeur, hauteur, progression, POINTE, alpha);
    }

    /** La même, placée au plus fin que permet l'écran : elle avance sans à-coups. */
    public static void jauge(GuiGraphics graphics, float x, float y, float largeur, float hauteur, float progression, float etoile, float alpha) {
        float longueur = largeur * Mth.clamp(progression, 0, 1);
        int blanc = (int) (255 * Mth.clamp(alpha, 0, 1)) << 24 | 0xFFFFFF;
        etirerFin(graphics, JAUGE_RAIL, x, y, largeur, hauteur, blanc);
        if (longueur > 0) {
            etirerFin(graphics, JAUGE_QI, x, y, longueur, hauteur, blanc);
            float eclat = .8F + .2F * onde(3200, 0);
            motif(graphics, Motif.STAR, x + longueur, y + hauteur / 2, etoile, etoile, (int) (255 * Mth.clamp(alpha * eclat, 0, 1)) << 24 | 0xFFF0C4);
        }
    }

    private static void etirerFin(GuiGraphics graphics, ResourceLocation texture, float x, float y, float largeur, float hauteur, int couleur) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(largeur, hauteur, 1);
        etirer(graphics, texture, 0, 0, 1, 1, couleur);
        graphics.pose().popPose();
    }

    private static void etirer(GuiGraphics graphics, ResourceLocation texture, int x, int y, int largeur, int hauteur, float alpha) {
        etirer(graphics, texture, x, y, largeur, hauteur, (int) (255 * Mth.clamp(alpha, 0, 1)) << 24 | 0xFFFFFF);
    }

    private static void etirer(GuiGraphics graphics, ResourceLocation texture, int x, int y, int largeur, int hauteur, int couleur) {
        teindre(graphics, couleur);
        graphics.blit(texture, x, y, largeur, hauteur, 0, 0, 1, 1, 1, 1);
        finir(graphics);
    }

    private static void teindre(GuiGraphics graphics, int couleur) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor((couleur >> 16 & 255) / 255F, (couleur >> 8 & 255) / 255F, (couleur & 255) / 255F, (couleur >>> 24) / 255F * opacite);
    }

    private static void finir(GuiGraphics graphics) {
        graphics.setColor(1, 1, 1, opacite);
        RenderSystem.disableBlend();
    }
}
