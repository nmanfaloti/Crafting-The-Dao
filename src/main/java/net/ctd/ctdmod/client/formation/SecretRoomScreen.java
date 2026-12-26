package net.ctd.ctdmod.client.formation;

import java.util.Optional;

import javax.annotation.Nullable;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageMenuScreen;
import net.ctd.ctdmod.client.page.PageNaming;
import net.ctd.ctdmod.client.page.PageRow;
import net.ctd.ctdmod.client.page.PageRule;
import net.ctd.ctdmod.client.page.PageSides;
import net.ctd.ctdmod.client.page.PageSign;
import net.ctd.ctdmod.client.page.PageSignButton;
import net.ctd.ctdmod.client.ui.UiAnchor;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.formation.fusion.room.RoomAction;
import net.ctd.ctdmod.formation.fusion.room.RoomList;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.menu.SecretRoomMenu;
import net.ctd.ctdmod.network.RoomActionPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/** The secret rooms of a player: which one the gate leads to, their names, and which ones are closed. */
public class SecretRoomScreen extends PageMenuScreen<SecretRoomMenu> {
    private static final int MAX_WIDTH = 364;
    private static final int MAX_HEIGHT = 223;
    private static final int GAP = 6;
    private static final int LINE_GAP = 1;
    private static final int NAME_GAP = 4;
    private static final int BUTTON_GAP = 3;
    private static final int CHOOSE_WIDTH = 50;
    private static final int CLOSE_WIDTH = 55;
    private static final int BUTTONS_WIDTH = CHOOSE_WIDTH + CLOSE_WIDTH + Page.BUTTON_HEIGHT + BUTTON_GAP * 2;
    private static final int LINE_HEIGHT = 9;
    private static final int LOCK = 9;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;

    @Nullable
    private PageNaming<Integer> naming;

    public SecretRoomScreen(SecretRoomMenu menu, Inventory inventory, Component title) {
        super(menu, title);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.ctdmod.secret_rooms." + key, args);
    }

    // LAYOUT

    @Override
    protected void build() {
        int pageWidth = pageWidth(MAX_WIDTH);
        int listHeight = pageHeight(MAX_HEIGHT) - Page.HEADING_HEIGHT - LINE_HEIGHT - Page.BUTTON_HEIGHT - GAP * 3;
        naming = new PageNaming<>(font, pageWidth, SectEdit.MAX_NAME_LENGTH,
                new PageNaming.Texts(text("name"), text("rename")),
                (room, name) -> send(RoomAction.RENAME, room, name), this::setFocused, naming);
        addField(naming.field(), naming::apply);
        UiButton create = Page.button(pageWidth, text("new"), () -> send(RoomAction.CREATE, 0, ""));
        create.tooltip(text("new.tip", FormationEffect.percent(menu.energyPerRoom())));
        add(UiContainer.column(GAP,
                Page.heading(new PageSides(pageWidth, Page.bigTitle(text("title")),
                        Page.note(() -> text("count", count(), countOpen())).color(UiTheme.TEXT_HINT)), pageWidth),
                Page.note(() -> text("energy", FormationEffect.percent(menu.energyPerRoom() * (countOpen() - 1))))
                        .color(UiTheme.TEXT_HINT),
                new UiScrollPanel(listHeight, 0, new UiLive<>(menu::list,
                        list -> showAll(list, pageWidth - SCROLLBAR_ROOM))),
                naming.element(), create.visibleWhen(() -> !naming.isWriting())), UiAnchor.CENTER, 0);
    }

    private int count() {
        return menu.list().map(list -> list.rooms().size()).orElse(1);
    }

    private int countOpen() {
        return menu.list().map(RoomList::countOpen).orElse(1);
    }

    private UiElement showAll(Optional<RoomList> known, int width) {
        UiContainer all = UiContainer.column(LINE_GAP, new UiSpacer(width, 0));
        known.ifPresent(list -> {
            for (int i = 0; i < list.rooms().size(); i++) {
                all.add(show(list, i, width), new PageRule(width, UiTheme.SLOT_BORDER));
            }
        });
        return all;
    }

    private UiElement show(RoomList list, int index, int width) {
        RoomList.Entry room = list.rooms().get(index);
        boolean isChosen = index == list.chosen();
        int inner = width - PageRow.PADDING * 2;
        return new PageRow(width, () -> naming.isWriting() ? naming.isAbout(index) : isChosen, null,
                new PageSides(inner, describe(room, index, inner - BUTTONS_WIDTH - GAP),
                        buttons(list, index, isChosen)));
    }

    private UiElement describe(RoomList.Entry room, int index, int width) {
        Component whole = room.name().isEmpty() ? text("room", index + 1) : Component.literal(room.name());
        Component fitting = Page.fit(font, whole, width - LOCK - NAME_GAP - NAME_GAP);
        UiLabel label = Page.note(fitting).color(() -> colorOf(room, index));
        UiContainer name = UiContainer.row(NAME_GAP, fitting == whole ? label : label.tooltip(whole));
        if (!room.isOpen()) {
            name.add(new PageSign(PageSign.Drawing.of(UiSkin.Motif.LOCK), LOCK, UiTheme.TEXT_HINT));
        }
        return UiContainer.row(0, new UiSpacer(NAME_GAP, 0),
                UiContainer.column(LINE_GAP, name, Page.hint(stateOf(room)).wrap(width - NAME_GAP)));
    }

    private UiElement buttons(RoomList list, int index, boolean isChosen) {
        RoomList.Entry room = list.rooms().get(index);
        boolean canClose = list.countOpen() > 1;
        // The chosen one is not a button any more, but stays easy to read
        UiButton choose = Page.button(CHOOSE_WIDTH, text(isChosen ? "chosen" : "choose"), () -> {
            if (!isChosen) {
                send(RoomAction.CHOOSE, index, "");
            }
        }).color(isChosen ? UiTheme.GOOD_TEXT : UiTheme.TEXT);
        choose.enabledWhen(room::isOpen).tooltip(text("choose.tip"));
        UiButton close = Page.button(CLOSE_WIDTH, text(room.isOpen() ? "close" : "open"),
                () -> send(room.isOpen() ? RoomAction.CLOSE : RoomAction.OPEN, index, ""));
        close.enabledWhen(() -> !room.isOpen() || canClose);
        close.tooltip(room.isOpen() ? text("close.tip") : text("open.tip"));
        return UiContainer.row(BUTTON_GAP, choose, new PageSignButton(PageSign.Sign.PENCIL,
                () -> naming.start(index, room.name())).tooltip(text("rename")), close);
    }

    private int colorOf(RoomList.Entry room, int index) {
        if (naming.isAbout(index)) {
            return UiTheme.TEXT_TITLE;
        }
        return room.isOpen() ? UiTheme.TEXT : Page.OFF;
    }

    private static Component stateOf(RoomList.Entry room) {
        Component size = room.width() == 0 ? text("empty") : text("size", room.width(), room.width());
        return room.isOpen() ? size : text("closed", size);
    }

    // ACTIONS

    private void send(RoomAction action, int room, String newName) {
        PacketDistributor.sendToServer(new RoomActionPayload(menu.containerId, action, room, newName));
    }
}
