package net.ctd.ctdmod.client.cultivation;

import java.util.Locale;
import java.util.Optional;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.pouvoir.InventaireAme;
import net.ctd.ctdmod.pouvoir.PasEspace;
import net.minecraft.network.chat.Component;

/** Ce que l'on écrit du pouvoir de chaque royaume. Quand un pouvoir arrive dans le mod, le retirer de {@link #aVenir}. */
public final class PouvoirRoyaume {
    private PouvoirRoyaume() {
    }

    /** Vrai tant que le royaume n'apporte rien de plus dans le jeu. */
    public static boolean aVenir(CultivationTier royaume) {
        return royaume.getLevel() >= CultivationTier.DAO_INTEGRATION.getLevel();
    }

    public static Component nom(CultivationTier royaume) {
        return Component.translatable(cle(royaume));
    }

    public static Component description(CultivationTier royaume) {
        return aVenir(royaume) ? Component.translatable("page.ctdmod.cultivation.a_venir.texte") : Component.translatable(cle(royaume) + ".texte");
    }

    /** Le nom de réglage de la touche qui le déclenche, s'il en a une. */
    public static Optional<String> touche(CultivationTier royaume) {
        return switch (royaume) {
            case SOUL_FORMATION -> Optional.of(InventaireAme.TOUCHE);
            case GRAND_ASCENSION -> Optional.of(PasEspace.TOUCHE);
            default -> Optional.empty();
        };
    }

    private static String cle(CultivationTier royaume) {
        return "pouvoir.ctdmod." + royaume.name().toLowerCase(Locale.ROOT);
    }
}
