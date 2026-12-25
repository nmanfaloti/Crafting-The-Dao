package net.ctd.ctdmod.client.formation.sect;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.formation.sect.SectGroup;
import net.ctd.ctdmod.formation.sect.SectLine;

/** What can be done with a group of the list. */
final class GroupDetail {
    private static final int GAP = 3;
    private static final int BUTTON_HEIGHT = 14;

    private GroupDetail() {
    }

    static UiElement of(SectGroup group, SectView view, int width) {
        long running = view.lines().stream().filter(line -> line.group() == group.id()
                && line.entry().state().isRunning()).count();
        long all = view.lines().stream().map(SectLine::group).filter(id -> id == group.id()).count();
        int half = (width - GAP) / 2;
        UiContainer detail = UiContainer.column(GAP,
                UiLabel.of(view.groupName(group.id())).color(UiTheme.TEXT_TITLE).wrap(width),
                UiLabel.of(SectScreen.text("group.running", running, all)).color(UiTheme.TEXT_HINT).wrap(width),
                UiContainer.row(GAP,
                        new UiButton(half, BUTTON_HEIGHT, SectScreen.text("group.turn_on"),
                                () -> SectScreen.send(SectEdit.TURN_ON, SectEdit.Args.of(group.id())))
                                .enabledWhen(() -> running < all),
                        new SureButton(half, BUTTON_HEIGHT, SectScreen.text("group.turn_off"),
                                () -> SectScreen.send(SectEdit.TURN_OFF, SectEdit.Args.of(group.id())))
                                .enabledWhen(() -> running > 0)));
        if (group.id() != SectGroup.NONE) {
            detail.add(new SureButton(width, BUTTON_HEIGHT, SectScreen.text("group.delete"),
                    () -> SectScreen.send(SectEdit.DELETE_GROUP, SectEdit.Args.of(group.id())))
                    .tooltip(SectScreen.text("group.delete.tip")));
        }
        return detail.add(UiLabel.of(SectScreen.text("group.drag")).color(UiTheme.TEXT_HINT).wrap(width)).batched();
    }
}
