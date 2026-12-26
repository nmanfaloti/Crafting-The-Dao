package net.ctd.ctdmod.client.guide;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.render.formation.FormationVertices;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiTexture;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.Discoveries;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.fusion.FormationFusion;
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
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.function.Function;

/**
 * All the secrets of one kind: what the player found, and how many are left.
 *
 * @param name     in the keys of its texts
 * @param found    those the player already has
 * @param emblem   what comes before the name of a secret in the one of its picture
 * @param describe what it is made of, then what it does
 */
record SecretsPage<T>(String name, Registry<T> all, Function<Player, Discoveries<T>> found, String emblem,
        Function<ResourceKey<T>, Component> nameOf, Function<T, Component> madeOf,
        Function<T, List<Component>> describe) implements GuidePage {
    private static final int EMBLEM_SIZE = 32;
    private static final int GAP = 6;
    private static final Component PLUS = Component.literal(" + ");

    static SecretsPage<RuneCombination> combinations(RegistryAccess registries) {
        Registry<FormationRune> runes = registries.registryOrThrow(CTDRegistries.FORMATION_RUNE);
        return new SecretsPage<>("combinations", registries.registryOrThrow(CTDRegistries.RUNE_COMBINATION),
                RuneCombination::foundBy, "emblem_", RuneCombination::displayName,
                combination -> ComponentUtils.formatList(
                        combination.runes().stream().filter(runes::containsKey).toList(), PLUS,
                        key -> GuideWriter.runeName(key, runes.get(key))),
                RuneCombination::describe);
    }

    static SecretsPage<FormationFusion> fusions(RegistryAccess registries) {
        return new SecretsPage<>("fusions", registries.registryOrThrow(CTDRegistries.FORMATION_FUSION),
                FormationFusion::foundBy, "fusion_", FormationFusion::displayName,
                fusion -> ComponentUtils.formatList(fusion.formations(), PLUS,
                        member -> Formation.displayName(member.formation())),
                fusion -> fusion.power().describe());
    }

    @Override
    public ResourceLocation id() {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "basics/" + name);
    }

    @Override
    public Component title() {
        return GuideWriter.text("page." + name);
    }

    @Override
    public void write(GuideWriter writer) {
        Discoveries<T> discoveries = found.apply(Minecraft.getInstance().player);
        int count = discoveries.countIn(all);
        writer.paragraph(GuideWriter.text(name + ".how"));
        writer.heading(GuideWriter.text(name + ".count", count, all.size()));
        all.holders().filter(one -> discoveries.has(one.key())).forEach(one -> writeFound(writer, one));
        for (int i = count; i < all.size(); i++) {
            writer.hint(GuideWriter.text(name + ".unknown"));
        }
    }

    private void writeFound(GuideWriter writer, Holder.Reference<T> secret) {
        ResourceLocation picture = FormationVertices.formationTexture(secret.key().location().withPrefix(emblem));
        writer.row(GAP, UiTexture.region(picture, 0, 0, EMBLEM_SIZE, EMBLEM_SIZE, EMBLEM_SIZE, EMBLEM_SIZE),
                UiLabel.of(nameOf.apply(secret.key())).color(UiTheme.TEXT_TITLE));
        writer.line(madeOf.apply(secret.value()));
        describe.apply(secret.value()).forEach(writer::line);
    }
}
