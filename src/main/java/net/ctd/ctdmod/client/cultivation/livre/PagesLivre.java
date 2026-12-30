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
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Ce qui est écrit dans le livre. Les nombres viennent des réglages : ils restent justes quand l'équilibrage change. */
final class PagesLivre {
    static final int TICKS_PAR_MINUTE = 1200;
    static final int TICKS_PAR_SECONDE = 20;
    /** Les chapitres du sommaire, et la page où chacun commence. */
    private static final List<Chapitre> CHAPITRES = List.of(new Chapitre("mediter", 3), new Chapitre("lieux", 5), new Chapitre("royaumes", 7),
        new Chapitre("reserve", 9), new Chapitre("toxicite", 11), new Chapitre("tribulation", 13), new Chapitre("touches", 15));
    /** Le premier royaume est à la page suivante ; chacun en prend deux. */
    private static final int AVANT_ROYAUMES = 16;
    /** Durée d'un tour des schémas : la réserve s'y remplit une fois au repos, puis attend. */
    private static final int TOUR_MS = 14000;
    private static final float PLEINE = 0.86f;

    static final List<Consumer<Plume>> TOUTES = toutes();

    record Chapitre(String nom, int page) {
    }

    private PagesLivre() {
    }

    private static List<Consumer<Plume>> toutes() {
        List<Consumer<Plume>> pages = new ArrayList<>(List.of(PagesLivre::garde, PagesLivre::sommaire,
            plume -> film(plume, "mediter", Film.MEDITER), PagesLivre::mediter,
            plume -> film(plume, "lieux", Film.LIEUX), PagesLivre::lieux,
            PagesLivre::royaumes, PagesLivre::listeRoyaumes,
            PagesLivre::schemaReserve, PagesLivre::reserve,
            PagesLivre::schemaToxicite, PagesLivre::toxicite,
            plume -> film(plume, "tribulation", Film.TRIBULATION), PagesLivre::tribulation,
            PagesLivre::touches, PagesLivre::touchesCombat));
        for (CultivationTier royaume : CultivationTier.values()) {
            pages.add(plume -> royaume(plume, royaume));
            pages.add(plume -> pouvoir(plume, royaume));
        }
        return List.copyOf(pages);
    }

    static int page(CultivationTier royaume) {
        return AVANT_ROYAUMES + 2 * royaume.getLevel() - 1;
    }

    static CultivationTier royaumeDuJoueur() {
        return CultivationTier.getFromLevel(CultivationTier.getTierIndexFromSublevel(donnees().level()));
    }

    private static CultivationData donnees() {
        return Minecraft.getInstance().player.getData(CTDAttachments.CULTIVATION);
    }

    static Component mot(String cle, Object... details) {
        return Component.translatable("livre.ctdmod." + cle, details);
    }

    private static int pourcent(float part) {
        return (int) (part * 100);
    }

    /** Où en est le tour des schémas, de 0 à 1. */
    private static float tour() {
        return Util.getMillis() % TOUR_MS / (float) TOUR_MS;
    }

    /** Une jauge qui se remplit, puis reste pleine un moment. */
    static float remplissage() {
        return Math.min(1, tour() / PLEINE);
    }

    private static void film(Plume plume, String chapitre, Film film) {
        plume.titre(mot(chapitre));
        plume.espace(4);
        plume.film(film);
        plume.noteCentree(mot(chapitre + ".film"));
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
            plume.lien(mot(chapitre.nom), chapitre.page, 13, Plume.ENCRE);
        }
        plume.espace(4);
        plume.trait();
        plume.sousTitre(mot("votre_royaume"));
        CultivationTier royaume = royaumeDuJoueur();
        plume.lien(Component.literal(royaume.getName()), page(royaume), 13, Plume.ENCRE);
        plume.espace(6);
        plume.note(mot("sommaire.herboriste", Livre.HERBORISTE.titre().copy().withColor(Plume.VERMILLON)));
    }

    private static void mediter(Plume plume) {
        plume.texte(mot("mediter.1", Component.keybind("key.ctdmod.meditate").withColor(Plume.VERMILLON)));
        plume.trait();
        plume.texte(mot("mediter.2"));
        plume.point(mot("mediter.arret.1"));
        plume.point(mot("mediter.arret.2"));
        plume.point(mot("mediter.arret.3"));
    }

    private static void lieux(Plume plume) {
        plume.point(mot("lieux.veine", (int) CultivationSettings.SPIRIT_VEIN_MULTIPLIER, CultivationSettings.SPIRIT_VEIN_RANGE));
        plume.point(mot("lieux.biome", pourcent(CultivationSettings.PURE_BIOME_MULTIPLIER - 1)));
        plume.point(mot("lieux.terres"));
        plume.point(mot("lieux.cristal", (int) CultivationSettings.SPIRIT_CRYSTAL_TICKS / TICKS_PAR_SECONDE, CultivationSettings.SPIRIT_CRYSTAL_FUSION));
        plume.note(mot("lieux.cumul"));
    }

    private static void royaumes(Plume plume) {
        plume.titre(mot("royaumes"));
        plume.film(Film.ROYAUMES);
        plume.texte(mot("royaumes.1", CultivationTier.values().length));
        plume.texte(mot("royaumes.2"));
    }

    private static void listeRoyaumes(Plume plume) {
        CultivationTier[] royaumes = CultivationTier.values();
        int pas = Math.min(14, plume.reste() / royaumes.length);
        for (CultivationTier royaume : royaumes) {
            plume.lien(Component.literal(royaume.getName()), page(royaume), pas, royaume.getLevel() <= royaumeDuJoueur().getLevel() ? Plume.ENCRE : Plume.ENCRE_PALE);
        }
    }

    /** La même réserve qui se remplit, au repos et en méditant, aux vitesses du jeu l'une par rapport à l'autre. */
    private static void schemaReserve(Plume plume) {
        plume.titre(mot("reserve"));
        plume.espace(20);
        float repos = remplissage();
        float vitesse = CultivationSettings.RESERVE_TICKS_REPOS / (float) CultivationSettings.RESERVE_TICKS_MEDITATION;
        plume.mesure(mot("reserve.schema.repos"), mot("minutes", CultivationSettings.RESERVE_TICKS_REPOS / TICKS_PAR_MINUTE), repos);
        plume.espace(12);
        plume.mesure(mot("reserve.schema.meditation"), mot("secondes", CultivationSettings.RESERVE_TICKS_MEDITATION / TICKS_PAR_SECONDE), Math.min(1, repos * vitesse));
    }

    private static void reserve(Plume plume) {
        plume.texte(mot("reserve.1", CultivationTier.QI_GATHERING.getName()));
        plume.trait();
        plume.point(mot("reserve.taille", (int) CultivationSettings.RESERVE_BASE, (int) CultivationSettings.RESERVE_PAR_ROYAUME));
        plume.point(mot("reserve.pause", CultivationSettings.RESERVE_PAUSE_TICKS / TICKS_PAR_SECONDE));
    }

    /** Une toxicité qui monte, et ce qu'elle fait à chaque seuil. */
    private static void schemaToxicite(Plume plume) {
        plume.titre(mot("toxicite"));
        plume.espace(20);
        float part = remplissage();
        int valeur = (int) (part * ToxicitySettings.MAX);
        plume.mesure(Component.translatable("hud.ctdmod.toxicity"), Component.literal(Integer.toString(valeur)), part);
        plume.espace(6);
        plume.seuil((int) ToxicitySettings.WEAKER_PILLS, Component.translatable("hud.ctdmod.toxicity.weaker"), valeur >= ToxicitySettings.WEAKER_PILLS);
        plume.seuil((int) ToxicitySettings.SLOWER_MEDITATION, Component.translatable("hud.ctdmod.toxicity.slower"), valeur >= ToxicitySettings.SLOWER_MEDITATION);
        plume.seuil((int) ToxicitySettings.MAX, Component.translatable("hud.ctdmod.toxicity.deviated"), valeur >= ToxicitySettings.MAX);
    }

    private static void toxicite(Plume plume) {
        plume.texte(mot("toxicite.1"));
        plume.trait();
        plume.point(mot("toxicite.deviation", (int) ToxicitySettings.MAX, pourcent(ToxicitySettings.DEVIATION_QI_LOSS)));
        plume.point(mot("toxicite.baisse", (int) ToxicitySettings.MEDITATION_DECAY_PER_MINUTE, (int) ToxicitySettings.SLEEP_DECAY));
    }

    private static void tribulation(Plume plume) {
        plume.texte(mot("tribulation.1", CultivationTier.getFromLevel(CultivationSettings.TIER_TRIBULATION).getName()));
        plume.point(mot("tribulation.mort"));
        plume.point(mot("tribulation.fuite"));
        plume.point(mot("tribulation.pilules"));
    }

    private static void touches(Plume plume) {
        plume.titre(mot("touches"));
        listeTouches(plume, "key.ctdmod.meditate", CultivationKeys.NOM, "key.ctdmod.mastery", SkillManualItem.SCREEN_KEY, "key.ctdmod.formation_sect");
        plume.espace(4);
        plume.note(mot("touches.reglage"));
    }

    private static void touchesCombat(Plume plume) {
        plume.titre(mot("touches.combat"));
        listeTouches(plume, "key.ctdmod.skill_1", "key.ctdmod.skill_2", "key.ctdmod.skill_3", "key.ctdmod.skill_set", "key.ctdmod.dodge", "key.ctdmod.lock");
    }

    private static void listeTouches(Plume plume, String... touches) {
        for (String touche : touches) {
            plume.point(mot("touches.une", Component.keybind(touche).withColor(Plume.VERMILLON), Component.translatable(touche)));
        }
    }

    // LES ROYAUMES

    /** À gauche : le royaume en film, et où en est le joueur. */
    private static void royaume(Plume plume, CultivationTier royaume) {
        int actuel = royaumeDuJoueur().getLevel();
        plume.titre(Component.literal(royaume.getName()));
        plume.film(Film.de(royaume).orElse(Film.MEDITER));
        if (actuel == royaume.getLevel()) {
            CultivationData donnees = donnees();
            float part = donnees.maxQi() <= 0 ? 0 : donnees.qi() / donnees.maxQi();
            plume.noteCentree(mot("ici", CultivationTier.getDisplayNameForSublevel(donnees.level()), pourcent(part)));
            plume.espace(2);
            plume.jauge(part);
        } else {
            plume.noteCentree(mot(actuel > royaume.getLevel() ? "franchi" : "a_atteindre"));
        }
    }

    /** À droite : son signe et son pouvoir. */
    private static void pouvoir(Plume plume, CultivationTier royaume) {
        plume.signe(royaume.name().toLowerCase(Locale.ROOT), 34, royaumeDuJoueur().getLevel() >= royaume.getLevel() ? Plume.VERMILLON : Plume.ENCRE_PALE);
        if (PouvoirRoyaume.aVenir(royaume)) {
            plume.trait();
        } else {
            plume.titre(PouvoirRoyaume.nom(royaume));
        }
        plume.texte(PouvoirRoyaume.description(royaume));
        PouvoirRoyaume.touche(royaume).ifPresent(touche -> plume.texte(mot("touche", Component.keybind(touche).withColor(Plume.VERMILLON))));
        if (royaume != CultivationTier.HEAVENLY_DAO) {
            plume.trait();
            plume.note(mot("duree", (int) (GainQi.ticksParPalier(royaume.getLevel()) * CultivationSettings.PALIERS_PER_TIER / TICKS_PAR_MINUTE)));
        }
    }
}
