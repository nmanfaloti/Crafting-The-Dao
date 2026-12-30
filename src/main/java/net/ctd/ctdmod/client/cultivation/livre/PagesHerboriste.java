package net.ctd.ctdmod.client.cultivation.livre;

import static net.ctd.ctdmod.client.cultivation.livre.PagesLivre.TICKS_PAR_MINUTE;
import static net.ctd.ctdmod.client.cultivation.livre.PagesLivre.mot;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.ctd.ctdmod.client.creature.BeastPainter;
import net.ctd.ctdmod.client.creature.BeastPose;
import net.ctd.ctdmod.client.insect.InsectPainter;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDCuisine;
import net.ctd.ctdmod.core.definition.CTDGarden;
import net.ctd.ctdmod.core.definition.CTDGuardians;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDInsects;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDOrchard;
import net.ctd.ctdmod.core.definition.CTDRemedies;
import net.ctd.ctdmod.cuisine.Dish;
import net.ctd.ctdmod.cuisine.KnownDishes;
import net.ctd.ctdmod.cuisine.Seasoning;
import net.ctd.ctdmod.season.Season;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.garden.SpiritBee;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.herb.PoisonHerbBlock;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.ctd.ctdmod.insect.InsectKind;
import net.ctd.ctdmod.insect.InsectSettings;
import net.ctd.ctdmod.insect.Venom;
import net.ctd.ctdmod.remedy.Remedy;
import net.ctd.ctdmod.remedy.RemedyItem;
import net.ctd.ctdmod.remedy.RemedyKind;
import net.ctd.ctdmod.remedy.RemedySettings;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Ce qui est écrit dans le Manuel de l'Herboriste : les herbes, les bêtes qui les gardent, les insectes, leurs venins, les
 * remèdes et le jardin. Les herbes croisées n'y sont pas : le joueur les découvre.
 */
final class PagesHerboriste {
    private static final List<PagesLivre.Chapitre> CHAPITRES = List.of(new PagesLivre.Chapitre("herbes", 3), new PagesLivre.Chapitre("gardiens", 7),
        new PagesLivre.Chapitre("herbes.venins", 9), new PagesLivre.Chapitre("insectes", 10),
        new PagesLivre.Chapitre("remedes", 13), new PagesLivre.Chapitre("jardin", 17),
        new PagesLivre.Chapitre("arbres", 23), new PagesLivre.Chapitre("cuisine", 25),
        new PagesLivre.Chapitre("saisons", 33), new PagesLivre.Chapitre("village", 34));
    /** Temps passé sur chaque créature dessinée. */
    private static final int PAR_CREATURE_MS = 4000;
    private static final float TICK_MS = 50;
    /** Combien de blocs tiennent dans la largeur de la page, et la hauteur gardée pour la créature, en blocs. */
    private static final float BETE = 4.8f;
    private static final float BETE_HAUTE = 3.4f;
    private static final float INSECTE = 3.2f;
    private static final float INSECTE_HAUT = 1.2f;
    private static final float ABEILLE = 2;
    private static final float ABEILLE_HAUTE = 1.2f;
    private static final float PAS = 0.3f;

    private static final int PLATS_PAR_PAGE = 4;
    private static final int LEGENDES_PAR_PAGE = 3;

    /** Côté d'un bloc, pour la plante dessinée. */
    private static final int PLANTE = 64;

    static final List<Consumer<Plume>> TOUTES = List.of(PagesHerboriste::garde, PagesHerboriste::sommaire,
        PagesHerboriste::pousse, PagesHerboriste::herbes, PagesHerboriste::communes, PagesHerboriste::rares,
        PagesHerboriste::betes, PagesHerboriste::gardiens, PagesHerboriste::venins, PagesHerboriste::insectes,
        PagesHerboriste::elever, PagesHerboriste::fioles,
        PagesHerboriste::remedes, PagesHerboriste::preparer, PagesHerboriste::infusions, PagesHerboriste::cataplasmes,
        PagesHerboriste::jardin, PagesHerboriste::voisines, PagesHerboriste::elements, PagesHerboriste::abeilles,
        PagesHerboriste::ruche, PagesHerboriste::croiser, PagesHerboriste::arbres, PagesHerboriste::recolter,
        PagesHerboriste::cuisine, PagesHerboriste::geste, PagesHerboriste::platsLegers, PagesHerboriste::platsNourrissants,
        PagesHerboriste::legendes, PagesHerboriste::legendesSuite, PagesHerboriste::epices, PagesHerboriste::banquet,
        PagesHerboriste::saisons, PagesHerboriste::village);

    private PagesHerboriste() {
    }

    /** Celle des créatures que montre la page en ce moment, chacune à son tour. */
    private static <T> T enCours(T[] toutes) {
        return toutes[(int) (Util.getMillis() / PAR_CREATURE_MS % toutes.length)];
    }

    private static float age() {
        return Util.getMillis() % 3_600_000 / TICK_MS;
    }

    private static void garde(Plume plume) {
        plume.espace(plume.reste() / 6);
        plume.plante(CTDHerbs.GINSENG.plant().get(), HerbStage.ANCESTRAL, PLANTE);
        plume.espace(6);
        plume.titre(Livre.HERBORISTE.titre());
        plume.noteCentree(mot("herboriste.garde"));
    }

    private static void sommaire(Plume plume) {
        plume.titre(mot("sommaire"));
        CHAPITRES.forEach(chapitre -> plume.lien(mot(chapitre.nom()), chapitre.page(), 13, Plume.ENCRE));
    }

    // LES HERBES

    /** Un ginseng qui grandit, d'un stade à l'autre. */
    private static void pousse(Plume plume) {
        plume.titre(mot("herbes"));
        HerbStage[] stades = HerbStage.values();
        float part = PagesLivre.remplissage();
        HerbStage stade = stades[Math.min(stades.length - 1, (int) (part * stades.length))];
        plume.espace(8);
        plume.plante(CTDHerbs.GINSENG.plant().get(), stade, PLANTE);
        plume.espace(4);
        plume.noteCentree(stade.displayName());
        plume.espace(4);
        plume.jauge(part);
        plume.note(mot("herbes.stades"));
    }

    private static void herbes(Plume plume) {
        plume.point(mot("herbes.sol"));
        plume.point(mot("herbes.temps", Component.translatable("formation.ctdmod.eternal_spring").withColor(Plume.VERMILLON)));
        plume.point(mot("herbes.couper", CTDHerbs.JADE_SHEARS.get().getDescription().copy().withColor(Plume.VERMILLON)));
        plume.point(mot("herbes.garder", CTDHerbs.SANDALWOOD_BOX.get().getDescription().copy().withColor(Plume.VERMILLON)));
    }

    /** Celles des pilules, et ce qu'il leur faut. */
    private static void communes(Plume plume) {
        plume.titre(mot("herbes.communes"));
        CTDHerbs.wild().stream().filter(herbe -> herbe.item().get().constitution().isEmpty() && !(herbe.plant().get() instanceof PoisonHerbBlock))
            .forEach(herbe -> besoin(plume, herbe));
    }

    private static void besoin(Plume plume, CTDHerbs.Herb herbe) {
        plume.objet(herbe.item().get().ofYears(HerbAge.OLDEST), herbe.plant().get().need().description());
    }

    /** Celles qui changent un corps, et en quoi. */
    private static void rares(Plume plume) {
        plume.titre(mot("herbes.rares"));
        CTDHerbs.all().forEach(herbe -> herbe.item().get().constitution()
            .ifPresent(don -> plume.objet(herbe.item().get().ofYears(HerbAge.OLDEST), don.displayName())));
        plume.trait();
        plume.note(mot("herbes.manger"));
    }

    // LEURS GARDIENS

    private static void betes(Plume plume) {
        plume.titre(mot("gardiens"));
        GuardianKind bete = enCours(GuardianKind.values());
        float age = age();
        plume.creature(BETE, BETE_HAUTE, (pose, buffers, lumiere, teinte) -> new BeastPainter(pose, buffers, lumiere, teinte)
            .draw(bete, BeastPose.walking(age, 24)));
        plume.sousTitreCentre(CTDGuardians.type(bete).getDescription());
        plume.espace(4);
        plume.noteCentree(mot("gardiens.1"));
    }

    /** La même bête : son allure et ce qu'on trouve près d'elle. Ce qu'elle fait, le joueur le découvre. */
    private static void gardiens(Plume plume) {
        GuardianKind bete = enCours(GuardianKind.values());
        plume.sousTitre(CTDGuardians.type(bete).getDescription());
        plume.espace(3);
        plume.texte(mot("gardiens." + bete.getSerializedName()));
        plume.trait();
        plume.sousTitre(mot("gardiens.veille"));
        plume.espace(2);
        plume.rangee(CTDGuardians.herbs(bete).stream().map(herbe -> herbe.item().get().ofYears(HerbAge.OLDEST)).toList());
        plume.sousTitre(mot("gardiens.laisse"));
        plume.espace(2);
        plume.rangee(List.of(CTDItems.SPIRIT_CRYSTAL.stack(1)));
    }

    // LES VENINS

    private static void venins(Plume plume) {
        plume.titre(mot("herbes.venins"));
        CTDHerbs.all().stream().filter(herbe -> herbe.plant().get() instanceof PoisonHerbBlock).forEach(herbe -> besoin(plume, herbe));
        plume.trait();
        plume.note(mot("herbes.toucher"));
    }

    private static void insectes(Plume plume) {
        plume.titre(mot("insectes"));
        InsectKind insecte = enCours(InsectKind.values());
        float age = age();
        plume.espace(6);
        plume.creature(INSECTE, INSECTE_HAUT, (pose, buffers, lumiere, teinte) -> new InsectPainter(pose, buffers, lumiere, teinte)
            .draw(insecte, age * PAS, PAS, age));
        plume.sousTitreCentre(insecte.displayName());
        plume.noteCentree(mot("insectes." + insecte.getSerializedName()));
    }

    private static void elever(Plume plume) {
        plume.titre(mot("insectes.elever"));
        plume.point(mot("insectes.attraper", CTDBlocks.INSECT_JAR.block().getName().withColor(Plume.VERMILLON)));
        plume.point(mot("insectes.nourrir"));
        plume.point(mot("insectes.venin", InsectSettings.DIGESTION / TICKS_PAR_MINUTE));
        plume.point(mot("insectes.grandir"));
    }

    private static void fioles(Plume plume) {
        plume.titre(mot("fioles"));
        for (InsectKind insecte : InsectKind.values()) {
            plume.objet(CTDInsects.VENOM.get().of(new Venom(insecte, HerbStage.ANCESTRAL)), Component.translatable("tooltip.ctdmod.venom." + insecte.getSerializedName()));
        }
        plume.trait();
        plume.note(mot("fioles.arme", InsectSettings.BLOWS));
    }

    // LES REMÈDES

    private static void remedes(Plume plume) {
        plume.titre(mot("remedes"));
        plume.point(mot("remedes.secher", CTDBlocks.DRYING_RACK.block().getName().withColor(Plume.VERMILLON), RemedySettings.DRYING / TICKS_PAR_MINUTE));
        plume.point(mot("remedes.piler", CTDBlocks.MORTAR.block().getName().withColor(Plume.VERMILLON)));
        plume.point(mot("remedes.finir"));
    }

    private static void preparer(Plume plume) {
        plume.titre(mot("remedes.outils"));
        plume.objet(CTDBlocks.DRYING_RACK.stack(), mot("remedes.outils.sechoir"));
        plume.objet(CTDBlocks.MORTAR.stack(), mot("remedes.outils.mortier"));
        plume.trait();
        plume.note(mot("remedes.stade"));
        plume.note(mot("remedes.autrui"));
    }

    private static void infusions(Plume plume) {
        remedesDe(plume, "infusions", "infusion", CTDRemedies.INFUSION.get());
    }

    private static void cataplasmes(Plume plume) {
        remedesDe(plume, "cataplasmes", "poultice", CTDRemedies.POULTICE.get());
    }

    private static void remedesDe(Plume plume, String titre, String forme, RemedyItem objet) {
        plume.titre(mot("remedes." + titre));
        for (RemedyKind sorte : RemedyKind.values()) {
            if (sorte.isCrossed()) {
                continue;
            }
            plume.objet(objet.of(new Remedy(sorte, HerbStage.ANCESTRAL), 1), Component.translatable("tooltip.ctdmod." + forme + "." + sorte.getSerializedName()));
        }
    }

    // LE JARDIN

    private static void jardin(Plume plume) {
        plume.titre(mot("jardin"));
        plume.point(mot("jardin.terre", CTDBlocks.SPIRIT_SOIL.block().getName().withColor(Plume.VERMILLON)));
        plume.point(mot("jardin.charger", CTDItems.SPIRIT_CRYSTAL.get().getDescription().copy().withColor(Plume.VERMILLON)));
        plume.point(mot("jardin.boire"));
    }

    private static void voisines(Plume plume) {
        plume.titre(mot("jardin.voisines"));
        plume.point(mot("jardin.voisines.element"));
        plume.point(mot("jardin.voisines.nourrir"));
        plume.point(mot("jardin.voisines.etouffer"));
    }

    /** Les herbes sauvages de chaque élément. */
    private static void elements(Plume plume) {
        plume.titre(mot("jardin.elements"));
        for (ForgeElement element : ForgeElement.values()) {
            plume.rangee(element.displayName().copy().withColor(Plume.ENCRE), herbes(element));
        }
    }

    /** Celles que l'on trouve ; les croisements restent à découvrir. */
    private static List<ItemStack> herbes(ForgeElement element) {
        return CTDHerbs.wild().stream().filter(herbe -> herbe.plant().get().element() == element)
            .map(herbe -> herbe.item().get().ofYears(HerbAge.OLDEST)).toList();
    }

    private static void abeilles(Plume plume) {
        plume.titre(mot("jardin.abeilles"));
        float age = age();
        plume.espace(6);
        plume.creature(ABEILLE, ABEILLE_HAUTE, (pose, buffers, lumiere, teinte) -> abeille(pose, buffers, lumiere, age));
        plume.sousTitreCentre(CTDGarden.SPIRIT_BEE.get().getDescription());
        plume.noteCentree(mot("jardin.abeilles.note"));
    }

    /** Une vraie abeille, qui n'est pas dans le monde. */
    private static void abeille(PoseStack pose, MultiBufferSource buffers, int lumiere, float age) {
        Minecraft jeu = Minecraft.getInstance();
        SpiritBee abeille = CTDGarden.SPIRIT_BEE.get().create(jeu.level);
        abeille.setOnGround(false);
        abeille.tickCount = (int) age;
        pose.pushPose();
        pose.translate(0, 0.35 + 0.05 * Math.sin(age * 0.1), 0);
        jeu.getEntityRenderDispatcher().getRenderer(abeille).render(abeille, 0, age % 1, pose, buffers, lumiere);
        pose.popPose();
    }

    private static void ruche(Plume plume) {
        plume.titre(mot("jardin.ruche"));
        plume.objet(CTDBlocks.SPIRIT_HIVE.stack(), mot("jardin.ruche.faire"));
        plume.objet(CTDGarden.SPIRIT_HONEY.stack(), Component.translatable("tooltip.ctdmod.spirit_honey"));
        plume.trait();
        plume.note(mot("jardin.ruche.miel"));
        plume.note(mot("jardin.ruche.fumee"));
    }

    private static void croiser(Plume plume) {
        plume.titre(mot("jardin.croiser"));
        plume.point(mot("jardin.croiser.pollen"));
        plume.point(mot("jardin.croiser.naitre"));
        plume.point(mot("jardin.croiser.trouver"));
    }

    // LES ARBRES

    private static void arbres(Plume plume) {
        plume.titre(mot("arbres"));
        plume.point(mot("arbres.lents"));
        plume.point(mot("arbres.terre", CTDBlocks.SPIRIT_SOIL.block().getName().withColor(Plume.VERMILLON)));
        plume.point(mot("arbres.or"));
    }

    private static void recolter(Plume plume) {
        plume.titre(mot("arbres.recolte"));
        plume.objet(CTDOrchard.SPIRIT_PEACH.stack(), mot("arbres.recolte.peche"));
        plume.objet(CTDOrchard.TEA_LEAVES.stack(), mot("arbres.recolte.the"));
        plume.objet(CTDOrchard.JADE_BAMBOO.stack(), mot("arbres.recolte.bambou"));
    }

    // LA CUISINE

    private static void cuisine(Plume plume) {
        plume.titre(mot("cuisine"));
        plume.point(mot("cuisine.marmite", CTDBlocks.COOKING_POT.block().getName().withColor(Plume.VERMILLON)));
        plume.point(mot("cuisine.feu"));
        plume.point(mot("cuisine.moment"));
        plume.point(mot("cuisine.age"));
    }

    private static void geste(Plume plume) {
        plume.titre(mot("cuisine.geste"));
        plume.point(mot("cuisine.geste.feu"));
        plume.point(mot("cuisine.geste.signe"));
        plume.objet(CTDCuisine.FAN.get().getDefaultInstance(), mot("cuisine.geste.eventail"));
        plume.objet(CTDCuisine.LADLE.get().getDefaultInstance(), mot("cuisine.geste.louche"));
    }

    private static void platsLegers(Plume plume) {
        plats(plume, "cuisine.plats", 0);
    }

    private static void platsNourrissants(Plume plume) {
        plats(plume, "cuisine.plats.suite", PLATS_PAR_PAGE);
    }

    private static void plats(Plume plume, String titre, int premier) {
        plume.titre(mot(titre));
        Dish.RECIPES.stream().skip(premier).limit(PLATS_PAR_PAGE).forEach(plat -> plat(plume, plat));
    }

    /** Une recette que le joueur n'a pas encore réussie n'est qu'une ombre. */
    private static void plat(Plume plume, Dish plat) {
        ItemStack bol = CTDCuisine.dish(plat).getDefaultInstance();
        if (Minecraft.getInstance().player != null && KnownDishes.has(Minecraft.getInstance().player, plat)) {
            plume.recette(bol, plat.ingredients(), plat.heat().ordinal() + 1);
        } else {
            plume.ombre(bol, mot("cuisine.inconnu"));
        }
    }

    private static void legendes(Plume plume) {
        plume.titre(mot("cuisine.legendes"));
        Dish.RECIPES.stream().filter(plat -> plat.beast().isPresent()).limit(LEGENDES_PAR_PAGE).forEach(plat -> plat(plume, plat));
    }

    private static void legendesSuite(Plume plume) {
        plume.titre(mot("cuisine.legendes.suite"));
        Dish.RECIPES.stream().filter(plat -> plat.beast().isPresent()).skip(LEGENDES_PAR_PAGE).forEach(plat -> plat(plume, plat));
        plume.trait();
        plume.note(mot("cuisine.essais"));
    }

    private static void epices(Plume plume) {
        plume.titre(mot("cuisine.epices"));
        plume.note(mot("cuisine.epices.quand"));
        for (Seasoning epice : Seasoning.values()) {
            plume.objet(epice.stack(), epice.description());
        }
    }

    private static void banquet(Plume plume) {
        plume.titre(mot("cuisine.banquet"));
        plume.point(mot("cuisine.banquet.remplir", CTDBlocks.FEAST.block().getName().withColor(Plume.VERMILLON)));
        plume.point(mot("cuisine.banquet.part"));
        plume.point(mot("cuisine.banquet.convives"));
        plume.trait();
        plume.note(mot("cuisine.un"));
    }

    private static void saisons(Plume plume) {
        plume.titre(mot("saisons"));
        plume.point(mot("saisons.pousse"));
        for (Season saison : Season.values()) {
            plume.rangee(saison.displayName(), herbes(saison.element()));
        }
        plume.trait();
        plume.note(mot("saisons.toit"));
        plume.note(mot("saisons.ciel"));
    }

    private static void village(Plume plume) {
        plume.titre(mot("village"));
        plume.objet(CTDBlocks.HERB_STALL.stack(), mot("village.etal"));
        plume.point(mot("village.vendre"));
        plume.point(mot("village.acheter", CTDItems.SPIRIT_CRYSTAL.get().getDescription().copy().withColor(Plume.VERMILLON)));
        plume.trait();
        plume.note(mot("village.rare"));
    }
}
