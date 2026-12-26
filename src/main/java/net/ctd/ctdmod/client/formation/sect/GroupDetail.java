package net.ctd.ctdmod.client.formation.sect;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.formation.sect.SectGroup;
import net.ctd.ctdmod.formation.sect.SectLine;

/** What can be done with a group of the list. */
final class GroupDetail {
    private static final int GAP = 3;

    private GroupDetail() {
    }

    static UiElement of(SectGroup group, SectView view, int width) {
        long running = view.lines().stream().filter(line -> line.group() == group.id()
                && line.entry().state().isRunning()).count();
        long all = view.lines().stream().map(SectLine::group).filter(id -> id == group.id()).count();
        int half = (width - GAP) / 2;
        UiContainer detail = UiContainer.column(GAP,
                Page.hint(SectScreen.text("group.running", running, all)).wrap(width),
                UiContainer.row(GAP,
                        Page.button(half, SectScreen.text("group.turn_on"),
                                () -> SectScreen.send(SectEdit.TURN_ON, SectEdit.Args.of(group.id())))
                                .enabledWhen(() -> running < all),
                        new SureButton(half, SectScreen.text("group.turn_off"),
                                () -> SectScreen.send(SectEdit.TURN_OFF, SectEdit.Args.of(group.id())))
                                .enabledWhen(() -> running > 0)));
        if (group.id() != SectGroup.NONE) {
            detail.add(new SureButton(width, SectScreen.text("group.delete"),
                    () -> SectScreen.send(SectEdit.DELETE_GROUP, SectEdit.Args.of(group.id())))
                    .tooltip(SectScreen.text("group.delete.tip")));
        }
        return detail.add(Page.hint(SectScreen.text("group.drag")).wrap(width)).batched();
    }
}
