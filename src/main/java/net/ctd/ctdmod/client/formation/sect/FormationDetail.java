package net.ctd.ctdmod.client.formation.sect;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.client.formation.JournalView;
import net.ctd.ctdmod.client.formation.RuneSlotView;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiPerTick;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.formation.FormationAction;
import net.ctd.ctdmod.formation.rune.RuneInsight;
import net.ctd.ctdmod.formation.sect.SectDetail;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.formation.sect.SectGroup;
import net.ctd.ctdmod.formation.sect.SectLine;
import net.ctd.ctdmod.formation.sect.SectState;
import net.ctd.ctdmod.formation.teleportation.TeleportationInsight;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** All about the formation chosen in the list, and its buttons. */
final class FormationDetail {
    private static final int GAP = 3;
    private static final int SECTION_GAP = 6;
    private static final int LINE_GAP = 2;
    private static final int BUTTON_HEIGHT = 14;
    /** On and alerts, then the group. */
    private static final int BUTTON_ROWS = 2;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;
    /** From the north, clockwise. */
    private static final List<String> WAYS = List.of("n", "ne", "e", "se", "s", "sw", "w", "nw");

    private final SectView view;
    private final int width;
    /** Whether the player chooses the group of the formation. */
    private boolean choosesGroup;

    /** What the detail is made from: it is made again when it changes. */
    private record Known(SectLine line, Optional<SectDetail> detail, Optional<Component> protector, Component group,
            Component distance) {
    }

    FormationDetail(SectView view, int width) {
        this.view = view;
        this.width = width;
    }

    void reset() {
        choosesGroup = false;
    }

    UiElement build(int height) {
        int infoHeight = height - (BUTTON_HEIGHT + GAP) * BUTTON_ROWS;
        int innerWidth = width - SCROLLBAR_ROOM;
        return UiContainer.column(GAP,
                new UiScrollPanel(infoHeight, SECTION_GAP, new UiLive<>(new UiPerTick<>(this::known),
                        known -> known.map(one -> showInfo(one, innerWidth)).orElseGet(UiContainer.column(0)::add)))
                        .visibleWhen(() -> !choosesGroup),
                new UiScrollPanel(infoHeight, GAP, new UiLive<>(view::allGroups,
                        groups -> showGroups(groups, innerWidth))).visibleWhen(() -> choosesGroup),
                new UiLive<>(view::chosenLine, line -> line.map(this::showButtons).orElseGet(UiContainer.column(0)::add)));
    }

    // INFORMATION

    private Optional<Known> known() {
        return view.chosenLine().map(line -> new Known(line, view.detail().filter(detail -> line.isThere()),
                view.protectorOf(line).map(SectLine::name), view.groupName(line.group()), distanceOf(line)));
    }

    private UiElement showInfo(Known known, int width) {
        SectLine line = known.line();
        UiContainer about = UiContainer.column(LINE_GAP).batched().add(
                UiLabel.of(line.name()).color(UiTheme.TEXT_TITLE).wrap(width),
                UiLabel.of(SectScreen.text("name", line.entry().name(), line.entry().level().displayName()))
                        .wrap(width),
                UiLabel.of(line.entry().state().label()).color(SectList.colorOf(line.entry().state())).wrap(width),
                hint(line.entry().energy(), width),
                hint(TeleportationInsight.placeName(line.core()), width));
        if (!known.distance().getString().isEmpty()) {
            about.add(hint(known.distance(), width));
        }
        known.protector().ifPresent(name -> about.add(hint(SectScreen.text("protected_by", name), width)));
        if (!line.isThere()) {
            about.add(UiLabel.of(SectScreen.text("away")).color(UiTheme.WARNING).wrap(width));
        }
        UiContainer info = UiContainer.column(SECTION_GAP, about);
        line.order().ifPresent(order -> info.add(button(line, order.name(), FormationAction.ORDER, width)
                .tooltip(order.description())));
        known.detail().ifPresent(detail -> {
            if (!detail.runes().isEmpty()) {
                info.add(section("runes", showRunes(detail.runes()), width));
            }
            info.add(section("journal", JournalView.of(detail.events(), width), width));
        });
        return info;
    }

    private static UiElement hint(Component text, int width) {
        return UiLabel.of(text).color(UiTheme.TEXT_HINT).wrap(width);
    }

    private static UiElement section(String name, UiElement content, int width) {
        return UiContainer.column(LINE_GAP,
                UiLabel.of(SectScreen.text(name)).color(UiTheme.TEXT_TITLE).wrap(width), content);
    }

    private static UiElement showRunes(List<SectDetail.Slot> slots) {
        UiContainer row = UiContainer.row(GAP);
        slots.forEach(slot -> row.add(slot.rune()
                .<UiElement>map(rune -> RuneSlotView.of(rune, slot.works())
                        .tooltip(RuneInsight.name(rune, Minecraft.getInstance().level)))
                .orElseGet(RuneSlotView::empty)));
        return row;
    }

    /** How far it is and on what side, or nothing in another dimension. */
    private static Component distanceOf(SectLine line) {
        double distance = SectFilter.distanceTo(line.core());
        if (distance == SectFilter.AWAY) {
            return Component.empty();
        }
        Vec3 from = Minecraft.getInstance().player.position();
        BlockPos to = line.core().pos();
        double turn = Mth.atan2(to.getX() + 0.5 - from.x, from.z - to.getZ() - 0.5) / Mth.TWO_PI;
        int way = Math.floorMod((int) Math.round(turn * WAYS.size()), WAYS.size());
        return SectScreen.text("distance", Math.round(distance), SectScreen.text("way." + WAYS.get(way)));
    }

    // BUTTONS

    private UiElement showButtons(SectLine line) {
        int half = (width - GAP) / 2;
        boolean isOn = line.entry().state().isRunning();
        UiButton toggle = button(line, SectScreen.text(isOn ? "turn_off" : "turn_on"), FormationAction.TOGGLE, half);
        toggle.enabledWhen(() -> line.isThere() && line.entry().state() != SectState.BREACHED);
        UiButton alerts = button(line, Component.translatable(
                "gui.ctdmod.formation.alerts." + (line.entry().alerts() ? "on" : "off")), FormationAction.ALERTS, half);
        Component group = SectScreen.text("group.of", view.groupName(line.group()));
        return UiContainer.column(GAP, UiContainer.row(GAP, toggle, alerts),
                new UiButton(width, BUTTON_HEIGHT, SectRow.fit(Minecraft.getInstance().font, group, width - GAP * 2),
                        () -> choosesGroup = !choosesGroup).tooltip(SectScreen.text("group.of.tip"))).batched();
    }

    private static UiButton button(SectLine line, Component label, FormationAction action, int width) {
        UiButton button = new UiButton(width, BUTTON_HEIGHT, label, () -> SectScreen.act(line, action));
        return line.isThere() ? button : button.enabledWhen(() -> false).tooltip(SectScreen.text("away"));
    }

    private UiElement showGroups(List<SectGroup> groups, int width) {
        UiContainer list = UiContainer.column(GAP,
                UiLabel.of(SectScreen.text("group.choose")).color(UiTheme.TEXT_TITLE).wrap(width));
        groups.forEach(group -> list.add(new UiButton(width, BUTTON_HEIGHT, Component.literal(group.name()), () -> {
            choosesGroup = false;
            view.chosenLine().ifPresent(line -> SectScreen.send(SectEdit.PUT_IN_GROUP,
                    SectEdit.Args.of(line.core(), group.id())));
        }).enabledWhen(() -> view.chosenLine().filter(line -> line.group() != group.id()).isPresent())));
        return list;
    }
}
