package net.ctd.ctdmod.client.formation.sect;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.client.formation.sect.SectView.Block;
import net.ctd.ctdmod.client.formation.sect.SectView.Choice;
import net.ctd.ctdmod.client.formation.sect.SectView.Row;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.formation.sect.SectLine;
import net.ctd.ctdmod.formation.sect.SectState;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/** The groups and their formations, which can be chosen, folded and dragged. */
final class SectList {
    private static final int GAP = 2;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;
    /** How far to the right the formations are from the title of their group. */
    private static final int INDENT = 8;
    private static final int UNDER_INDENT = 10;
    /** A click there folds the group. */
    private static final int ARROW_WIDTH = 12;
    private static final String FOLDED = "▶ ";
    private static final String UNFOLDED = "▼ ";
    private static final String PROBLEM = "! ";

    /** A group as it is on the screen now. */
    private record Shown(Block block, UiElement element) {
    }

    private final SectView view;
    private final SectDrag drag;
    private final Font font;
    private final int width;
    private final UiScrollPanel panel;
    private List<Shown> shown = List.of();

    SectList(SectView view, SectDrag drag, Font font, int width, int height) {
        this.view = view;
        this.drag = drag;
        this.font = font;
        this.width = width - SCROLLBAR_ROOM;
        panel = new UiScrollPanel(height, GAP, new UiLive<>(view::blocks, this::showAll),
                new UiSpacer(this.width, 0),
                UiLabel.of(this::remark).color(UiTheme.TEXT_HINT).wrap(this.width)
                        .visibleWhen(() -> !remark().getString().isEmpty()));
    }

    UiScrollPanel panel() {
        return panel;
    }

    private Component remark() {
        if (!view.isKnown()) {
            return Component.empty();
        }
        return view.lines().isEmpty() ? SectScreen.text("empty")
                : view.blocks().isEmpty() ? SectScreen.text("none_found") : Component.empty();
    }

    // THE LINES

    private UiElement showAll(List<Block> blocks) {
        UiContainer list = UiContainer.column(GAP).batched();
        List<Shown> built = new ArrayList<>();
        for (Block block : blocks) {
            UiContainer element = UiContainer.column(0, title(block));
            if (!block.isFolded()) {
                block.rows().forEach(row -> element.add(show(row)));
            }
            built.add(new Shown(block, element));
            list.add(element);
        }
        shown = List.copyOf(built);
        return list;
    }

    private UiElement title(Block block) {
        Choice choice = Choice.of(block.group());
        Component name = SectScreen.text("group.count", block.group().name(), block.count());
        String signs = (block.isFolded() ? FOLDED : UNFOLDED) + (block.hasProblem() ? PROBLEM : "");
        int room = width - SectRow.PADDING * 2 - font.width(signs);
        SectRow row = new SectRow(width, () -> view.isChosen(choice), (mouseX, mouseY) -> {
            if (mouseX < panel.x() + ARROW_WIDTH) {
                view.toggleFold(block.group().id());
            } else {
                view.choose(choice);
                drag.hold(block.group(), mouseX, mouseY);
            }
        }, UiLabel.of(Component.literal(signs).append(SectRow.fit(font, name, room)))
                .color(block.hasProblem() ? UiTheme.DANGER_TEXT : UiTheme.TEXT_TITLE));
        return row;
    }

    private UiElement show(Row row) {
        SectLine line = row.line();
        int indent = INDENT + (row.isUnder() ? UNDER_INDENT : 0);
        int rowWidth = width - indent;
        int room = rowWidth - SectRow.PADDING * 2;
        Component state = line.entry().state().label();
        Component energy = SectScreen.text("energy", line.entry().energy());
        return UiContainer.row(0, new UiSpacer(indent, 0),
                new SectRow(rowWidth, () -> view.isChosen(Choice.of(line)), (mouseX, mouseY) -> {
                    view.choose(Choice.of(line));
                    drag.hold(line, mouseX, mouseY);
                }, UiLabel.of(SectRow.fit(font, line.name(), room)),
                        UiContainer.row(0, UiLabel.of(state).color(colorOf(line.entry().state())),
                                UiLabel.of(SectRow.fit(font, energy, room - font.width(state)))
                                        .color(UiTheme.TEXT_HINT))));
    }

    static int colorOf(SectState state) {
        return state == SectState.OFF ? UiTheme.TEXT_HINT
                : state.isProblem() ? UiTheme.DANGER_TEXT : UiTheme.GOOD_TEXT;
    }

    // WHERE THINGS ARE, to drop some

    /** The group under the mouse, with where it is. */
    Optional<UiElement> elementOf(int group) {
        return shown.stream().filter(one -> one.block().group().id() == group).map(Shown::element).findFirst();
    }

    Optional<Block> blockAt(double mouseX, double mouseY) {
        return !panel.isMouseOver(mouseX, mouseY) ? Optional.empty() : shown.stream()
                .filter(one -> mouseY >= one.element().y() && mouseY < one.element().y() + one.element().height())
                .map(Shown::block).findFirst();
    }

    /** Before which of the groups of the player the mouse is, from 0 to their number. */
    int placeAt(double mouseY) {
        int most = view.groups().size();
        for (int i = 0; i < Math.min(most, shown.size()); i++) {
            UiElement element = shown.get(i).element();
            if (mouseY < element.y() + element.height() / 2.0) {
                return i;
            }
        }
        return most;
    }

    /** Height on the screen of the line between two groups. */
    int lineAt(int place) {
        return place < shown.size() ? shown.get(place).element().y() - GAP : panel.y() + panel.height();
    }
}
