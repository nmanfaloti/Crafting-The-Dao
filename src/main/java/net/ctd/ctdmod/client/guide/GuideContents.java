package net.ctd.ctdmod.client.guide;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.Discoveries;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationKnowledge;
import net.ctd.ctdmod.formation.breach.BreachRules;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** All the pages of the guide, by chapter. There is one for each formation that the player knows, and
 * for each rune. */
record GuideContents(List<Chapter> chapters) {
    /** @param name in the key of its title, also used to remember that it is folded */
    record Chapter(String name, List<GuidePage> pages) {
        Component title() {
            return GuideWriter.text("chapter." + name);
        }

        boolean has(GuidePage page) {
            return pages.contains(page);
        }
    }

    static GuideContents of(RegistryAccess registries) {
        List<Holder.Reference<Formation>> formations = registries.registryOrThrow(CTDRegistries.FORMATION).holders()
                .sorted(Comparator.comparing((Holder.Reference<Formation> formation) -> formation.value().minLevel())
                        .thenComparing(formation -> Formation.displayName(formation.key()).getString()))
                .toList();
        List<Holder.Reference<FormationRune>> runes = registries.registryOrThrow(CTDRegistries.FORMATION_RUNE)
                .holders()
                .sorted(Comparator.comparing((Holder.Reference<FormationRune> rune) -> rune.value().rare())
                        .thenComparing(rune -> rune.value().order()))
                .toList();
        List<GuidePage> basics = new ArrayList<>(BasicsPages.of(formations, runes, BreachRules.of(registries)));
        DiscoveryPage discovery = new DiscoveryPage(registries);
        basics.set(0, new WelcomePage(discovery, basics.getFirst()));
        basics.add(1, discovery);
        basics.add(SecretsPage.combinations(registries));
        basics.add(SecretsPage.fusions(registries));
        Discoveries<Formation> discovered = FormationKnowledge.of(Minecraft.getInstance().player);
        List<Holder.Reference<Formation>> known =
                formations.stream().filter(formation -> discovered.has(formation.key())).toList();
        return new GuideContents(List.of(
                new Chapter("basics", basics),
                new Chapter("formations", known.stream().<GuidePage>map(
                        formation -> new FormationPage(formation.key(), formation.value(), runes)).toList()),
                new Chapter("runes", runes.stream().<GuidePage>map(
                        rune -> new RunePage(rune.key(), rune.value(), runes, known)).toList())));
    }

    Optional<GuidePage> page(ResourceLocation id) {
        return chapters.stream().flatMap(chapter -> chapter.pages().stream()).filter(page -> page.id().equals(id))
                .findFirst();
    }

    GuidePage firstPage() {
        return chapters.getFirst().pages().getFirst();
    }
}
