package net.ctd.ctdmod.client.formation;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneInsight;
import net.ctd.ctdmod.formation.rune.RuneUse;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.insight.InsightTooltip.Line;
import net.ctd.ctdmod.menu.FormationMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;

/** What the screen of a formation tells: its state, its energy, its runes and what its effect adds. */
final class FormationInfo {
    private static final int LINE_GAP = 2;
    private static final int SECTION_GAP = 6;
    private static final int RUNE_GAP = 4;

    /** A rune in its slot, or empty. */
    private record Slot(Optional<ResourceKey<FormationRune>> rune, Optional<RuneUse> use) {
    }

    private final FormationMenu menu;
    private final int width;

    private FormationInfo(FormationMenu menu, int width) {
        this.menu = menu;
        this.width = width;
    }

    static UiElement of(FormationMenu menu, int width) {
        FormationInfo info = new FormationInfo(menu, width);
        return UiContainer.column(SECTION_GAP,
                info.lines(FormationInfo::addState),
                info.section("energy", info.lines(FormationRunner::addEnergyInsight)),
                info.section("runes", UiContainer.column(LINE_GAP,
                        new UiLive<>(info::slots, info::showSlots).visibleWhen(info::isActive),
                        info.lines(FormationInfo::addRunes)))
                        .visibleWhen(() -> menu.formation().filter(FormationRunner::isBreached).isEmpty()),
                info.section("effect", info.lines(FormationRunner::addEffectInsight))
                        .visibleWhen(() -> !info.read(FormationRunner::addEffectInsight).isEmpty()));
    }

    private UiContainer section(String name, UiElement content) {
        return UiContainer.column(LINE_GAP,
                UiLabel.of(FormationScreen.text(name)).color(UiTheme.TEXT_TITLE).wrap(width), content);
    }

    private boolean isActive() {
        return menu.formation().filter(FormationRunner::isActive).isPresent();
    }

    // LINES

    /** Lines read again at each frame, as the tooltip of the centre does. */
    private UiElement lines(LineSource source) {
        return new UiLive<>(() -> read(source), this::showLines);
    }

    private interface LineSource {
        void add(FormationRunner formation, InsightTooltip lines);
    }

    private List<Line> read(LineSource source) {
        InsightTooltip lines = new InsightTooltip();
        menu.formation().ifPresent(formation -> source.add(formation, lines));
        return List.copyOf(lines.lines());
    }

    private UiElement showLines(List<Line> lines) {
        UiContainer column = UiContainer.column(LINE_GAP);
        lines.forEach(line -> column.add(UiLabel.of(line.text()).color(line.kind().color()).wrap(width)));
        return column;
    }

    private static void addState(FormationRunner formation, InsightTooltip lines) {
        if (formation.isActive()) {
            FormationShape shape = formation.shape();
            lines.status(FormationScreen.text("zone", shape.describe(), shape.height()));
        }
        lines.status(FormationScreen.text("power", formation.powerLevel().displayName()));
        lines.status(FormationScreen.text("owner", formation.ownerName()));
    }

    private static void addRunes(FormationRunner formation, InsightTooltip lines) {
        if (formation.isActive()) {
            RuneInsight.addFormation(formation.runes(), formation.level(), lines);
        } else {
            lines.detail(FormationScreen.text("runes.off"));
        }
    }

    // SLOTS OF THE RUNES

    private List<Slot> slots() {
        return menu.formation().filter(FormationRunner::isActive).map(formation -> IntStream
                .range(0, FormationShape.RUNE_SLOTS).mapToObj(slot -> {
                    Optional<ResourceKey<FormationRune>> rune = formation.runes().runeIn(slot);
                    return new Slot(rune, rune.map(found -> formation.runes().useOf(slot)));
                }).toList()).orElse(List.of());
    }

    private UiElement showSlots(List<Slot> slots) {
        UiContainer row = UiContainer.row(RUNE_GAP);
        slots.forEach(slot -> row.add(showSlot(slot)));
        return row;
    }

    private UiElement showSlot(Slot slot) {
        if (slot.rune().isEmpty()) {
            return RuneSlotView.empty().tooltip(FormationScreen.text("runes.empty"));
        }
        ResourceKey<FormationRune> rune = slot.rune().get();
        RuneUse use = slot.use().orElseThrow();
        return RuneSlotView.of(rune, use.status() == RuneUse.Status.ACTIVE).tooltip(() -> describe(rune, use));
    }

    private List<Component> describe(ResourceKey<FormationRune> rune, RuneUse use) {
        InsightTooltip lines = new InsightTooltip();
        menu.formation().ifPresent(formation -> RuneInsight.addRune(rune, use, formation.level(), lines));
        return lines.lines().stream()
                .<Component>map(line -> line.text().copy().withColor(line.kind().color() & 0xFFFFFF)).toList();
    }
}
