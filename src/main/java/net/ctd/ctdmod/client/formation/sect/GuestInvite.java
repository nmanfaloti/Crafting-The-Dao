package net.ctd.ctdmod.client.formation.sect;

import java.util.List;

import javax.annotation.Nullable;

import com.mojang.authlib.GameProfile;

import net.ctd.ctdmod.client.formation.OnlinePlayers;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageHead;
import net.ctd.ctdmod.client.page.PageRow;
import net.ctd.ctdmod.client.page.PageSides;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiPerTick;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.ctd.ctdmod.network.FormationGuestPayload;
import net.ctd.ctdmod.network.SectGuestEditPayload;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Where the player invites someone new: a name to write, or a player who is online to click on. */
final class GuestInvite {
    private static final int GAP = 6;
    private static final int FIELD_GAP = 3;
    private static final int LINE_GAP = 2;
    private static final int BUTTON_WIDTH = 50;
    private static final int HEAD = 14;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;

    private final GuestsView view;
    private final int width;
    private final UiTextField name;

    /** @param before the one it takes the place of when the screen changes size: what was written stays */
    GuestInvite(GuestsView view, Font font, int width, SectTab.Fields fields, @Nullable GuestInvite before) {
        this.view = view;
        this.width = width;
        name = Page.field(font, width - BUTTON_WIDTH - FIELD_GAP, SectScreen.text("guests.name"),
                FormationGuestPayload.MAX_NAME_LENGTH);
        fields.add(box());
        if (before != null) {
            box().setValue(before.box().getValue());
        }
    }

    EditBox box() {
        return name.box();
    }

    UiElement build(int height) {
        int inner = width - SCROLLBAR_ROOM;
        return UiContainer.column(GAP, Page.heading(SectScreen.text("guests.invite"), width),
                UiContainer.row(FIELD_GAP, name, Page.button(BUTTON_WIDTH, SectScreen.text("guests.add"),
                        this::inviteWritten).enabledWhen(() -> !box().getValue().isBlank())),
                new UiScrollPanel(height - Page.HEADING_HEIGHT - Page.BUTTON_HEIGHT - GAP * 2, GAP,
                        Page.section(SectScreen.text("guests.connected"), inner, new UiLive<>(
                                new UiPerTick<>(() -> OnlinePlayers.toInvite(view.ids(), box().getValue())),
                                players -> showAll(players, inner))),
                        Page.hint(SectScreen.text("guests.friend")).wrap(inner)));
    }

    private UiElement showAll(List<GameProfile> players, int width) {
        if (players.isEmpty()) {
            return Page.hint(SectScreen.text("guests.nobody")).wrap(width);
        }
        UiContainer list = UiContainer.column(LINE_GAP);
        players.forEach(player -> list.add(new PageRow(width, () -> false,
                (mouseX, mouseY) -> invite(player.getName()),
                new PageSides(width - PageRow.PADDING * 2, UiContainer.row(GAP, new PageHead(player.getId(), HEAD),
                        Page.note(Component.literal(player.getName()))).align(UiContainer.Align.CENTER),
                        Page.note(SectScreen.text("guests.add.plus")).color(UiTheme.GOOD_TEXT)))));
        return list;
    }

    /** Invites the player whose name is written. */
    void inviteWritten() {
        if (!box().getValue().isBlank()) {
            invite(box().getValue().strip());
        }
    }

    private void invite(String player) {
        box().setValue("");
        SectScreen.send(SectGuestEditPayload.invite(player));
    }
}
