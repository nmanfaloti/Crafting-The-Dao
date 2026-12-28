package net.ctd.ctdmod.client.cultivation.livre;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

/** Les manuels du mod, chacun un objet à fabriquer. Ils s'ouvrent dans {@link LivreScreen}. */
enum Livre {
    CULTIVATION("cultivation_book", 0xFF141C3E, () -> PagesLivre.TOUTES),
    HERBORISTE("herbalist_manual", 0xFF12382A, () -> PagesHerboriste.TOUTES);

    private final String objet;
    private final int cuir;
    private final Supplier<List<Consumer<Plume>>> pages;
    /** La double page ouverte, gardée d'une lecture à l'autre. */
    private int ouverte;

    Livre(String objet, int cuir, Supplier<List<Consumer<Plume>>> pages) {
        this.objet = objet;
        this.cuir = cuir;
        this.pages = pages;
    }

    Component titre() {
        return Component.translatable("item.ctdmod." + objet);
    }

    /** Couleur de la couverture. */
    int cuir() {
        return cuir;
    }

    List<Consumer<Plume>> pages() {
        return pages.get();
    }

    int ouverte() {
        return ouverte;
    }

    void ouvrirA(int doublePage) {
        ouverte = doublePage;
    }

    /** Un marque-page y suit le royaume du joueur. */
    boolean suitLeJoueur() {
        return this == CULTIVATION;
    }
}
