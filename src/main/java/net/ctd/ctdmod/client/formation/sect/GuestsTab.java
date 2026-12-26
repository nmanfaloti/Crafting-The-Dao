package net.ctd.ctdmod.client.formation.sect;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.formation.sect.GuestsView.Shown;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageHead;
import net.ctd.ctdmod.client.page.PageRow;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiPerTick;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.ctd.ctdmod.formation.guest.Guest;
import net.ctd.ctdmod.network.FormationGuestPayload;
import net.ctd.ctdmod.network.SectGuestsRequestPayload;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** The guests of the player: their list on the left, the one they chose or someone new to invite on the right. */
final class GuestsTab implements SectTab {
    private static final int GAP = SectColumns.GAP;
    private static final int LINE_GAP = 2;
    private static final int HEAD = 16;
    private static final int HEAD_GAP = 6;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;

    private final GuestsView view = new GuestsView();
    private final UiPerTick<List<Shown>> shown = new UiPerTick<>(view::shown);
    private final UiPerTick<Component> remark = new UiPerTick<>(this::remark);
    /** How many guests there are, before the list is asked for. */
    private int told;
    private SectColumns columns;
    @Nullable
    private EditBox searchBox;
    private GuestInvite invite;

    @Override
    public Component name() {
        return SectScreen.text("tab.guests");
    }

    @Override
    public int count() {
        return view.isKnown() ? view.count() : told;
    }

    // THE SERVER

    void update(Map<UUID, Guest> guests) {
        view.update(guests);
    }

    void updateCount(int count) {
        told = count;
    }

    @Override
    public void open() {
        PacketDistributor.sendToServer(new SectGuestsRequestPayload());
    }

    // LAYOUT

    @Override
    public UiElement build(Font font, int width, int height, Fields fields) {
        columns = SectColumns.of(width);
        invite = new GuestInvite(view, font, columns.detailWidth(), fields, invite);
        int detailHeight = columns.detailHeight(height);
        UiElement detail = UiContainer.column(0,
                new UiLive<>(view::chosen, chosen -> chosen
                        .map(guest -> GuestDetail.of(guest, columns.detailWidth(), detailHeight))
                        .orElseGet(() -> new UiSpacer(0, 0))),
                invite.build(detailHeight).visibleWhen(this::showsInvite));
        return columns.arrange(buildList(font, columns.listWidth(), height, fields), detail, this::showsList,
                view::chooseNothing);
    }

    private boolean showsList() {
        return columns.both() || !view.isAside();
    }

    private boolean showsInvite() {
        return view.isKnown() && view.chosen().isEmpty() && (columns.both() || view.isAside());
    }

    private UiElement buildList(Font font, int width, int height, Fields fields) {
        String written = searchBox == null ? "" : searchBox.getValue();
        UiTextField search = Page.field(font, width, SectScreen.text("search"), FormationGuestPayload.MAX_NAME_LENGTH);
        searchBox = search.box();
        fields.add(searchBox);
        searchBox.setValue(written);
        searchBox.setResponder(view::search);
        int inner = width - SCROLLBAR_ROOM;
        return UiContainer.column(GAP, search,
                new UiScrollPanel(height - (Page.BUTTON_HEIGHT + GAP) * 2, LINE_GAP,
                        new UiLive<>(shown, guests -> showAll(guests, inner)),
                        new UiSpacer(inner, 0),
                        Page.note(remark).color(UiTheme.TEXT_HINT).wrap(inner)
                                .visibleWhen(() -> !remark.get().getString().isEmpty())),
                Page.button(width, SectScreen.text("guests.invite.button"), view::invite)
                        .visibleWhen(() -> !showsInvite()));
    }

    private Component remark() {
        if (!view.isKnown() || view.count() > 0 && !shown.get().isEmpty()) {
            return Component.empty();
        }
        return SectScreen.text(view.count() == 0 ? "guests.none" : "guests.none_found");
    }

    private UiElement showAll(List<Shown> guests, int width) {
        UiContainer list = UiContainer.column(LINE_GAP);
        guests.forEach(guest -> list.add(new PageRow(width, () -> view.isChosen(guest.id()),
                (mouseX, mouseY) -> view.choose(guest.id()),
                UiContainer.row(HEAD_GAP, new UiSpacer(0, 0), new PageHead(guest.id(), HEAD), UiContainer.column(1,
                        Page.note(Component.literal(guest.guest().name()))
                                .color(guest.isOnline() ? UiTheme.TEXT : UiTheme.TEXT_HINT),
                        GuestDetail.presence(guest))).align(UiContainer.Align.CENTER))));
        return list;
    }

    @Override
    public void update(int mouseX, int mouseY) {
        searchBox.visible = showsList();
        invite.box().visible = showsInvite();
    }

    @Override
    public void enter(EditBox box) {
        if (box == invite.box()) {
            invite.inviteWritten();
        }
    }
}
