package net.ctd.ctdmod.client.page;

import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.FloatSupplier;
import net.minecraft.network.chat.Component;

/** Une mesure sur une page : son nom, sa valeur au bout de la ligne, et une fine jauge dessous. */
public final class PageGauge extends UiElement {
    private static final int HAUTEUR = 17;
    private static final int JAUGE_Y = 13;
    private static final int EPAISSEUR = 2;

    private final Component nom;
    private final Supplier<Component> valeur;
    private final FloatSupplier part;
    private final IntSupplier couleur;

    /** @param part de la jauge qui est remplie, de 0 à 1 */
    public PageGauge(int largeur, Component nom, Supplier<Component> valeur, FloatSupplier part, IntSupplier couleur) {
        this.nom = Page.small(nom);
        this.valeur = Page.small(valeur);
        this.part = part;
        this.couleur = couleur;
        size(largeur, HAUTEUR);
    }

    @Override
    public void render(UiContext context) {
        var graphics = context.graphics();
        Component droite = valeur.get();
        graphics.drawString(context.font(), nom, x(), y(), UiTheme.TEXT_HINT, true);
        graphics.drawString(context.font(), droite, x() + width - context.font().width(droite), y(), UiTheme.TEXT, true);
        UiSkin.traitFin(graphics, UiSkin.Motif.STAR, x(), y() + JAUGE_Y, width, EPAISSEUR, part.get(), couleur.getAsInt());
    }
}
