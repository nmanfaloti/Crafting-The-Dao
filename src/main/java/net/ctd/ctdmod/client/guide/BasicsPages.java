package net.ctd.ctdmod.client.guide;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.formation.FormationKeys;
import net.ctd.ctdmod.client.guide.TextPage.Section;
import net.ctd.ctdmod.core.definition.CTDDataMaps;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationGuard;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationSupport;
import net.ctd.ctdmod.formation.MentalLink;
import net.ctd.ctdmod.formation.QiGift;
import net.ctd.ctdmod.formation.QiRuneCost;
import net.ctd.ctdmod.formation.breach.BreachRules;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.guest.Invitations;
import net.ctd.ctdmod.formation.journal.LowEnergyWatch;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneSupport;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** The first pages of the guide: how the formations work. Their numbers come from the rules of the game. */
final class BasicsPages {
    private static final int TICKS_PER_MINUTE = SharedConstants.TICKS_PER_MINUTE;

    private BasicsPages() {
    }

    static List<GuidePage> of(List<Holder.Reference<Formation>> formations,
            List<Holder.Reference<FormationRune>> runes, BreachRules breach) {
        List<GuidePage> pages = new ArrayList<>(List.of(firstFormation(), energy(), protection(), breach(breach)));
        // The formations of the mod all follow the same rules for the runes
        formations.stream().map(formation -> formation.value().runes())
                .filter(support -> !support.effects().isEmpty()).findFirst().ifPresent(support -> {
                    pages.add(drawing(support));
                    pages.add(harmony(support, runes));
                });
        return pages;
    }

    private static GuidePage firstFormation() {
        return page("first_formation",
                section("first_formation.brush", 5),
                section("first_formation.qi", 2, QiRuneCost.MIN_LEVEL.displayName(), QiRuneCost.QI_PER_RUNE),
                section("first_formation.flags", 6, FormationSupport.FLAGS.minLevel().displayName()));
    }

    private static GuidePage energy() {
        return page("energy",
                new Section(GuideWriter.text("energy.crystals"), fuels()),
                new Section(GuideWriter.text("energy.mastery"), Arrays.stream(FormationLevel.values())
                        .map(level -> GuideWriter.text("energy.level", level.displayName(), level.requiredXp()))
                        .toList()),
                section("energy.qi", 3, Component.keybind(FormationKeys.GIVE_QI.getName()),
                        FormationEffect.percent(QiGift.SHARE)),
                section("energy.progress", 2),
                section("energy.link", 3, RuneEffect.number((float) MentalLink.FULL_POWER_DISTANCE),
                        FormationEffect.percent(MentalLink.MIN_EFFICIENCY),
                        RuneEffect.number((float) MentalLink.WEAKEST_DISTANCE),
                        FormationLevel.GRANDMASTER.displayName()));
    }

    private static List<Component> fuels() {
        List<Component> lines = new ArrayList<>(List.of(GuideWriter.text("energy.all")));
        BuiltInRegistries.ITEM.getDataMap(CTDDataMaps.FORMATION_FUEL).forEach((key, fuel) -> {
            Item item = BuiltInRegistries.ITEM.get(key);
            Arrays.stream(ItemGrade.values()).filter(fuel.durations()::containsKey).forEach(grade -> lines.add(
                    GuideWriter.text("energy.fuel", item.getDescription(), grade.displayName(),
                            fuel.durations().get(grade) / TICKS_PER_MINUTE)));
        });
        return lines;
    }

    private static GuidePage protection() {
        return page("protection",
                section("protection.how", 4),
                new Section(GuideWriter.text("protection.time"), Arrays.stream(FormationLevel.values())
                        .map(level -> GuideWriter.text("protection.seconds", level.displayName(),
                                FormationGuard.breakSeconds(level))).toList()),
                section("protection.guests", 4, Invitations.GRACE_SECONDS,
                        Component.keybind(FormationKeys.SECT.getName())),
                section("protection.sect", 2, Component.keybind(FormationKeys.SECT.getName())),
                section("protection.alerts", 3, LowEnergyWatch.LOW_MINUTES),
                section("protection.mask", 3, Component.keybind(FormationKeys.MASK.getName())));
    }

    private static GuidePage breach(BreachRules rules) {
        return page("breach",
                section("breach.eye", 2, FormationEffect.percent(rules.probeQi())),
                section("breach.seal", 4, rules.mistakes(), FormationEffect.percent(rules.failureQi())),
                section("breach.after", 2, rules.breachedSeconds(), FormationEffect.percent(rules.repairQi())));
    }

    private static GuidePage drawing(RuneSupport support) {
        List<Component> slots = Arrays.stream(FormationLevel.values()).map(level -> GuideWriter.text("drawing.slots",
                level.displayName(), support.slotsAt(level), support.rareSlotsAt(level))).toList();
        return page("drawing",
                section("drawing.how", 4),
                new Section(GuideWriter.text("drawing.count"), slots),
                section("drawing.rules", 4, FormationEffect.percent(support.energyUse())));
    }

    private static GuidePage harmony(RuneSupport support, List<Holder.Reference<FormationRune>> runes) {
        Map<ResourceKey<FormationRune>, FormationRune> byKey = new LinkedHashMap<>();
        runes.forEach(rune -> byKey.put(rune.key(), rune.value()));
        List<Component> good = cycles(byKey);
        good.add(GuideWriter.text("harmony.good.strength", FormationEffect.percent(support.harmonyBonus())));
        List<Component> bad = new ArrayList<>();
        byKey.forEach((key, rune) -> rune.opposes().filter(byKey::containsKey).ifPresent(other -> bad.add(
                GuideWriter.text("harmony.bad.pair", GuideWriter.runeName(key, rune),
                        GuideWriter.runeName(other, byKey.get(other))))));
        bad.add(GuideWriter.text("harmony.bad.strength", FormationEffect.percent(support.conflictFactor())));
        bad.add(GuideWriter.text("harmony.bad.settled"));
        return page("harmony",
                new Section(GuideWriter.text("harmony.good"), good),
                new Section(GuideWriter.text("harmony.bad"), bad));
    }

    /** The runes that nourish each other, one line for each chain. */
    private static List<Component> cycles(Map<ResourceKey<FormationRune>, FormationRune> runes) {
        List<Component> lines = new ArrayList<>();
        Set<ResourceKey<FormationRune>> shown = new HashSet<>();
        runes.forEach((first, rune) -> {
            if (rune.nourishes().isEmpty() || shown.contains(first)) {
                return;
            }
            MutableComponent line = Component.empty().append(GuideWriter.runeName(first, rune));
            Optional<ResourceKey<FormationRune>> next = Optional.of(first);
            while (next.isPresent() && shown.add(next.get())) {
                next = runes.get(next.get()).nourishes().filter(runes::containsKey);
                next.ifPresent(key -> line.append(" → ").append(GuideWriter.runeName(key, runes.get(key))));
            }
            lines.add(line);
        });
        return lines;
    }

    private static GuidePage page(String name, Section... sections) {
        return new TextPage(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "basics/" + name),
                GuideWriter.text("page." + name), List.of(sections));
    }

    /** A section whose lines are the texts {@code key.1}, {@code key.2}... which all get the same arguments. */
    private static Section section(String key, int lines, Object... args) {
        return new Section(GuideWriter.text(key), IntStream.rangeClosed(1, lines)
                .mapToObj(line -> GuideWriter.text(key + "." + line, args)).toList());
    }
}
