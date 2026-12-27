package net.ctd.ctdmod.client.cultivation.livre;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.ctd.ctdmod.client.cultivation.CultivationKeys;
import net.ctd.ctdmod.client.cultivation.PouvoirRoyaume;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.GainQi;
import net.ctd.ctdmod.skill.SkillManualItem;
import net.ctd.ctdmod.toxicity.ToxicitySettings;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Ce qui est écrit dans le livre. Les nombres viennent des réglages : ils restent justes quand l'équilibrage change. */
final class PagesLivre {
    private static final int TICKS_PAR_MINUTE = 1200;
    private static final int TICKS_PAR_SECONDE = 20;
    /** Les chapitres du sommaire, et la page où chacun commence. */
    private static final List<Chapitre> CHAPITRES = List.of(new Chapitre("mediter", 3), new Chapitre("lieux", 4), new Chapitre("royaumes", 5),
        new Chapitre("reserve", 7), new Chapitre("toxicite", 8), new Chapitre("tribulation", 9), new Chapitre("touches", 10));
    /** Le premier royaume est à la page suivante. */
    private static final int AVANT_ROYAUMES = 10;

    static final List<Consumer<Plume>> TOUTES = toutes();

    private record Chapitre(String nom, int page) {
    }

    private PagesLivre() {
    }

    private static List<Consumer<Plume>> toutes() {
        List<Consumer<Plume>> pages = new ArrayList<>(List.of(PagesLivre::garde, PagesLivre::sommaire, PagesLivre::mediter, PagesLivre::lieux, PagesLivre::royaumes,
            PagesLivre::listeRoyaumes, PagesLivre::reserve, PagesLivre::toxicite, PagesLivre::tribulation, PagesLivre::touches));
        for (CultivationTier royaume : CultivationTier.values()) {
            pages.add(plume -> royaume(plume, royaume));
        }
        return List.copyOf(pages);
    }

    static int page(CultivationTier royaume) {
        return AVANT_ROYAUMES + royaume.getLevel();
    }

    static CultivationTier royaumeDuJoueur() {
        return CultivationTier.getFromLevel(CultivationTier.getTierIndexFromSublevel(donnees().level()));
    }

    private static CultivationData donnees() {
        return Minecraft.getInstance().player.getData(CTDAttachments.CULTIVATION);
    }

    private static Component mot(String cle, Object... details) {
        return Component.translatable("livre.ctdmod." + cle, details);
    }

    private static int pourcent(float part) {
        return (int) (part * 100);
    }

    // LES BASES

    private static void garde(Plume plume) {
        plume.espace(plume.reste() / 6);
        plume.signe("dao", 56, Plume.VERMILLON);
        plume.espace(4);
        plume.titre(Component.translatable("item.ctdmod.cultivation_book"));
        plume.noteCentree(mot("garde"));
    }

    private static void sommaire(Plume plume) {
        plume.titre(mot("sommaire"));
        for (Chapitre chapitre : CHAPITRES) {
            plume.lien(mot(chapitre.nom), chapitre.page, 14, Plume.ENCRE);
        }
        plume.espace(4);
        plume.trait();
        plume.sousTitre(mot("votre_royaume"));
        CultivationTier royaume = royaumeDuJoueur();
        plume.lien(Component.literal(royaume.getName()), page(royaume), 14, Plume.ENCRE);
    }

    private static void mediter(Plume plume) {
        plume.titre(mot("mediter"));
        plume.texte(mot("mediter.1", Component.keybind("key.ctdmod.meditate")));
        plume.texte(mot("mediter.2"));
        plume.point(mot("mediter.arret.1"));
        plume.point(mot("mediter.arret.2"));
        plume.point(mot("mediter.arret.3"));
    }

    private static void lieux(Plume plume) {
        plume.titre(mot("lieux"));
        plume.point(mot("lieux.veine", (int) CultivationSettings.SPIRIT_VEIN_MULTIPLIER, CultivationSettings.SPIRIT_VEIN_RANGE));
        plume.point(mot("lieux.biome", pourcent(CultivationSettings.PURE_BIOME_MULTIPLIER - 1)));
        plume.point(mot("lieux.cristal", (int) CultivationSettings.SPIRIT_CRYSTAL_TICKS / TICKS_PAR_SECONDE));
        plume.note(mot("lieux.cumul"));
    }

    private static void royaumes(Plume plume) {
        plume.titre(mot("royaumes"));
        plume.texte(mot("royaumes.1", CultivationTier.values().length));
        plume.texte(mot("royaumes.2"));
        plume.texte(mot("royaumes.3"));
    }

    private static void listeRoyaumes(Plume plume) {
        CultivationTier[] royaumes = CultivationTier.values();
        int pas = Math.min(14, plume.reste() / royaumes.length);
        for (CultivationTier royaume : royaumes) {
            plume.lien(Component.literal(royaume.getName()), page(royaume), pas, royaume.getLevel() <= royaumeDuJoueur().getLevel() ? Plume.ENCRE : Plume.ENCRE_PALE);
        }
    }

    private static void reserve(Plume plume) {
        plume.titre(mot("reserve"));
        plume.texte(mot("reserve.1", CultivationTier.QI_GATHERING.getName()));
        plume.point(mot("reserve.taille", (int) CultivationSettings.RESERVE_BASE, (int) CultivationSettings.RESERVE_PAR_ROYAUME));
        plume.point(mot("reserve.repos", CultivationSettings.RESERVE_TICKS_REPOS / TICKS_PAR_MINUTE, CultivationSettings.RESERVE_TICKS_MEDITATION / TICKS_PAR_SECONDE));
        plume.point(mot("reserve.pause", CultivationSettings.RESERVE_PAUSE_TICKS / TICKS_PAR_SECONDE));
    }

    private static void toxicite(Plume plume) {
        plume.titre(mot("toxicite"));
        plume.point(mot("toxicite.pilules", (int) ToxicitySettings.WEAKER_PILLS));
        plume.point(mot("toxicite.meditation", (int) ToxicitySettings.SLOWER_MEDITATION));
        plume.point(mot("toxicite.deviation", (int) ToxicitySettings.MAX, pourcent(ToxicitySettings.DEVIATION_QI_LOSS)));
        plume.point(mot("toxicite.baisse", (int) ToxicitySettings.MEDITATION_DECAY_PER_MINUTE, (int) ToxicitySettings.SLEEP_DECAY));
    }

    private static void tribulation(Plume plume) {
        plume.titre(mot("tribulation"));
        plume.texte(mot("tribulation.1", CultivationTier.getFromLevel(CultivationSettings.TIER_TRIBULATION).getName()));
        plume.point(mot("tribulation.mort"));
        plume.point(mot("tribulation.fuite"));
        plume.point(mot("tribulation.pilules"));
    }

    private static void touches(Plume plume) {
        plume.titre(mot("touches"));
        for (String touche : List.of("key.ctdmod.meditate", CultivationKeys.NOM, "key.ctdmod.mastery", SkillManualItem.SCREEN_KEY)) {
            plume.point(mot("touches.une", Component.keybind(touche).withColor(Plume.VERMILLON), Component.translatable(touche)));
        }
        plume.espace(4);
        plume.note(mot("touches.reglage"));
    }

    // LES ROYAUMES

    private static void royaume(Plume plume, CultivationTier royaume) {
        int actuel = royaumeDuJoueur().getLevel();
        boolean ici = actuel == royaume.getLevel();
        plume.signe(royaume.name().toLowerCase(Locale.ROOT), 28, actuel >= royaume.getLevel() ? Plume.VERMILLON : Plume.ENCRE_PALE);
        plume.titre(Component.literal(royaume.getName()));
        if (ici) {
            CultivationData donnees = donnees();
            float part = donnees.maxQi() <= 0 ? 0 : donnees.qi() / donnees.maxQi();
            plume.noteCentree(mot("ici", CultivationTier.getDisplayNameForSublevel(donnees.level()), pourcent(part)));
            plume.espace(2);
            plume.jauge(part);
        } else {
            plume.noteCentree(mot(actuel > royaume.getLevel() ? "franchi" : "a_atteindre"));
            plume.espace(4);
        }
        if (!PouvoirRoyaume.aVenir(royaume)) {
            plume.sousTitre(PouvoirRoyaume.nom(royaume));
        }
        plume.texte(PouvoirRoyaume.description(royaume));
        PouvoirRoyaume.touche(royaume).ifPresent(touche -> plume.texte(mot("touche", Component.keybind(touche).withColor(Plume.VERMILLON))));
        if (royaume != CultivationTier.HEAVENLY_DAO) {
            plume.note(mot("duree", (int) (GainQi.ticksParPalier(royaume.getLevel()) * CultivationSettings.PALIERS_PER_TIER / TICKS_PAR_MINUTE)));
        }
    }
}
