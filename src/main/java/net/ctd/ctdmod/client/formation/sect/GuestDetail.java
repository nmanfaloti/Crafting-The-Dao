package net.ctd.ctdmod.client.formation.sect;

import net.ctd.ctdmod.client.formation.FormationScreen;
import net.ctd.ctdmod.client.formation.sect.GuestsView.Shown;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageHead;
import net.ctd.ctdmod.client.page.PageRule;
import net.ctd.ctdmod.client.page.PageSides;
import net.ctd.ctdmod.client.page.PageSign;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.network.SectGuestEditPayload;
import net.minecraft.network.chat.Component;

/** A guest the player chose: what they may do, and the button to take them away. */
final class GuestDetail {
    private static final int GAP = 6;
    private static final int LINE_GAP = 2;
    private static final int HEAD = 24;
    private static final int HEAD_GAP = 8;
    private static final int SWITCH_WIDTH = 34;
    private static final int LOCK = 9;
    private static final String DOT = "• ";
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;

    private GuestDetail() {
    }

    static UiElement of(Shown guest, int width, int height) {
        int inner = width - SCROLLBAR_ROOM;
        UiContainer rights = UiContainer.column(GAP);
        for (GuestRight right : GuestRight.values()) {
            rights.add(showRight(guest, right, inner));
        }
        rights.add(Page.hint(SectScreen.text("guests.rights.all")).wrap(inner));
        return UiContainer.column(GAP,
                new UiScrollPanel(height - Page.BUTTON_HEIGHT - GAP, GAP,
                        UiContainer.row(HEAD_GAP, new PageHead(guest.id(), HEAD), UiContainer.column(LINE_GAP,
                                Page.bigTitle(Component.literal(guest.guest().name())), presence(guest)))
                                .align(UiContainer.Align.CENTER),
                        new PageRule(inner, UiTheme.BORDER_FAINT),
                        Page.section(SectScreen.text("guests.rights"), inner, rights)),
                new SureButton(width, SectScreen.text("guests.remove"),
                        () -> SectScreen.send(SectGuestEditPayload.remove(guest.id()))).red());
    }

    /** Whether a guest is online. */
    static UiElement presence(Shown guest) {
        return Page.note(Component.literal(DOT)
                        .append(SectScreen.text(guest.isOnline() ? "guests.online" : "guests.offline")))
                .color(guest.isOnline() ? UiTheme.GOOD_TEXT : UiTheme.TEXT_HINT);
    }

    private static UiElement showRight(Shown guest, GuestRight right, int width) {
        boolean given = guest.guest().rights().contains(right);
        String key = "guests.right." + right.getSerializedName();
        UiContainer name = UiContainer.row(LINE_GAP * 2,
                Page.title(FormationScreen.text(key)).color(given ? UiTheme.TEXT : Page.OFF));
        if (!given) {
            name.add(new PageSign(PageSign.Drawing.of(UiSkin.Motif.LOCK), LOCK, UiTheme.TEXT_HINT));
        }
        return new PageSides(width, UiContainer.column(LINE_GAP, name,
                Page.hint(FormationScreen.text(key + ".tip")).wrap(width - SWITCH_WIDTH - GAP)),
                Page.button(SWITCH_WIDTH, SectScreen.text(given ? "guests.yes" : "guests.no"),
                        () -> SectScreen.send(SectGuestEditPayload.toggle(guest.id(), right)))
                        .color(given ? UiTheme.GOOD_TEXT : UiTheme.TEXT_HINT));
    }
}
