package net.ctd.ctdmod.client.cultivation;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.ctd.ctdmod.client.CTDClientState;
import net.ctd.ctdmod.client.hud.CultivationPanel;
import net.ctd.ctdmod.client.hud.ReserveHud;
import net.ctd.ctdmod.client.hud.ToxicityGauge;
import net.ctd.ctdmod.client.page.ModPage;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageGauge;
import net.ctd.ctdmod.client.page.PagePips;
import net.ctd.ctdmod.client.page.PageRow;
import net.ctd.ctdmod.client.page.PageRule;
import net.ctd.ctdmod.client.page.PageScreen;
import net.ctd.ctdmod.client.page.PageSides;
import net.ctd.ctdmod.client.page.PageSign;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.cultivation.CultivationGains;
import net.ctd.ctdmod.cultivation.GainsText;
import net.ctd.ctdmod.herb.Constitution;
import net.ctd.ctdmod.herb.Constitutions;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.toxicity.ToxicitySettings;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.util.FastColor;

/** Où en est le joueur : à gauche les quatorze royaumes et leurs pouvoirs, à droite son état et le royaume choisi. */
final class CultivationScreen extends PageScreen {
    private static final int MAX_WIDTH = 444;
    private static final int MAX_HEIGHT = 244;
    private static final int GAP = 5;
    private static final int COLUMN_GAP = 14;
    private static final int LINE_GAP = 2;
    private static final int SCROLLBAR = 6;
    private static final float LIST_SHARE = 0.43f;
    private static final int LOCK = 9;
    private static final int NUMERO = 16;

    private CultivationTier choisi;
    private UiScrollPanel liste;

    CultivationScreen() {
        super(texte("title"), ModPage.CULTIVATION);
    }

    private static Component texte(String cle, Object... details) {
        return Component.translatable("page.ctdmod.cultivation." + cle, details);
    }

    private CultivationData donnees() {
        return minecraft.player.getData(CTDAttachments.CULTIVATION);
    }

    private CultivationTier actuel() {
        return CultivationTier.getFromLevel(CultivationTier.getTierIndexFromSublevel(donnees().level()));
    }

    private boolean atteint(CultivationTier royaume) {
        return actuel().getLevel() >= royaume.getLevel();
    }

    // CE QU'ELLE MONTRE

    @Override
    protected void build() {
        boolean ouverture = choisi == null;
        if (ouverture) {
            choisi = actuel();
        }
        int largeur = pageWidth(MAX_WIDTH);
        int hauteur = pageHeight(MAX_HEIGHT);
        int gauche = Math.round((largeur - COLUMN_GAP) * LIST_SHARE);
        int droite = largeur - COLUMN_GAP - gauche;
        liste = new UiScrollPanel(hauteur - Page.HEADING_HEIGHT - GAP, 0, new UiSpacer(gauche - SCROLLBAR, 0),
            new UiLive<>(this::actuel, royaume -> royaumes(gauche - SCROLLBAR)));
        UiElement etat = etat(droite);
        etat.measure(font);
        addPage(UiContainer.row(COLUMN_GAP,
            UiContainer.column(GAP, Page.heading(texte("realms"), gauche), liste),
            UiContainer.column(GAP * 2, etat, new UiScrollPanel(hauteur - etat.height() - GAP * 2, 0, new UiSpacer(droite - SCROLLBAR, 0),
                new UiLive<>(() -> new Choix(choisi, actuel(), Constitutions.of(minecraft.player)), choix -> detail(droite - SCROLLBAR))))));
        liste.measure(font);
        montrerChoisi();
    }

    private UiElement royaumes(int largeur) {
        UiContainer lignes = UiContainer.column(0);
        for (CultivationTier royaume : CultivationTier.values()) {
            lignes.add(ligne(royaume, largeur), new PageRule(largeur, UiTheme.SLOT_BORDER));
        }
        return lignes;
    }

    /** Son numéro, son nom, et le nom de son pouvoir ; un cadenas s'il n'est pas atteint. */
    private UiElement ligne(CultivationTier royaume, int largeur) {
        boolean atteint = atteint(royaume);
        int place = largeur - PageRow.PADDING * 2 - NUMERO - (atteint ? 0 : LOCK + LINE_GAP);
        Component nom = Page.fit(font, Component.literal(royaume.getName()), place);
        UiElement textes = UiContainer.column(LINE_GAP,
            Page.note(nom).color(() -> royaume == choisi ? UiTheme.TEXT_TITLE : atteint ? UiTheme.TEXT : Page.OFF),
            Page.note(Page.fit(font, PouvoirRoyaume.aVenir(royaume) ? texte("a_venir") : PouvoirRoyaume.nom(royaume), place)).color(atteint ? UiTheme.TEXT_HINT : Page.OFF));
        UiElement debut = UiContainer.row(0, Page.note(Component.literal(Integer.toString(royaume.getLevel())))
            .color(royaume == actuel() ? UiTheme.PROGRESS : atteint ? UiTheme.TEXT_HINT : Page.OFF).wrap(NUMERO), textes);
        return new PageRow(largeur, () -> royaume == choisi, (mouseX, mouseY) -> choisi = royaume, atteint ? debut
            : new PageSides(largeur - PageRow.PADDING * 2, debut, new PageSign(PageSign.Drawing.of(UiSkin.Motif.LOCK), LOCK, UiTheme.TEXT_HINT)));
    }

    private UiElement etat(int largeur) {
        UiElement titre = new UiLive<>(() -> donnees().level(), niveau -> Page.heading(new PageSides(largeur,
            Page.bigTitle(Page.fit(font, Component.literal(CultivationTier.getDisplayNameForSublevel(niveau)), largeur - 62, UiSkin::grandTitre)),
            new PagePips(CultivationTier.getPalierIndexFromSublevel(niveau), CultivationSettings.PALIERS_PER_TIER)), largeur));
        UiContainer mesures = UiContainer.column(GAP,
            new PageGauge(largeur, texte("progress"), () -> sur(donnees().qi(), donnees().maxQi()),
                () -> donnees().maxQi() <= 0 ? 0 : donnees().qi() / donnees().maxQi(), () -> UiTheme.PROGRESS),
            new PageGauge(largeur, texte("reserve"), () -> ReserveQi.max(minecraft.player) == 0 ? texte("reserve.closed", CultivationTier.QI_GATHERING.getName())
                    : sur(ReserveQi.valeur(minecraft.player), ReserveQi.max(minecraft.player)),
                () -> ReserveQi.max(minecraft.player) == 0 ? 0 : ReserveQi.valeur(minecraft.player) / ReserveQi.max(minecraft.player), () -> ReserveHud.BLEU));
        mesures.add(new PageGauge(largeur, Component.translatable("hud.ctdmod.toxicity"), () -> Component.literal(Integer.toString((int) CTDClientState.toxicity())),
            () -> CTDClientState.toxicity() / ToxicitySettings.MAX, ToxicityGauge::color).visibleWhen(() -> CTDClientState.toxicity() > 0));
        mesures.add(new UiLive<>(() -> donnees().level(), niveau -> gains("gains", niveau, largeur)));
        return UiContainer.column(GAP, titre, mesures);
    }

    private static Component sur(float valeur, float max) {
        return Component.literal(CultivationPanel.abreger(valeur) + " / " + CultivationPanel.abreger(max));
    }

    /** Ce que le corps a gagné en tout à ce palier, dit par ce texte. */
    private UiElement gains(String texte, int palier, int largeur) {
        List<Component> gains = CultivationGains.of(minecraft.player.registryAccess()).gains().stream()
            .filter(gain -> gain.at(palier) != 0).map(gain -> GainsText.of(gain, gain.at(palier))).toList();
        return Page.note(gains.isEmpty() ? texte("gains.none") : texte(texte, ComponentUtils.formatList(gains, Component.literal(", ")))).color(UiTheme.TEXT_HINT).wrap(largeur);
    }

    /** Ce dont le détail est fait. */
    private record Choix(CultivationTier royaume, CultivationTier actuel, Set<Constitution> constitutions) {
    }

    private UiElement detail(int largeur) {
        boolean atteint = atteint(choisi);
        UiContainer textes = UiContainer.column(GAP, Page.note(PouvoirRoyaume.description(choisi)).color(atteint ? UiTheme.TEXT : UiTheme.TEXT_HINT).wrap(largeur));
        Optional<String> touche = PouvoirRoyaume.touche(choisi);
        if (atteint && touche.isPresent()) {
            textes.add(Page.note(texte("key", Component.keybind(touche.get()).withColor(UiTheme.TEXT_TITLE))));
        }
        if (!atteint) {
            textes.add(Page.note(texte("locked", choisi.getName())).color(UiTheme.WARNING).wrap(largeur));
        }
        UiLabel nom = Page.title(PouvoirRoyaume.aVenir(choisi) ? Component.literal(choisi.getName()) : PouvoirRoyaume.nom(choisi));
        textes.add(gains("gains.realm", CultivationGains.firstStep(choisi.getLevel()), largeur));
        return UiContainer.column(GAP, UiContainer.column(1, nom, new PageRule(largeur, UiTheme.PANEL_BORDER)), textes, constitutions(largeur));
    }

    /** Ce que des herbes rares ont fait de son corps, ou rien. */
    private UiElement constitutions(int largeur) {
        UiContainer dons = UiContainer.column(GAP);
        Constitutions.of(minecraft.player).forEach(don -> dons.add(UiContainer.column(LINE_GAP,
            Page.note(don.displayName()).color(FastColor.ARGB32.opaque(don.color())).wrap(largeur),
            Page.note(don.description()).color(UiTheme.TEXT_HINT).wrap(largeur))));
        return Constitutions.of(minecraft.player).isEmpty() ? dons : UiContainer.column(GAP, new UiSpacer(0, GAP),
            UiContainer.column(1, Page.title(texte("constitutions")), new PageRule(largeur, UiTheme.PANEL_BORDER)), dons);
    }

    // CE QUE FAIT LE JOUEUR

    /** Haut et bas passent d'un royaume à l'autre. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_UP || keyCode == InputConstants.KEY_DOWN) {
            choisi = CultivationTier.getFromLevel(Math.clamp(choisi.getLevel() + (keyCode == InputConstants.KEY_UP ? -1 : 1), 1, CultivationTier.values().length));
            montrerChoisi();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void montrerChoisi() {
        liste.showPart(choisi.getLevel() - 1, CultivationTier.values().length);
    }
}
