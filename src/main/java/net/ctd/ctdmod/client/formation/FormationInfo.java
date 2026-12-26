package net.ctd.ctdmod.client.formation;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.render.formation.RuneSlotHighlight;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiPerTick;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneInsight;
import net.ctd.ctdmod.formation.rune.RuneUse;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.insight.InsightTooltip.Line;
import net.ctd.ctdmod.menu.FormationMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;

/** What the screen of a formation tells: its state, its energy, its runes and what its effect adds. */
final class FormationInfo {
    private static final int LINE_GAP = 2;
    private static final int SECTION_GAP = 6;
    private static final int RUNE_GAP = 4;
    private static final int SLOTS_WIDTH = (RuneSlotView.SIZE + RUNE_GAP) * FormationShape.RUNE_SLOTS - RUNE_GAP;
    /** What the text of the button for the places needs. */
    private static final int PLACES_WIDTH = 124;

    /** A rune in its slot, or empty. */
    private record Slot(Optional<ResourceKey<FormationRune>> rune, Optional<RuneUse> use) {
    }

    private final FormationMenu menu;
    private final int width;

    private FormationInfo(FormationMenu menu, int width) {
        this.menu = menu;
        this.width = width;
    }

    /** @param close closes the screen */
    static UiElement of(FormationMenu menu, int width, Runnable close) {
        FormationInfo info = new FormationInfo(menu, width);
        Supplier<List<Line>> effect = info.reading(FormationRunner::addEffectInsight);
        return UiContainer.column(SECTION_GAP,
                info.lines(FormationInfo::addState),
                info.section("energy", info.lines(FormationRunner::addEnergyInsight)),
                info.section("runes", UiContainer.column(LINE_GAP * 2, info.slotsAndPlaces(close),
                        info.lines(FormationInfo::addRunes)))
                        .visibleWhen(() -> menu.formation().filter(FormationRunner::isBreached).isEmpty()),
                info.section("effect", info.lines(effect)).visibleWhen(() -> !effect.get().isEmpty()));
    }

    private UiElement section(String name, UiElement content) {
        return Page.section(FormationScreen.text(name), width, content);
    }

    private boolean isActive() {
        return menu.formation().filter(FormationRunner::isActive).isPresent();
    }

    // LINES

    /** Lines read again at each tick, as the tooltip of the centre does. */
    private UiElement lines(LineSource source) {
        return lines(reading(source));
    }

    private UiElement lines(Supplier<List<Line>> read) {
        return new UiLive<>(read, this::showLines);
    }

    private Supplier<List<Line>> reading(LineSource source) {
        return new UiPerTick<>(() -> read(source));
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
        lines.forEach(line -> column.add(Page.note(line.text()).color(line.kind().color()).wrap(width)));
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

    /** The button goes at the end of the slots if there is room. */
    private UiElement slotsAndPlaces(Runnable close) {
        UiElement slots = new UiLive<>(this::slots, this::showSlots).visibleWhen(this::isActive);
        int left = width - SLOTS_WIDTH - SECTION_GAP;
        return left >= PLACES_WIDTH
                ? UiContainer.row(SECTION_GAP, slots, placesButton(left, close)).align(UiContainer.Align.CENTER)
                : UiContainer.column(LINE_GAP * 2, slots, placesButton(width, close));
    }

    /** Lights up the places for runes in the world, which the screen would hide. */
    private UiElement placesButton(int width, Runnable close) {
        UiPerTick<Boolean> canShow = new UiPerTick<>(() -> menu.formation()
                .filter(formation -> RuneSlotHighlight.canShow(formation, Minecraft.getInstance().player)).isPresent());
        return Page.button(width,
                () -> FormationScreen.text(RuneSlotHighlight.isShown(menu.core()) ? "rune_places.hide" : "rune_places"),
                () -> {
                    RuneSlotHighlight.toggle(Minecraft.getInstance().level, menu.core());
                    close.run();
                }).tooltip(FormationScreen.text("rune_places.tip")).visibleWhen(canShow::get);
    }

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
