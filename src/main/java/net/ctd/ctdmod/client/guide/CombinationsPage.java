package net.ctd.ctdmod.client.guide;

import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.render.formation.FormationVertices;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiTexture;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.rune.Discoveries;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneCombination;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** The secret combinations: what the player found, and how many are left. */
record CombinationsPage(RegistryAccess registries) implements GuidePage {
    private static final int EMBLEM_SIZE = 32;
    private static final int GAP = 6;
    private static final Component PLUS = Component.literal(" + ");

    @Override
    public ResourceLocation id() {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "basics/combinations");
    }

    @Override
    public Component title() {
        return GuideWriter.text("page.combinations");
    }

    @Override
    public void write(GuideWriter writer) {
        Registry<RuneCombination> combinations = registries.registryOrThrow(CTDRegistries.RUNE_COMBINATION);
        Discoveries discoveries = Discoveries.of(Minecraft.getInstance().player);
        int found = discoveries.countIn(combinations);
        writer.paragraph(GuideWriter.text("combinations.how"));
        writer.heading(GuideWriter.text("combinations.count", found, combinations.size()));
        combinations.holders().filter(one -> discoveries.has(one.key())).forEach(one -> writeFound(writer, one));
        for (int i = found; i < combinations.size(); i++) {
            writer.hint(GuideWriter.text("combinations.unknown"));
        }
    }

    private void writeFound(GuideWriter writer, Holder.Reference<RuneCombination> combination) {
        ResourceLocation emblem = FormationVertices.formationTexture(
                combination.key().location().withPrefix("emblem_"));
        writer.row(GAP, UiTexture.region(emblem, 0, 0, EMBLEM_SIZE, EMBLEM_SIZE, EMBLEM_SIZE, EMBLEM_SIZE),
                UiLabel.of(RuneCombination.displayName(combination.key())).color(UiTheme.TEXT_TITLE));
        writer.line(namesOf(combination.value().runes()));
        combination.value().describe().forEach(writer::line);
    }

    private Component namesOf(List<ResourceKey<FormationRune>> runes) {
        Registry<FormationRune> known = registries.registryOrThrow(CTDRegistries.FORMATION_RUNE);
        return ComponentUtils.formatList(runes.stream().filter(known::containsKey).toList(), PLUS,
                key -> GuideWriter.runeName(key, known.get(key)));
    }
}
