package net.ctd.ctdmod.client.guide;

import java.util.Arrays;
import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.Discoveries;
import net.ctd.ctdmod.formation.DiscoveryRules;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationKnowledge;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.VillagerProfession;

/** The formations that the player does not know yet, and where to look for them. */
record DiscoveryPage(RegistryAccess registries) implements GuidePage {
    static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "basics/discovery");
    private static final int COPY_LINES = 3;

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public Component title() {
        return GuideWriter.text("page.discovery");
    }

    /** How many formations the player knows, out of all of them. */
    Component count() {
        Registry<Formation> all = registries.registryOrThrow(CTDRegistries.FORMATION);
        return GuideWriter.text("discovery.count", known().countIn(all), all.size());
    }

    private static Discoveries<Formation> known() {
        return FormationKnowledge.of(Minecraft.getInstance().player);
    }

    @Override
    public void write(GuideWriter writer) {
        writer.paragraph(count());
        writer.paragraph(GuideWriter.text("discovery.how"));
        DiscoveryRules rules = DiscoveryRules.of(registries);
        Discoveries<Formation> known = known();
        Arrays.stream(FormationLevel.values()).forEach(level -> writeLevel(writer, rules, known, level));
        writer.heading(GuideWriter.text("discovery.breach"));
        writer.line(GuideWriter.text("discovery.breach.1"));
        writer.heading(GuideWriter.text("discovery.copy"));
        for (int line = 1; line <= COPY_LINES; line++) {
            writer.line(GuideWriter.text("discovery.copy." + line));
        }
    }

    private void writeLevel(GuideWriter writer, DiscoveryRules rules, Discoveries<Formation> known,
            FormationLevel level) {
        Registry<Formation> all = registries.registryOrThrow(CTDRegistries.FORMATION);
        List<ResourceKey<Formation>> missing = all.holders()
                .filter(formation -> formation.value().minLevel() == level && !known.has(formation.key()))
                .map(formation -> formation.key()).toList();
        writer.heading(level.displayName());
        if (missing.isEmpty()) {
            writer.hint(GuideWriter.text("discovery.none"));
            return;
        }
        writer.paragraph(GuideWriter.text("discovery.missing", missing.size()));
        rules.places().stream().filter(place -> isUseful(rules.givenBy(place, registries), missing))
                .forEach(place -> writer.line(place.chance() == 1 ? GuideWriter.text("discovery.always", place.name())
                        : GuideWriter.text("discovery.chance", place.name(), FormationEffect.percent(place.chance()))));
        rules.merchants().stream().filter(merchant -> isUseful(rules.soldBy(merchant, registries), missing))
                .forEach(merchant -> writer.line(seller(merchant)));
    }

    private static boolean isUseful(List<ResourceKey<Formation>> given, List<ResourceKey<Formation>> missing) {
        return given.stream().anyMatch(missing::contains);
    }

    private static Component seller(DiscoveryRules.Merchant merchant) {
        return merchant.profession()
                .map(profession -> GuideWriter.text("discovery.villager", nameOf(profession),
                        merchant.professionLevel(), merchant.emeralds()))
                .orElseGet(() -> GuideWriter.text("discovery.wanderer", EntityType.WANDERING_TRADER.getDescription(),
                        merchant.emeralds()));
    }

    /** The same name as over their head. */
    private static Component nameOf(VillagerProfession profession) {
        ResourceLocation id = BuiltInRegistries.VILLAGER_PROFESSION.getKey(profession);
        String mod = id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) ? "" : id.getNamespace() + ".";
        return Component.translatable(EntityType.VILLAGER.getDescriptionId() + "." + mod + id.getPath());
    }
}
