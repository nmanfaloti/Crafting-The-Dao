package net.ctd.ctdmod.client.formation;

import java.util.Optional;
import net.ctd.ctdmod.client.ui.CTDMenuScreen;
import net.ctd.ctdmod.client.ui.UiAnchor;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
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
public class SecretRoomScreen extends CTDMenuScreen<SecretRoomMenu> {
    private static final int MARGIN = 8;
    private static final int PADDING = 8;
    private static final int MAX_WIDTH = 380;
    private static final int MAX_HEIGHT = 230;
    private static final int GAP = 7;
    private static final int LINE_GAP = 2;
    private static final int BUTTON_GAP = 3;
    private static final int BUTTON_HEIGHT = 14;
    private static final int CHOOSE_WIDTH = 50;
    private static final int RENAME_WIDTH = 58;
    private static final int CLOSE_WIDTH = 50;
    private static final int LINE_HEIGHT = 9;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;
    private static final int NONE = -1;

    /** What the list shows. */
    private record Shown(Optional<RoomList> list, int renaming) {
    }

    private UiTextField name;
    /** The room whose name is written, or {@link #NONE}. */
    private int renaming = NONE;

    public SecretRoomScreen(SecretRoomMenu menu, Inventory inventory, Component title) {
        super(menu, title);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.ctdmod.secret_rooms." + key, args);
    }

    // LAYOUT

    @Override
    protected void build() {
        int innerWidth = Math.min(width - MARGIN * 2, MAX_WIDTH) - PADDING * 2;
        int innerHeight = Math.min(height - MARGIN * 2, MAX_HEIGHT) - PADDING * 2;
        int listHeight = innerHeight - LINE_HEIGHT * 2 - LINE_GAP - BUTTON_HEIGHT - GAP * 2;
        name = new UiTextField(font, innerWidth - CHOOSE_WIDTH - BUTTON_GAP, BUTTON_HEIGHT, text("name"),
                SectEdit.MAX_NAME_LENGTH);
        addField(name, this::rename);
        showNameField();
        UiButton create = new UiButton(innerWidth, BUTTON_HEIGHT, text("new"), () -> send(RoomAction.CREATE, 0, ""));
        create.tooltip(text("new.tip", FormationEffect.percent(menu.energyPerRoom())));
        add(UiPanel.column(GAP,
                UiContainer.column(LINE_GAP,
                        UiLabel.of(() -> text("title", count(), countOpen())).color(UiTheme.TEXT_TITLE),
                        UiLabel.of(() -> text("energy",
                                        FormationEffect.percent(menu.energyPerRoom() * (countOpen() - 1))))
                                .color(UiTheme.TEXT_HINT)),
                new UiScrollPanel(listHeight, GAP, new UiLive<>(() -> new Shown(menu.list(), renaming),
                        shown -> showAll(shown, innerWidth - SCROLLBAR_ROOM))),
                UiContainer.row(BUTTON_GAP, name,
                        new UiButton(CHOOSE_WIDTH, BUTTON_HEIGHT, text("rename.done"), this::rename))
                        .visibleWhen(this::isRenaming),
                create.visibleWhen(() -> !isRenaming())), UiAnchor.CENTER, 0);
    }

    private int count() {
        return menu.list().map(list -> list.rooms().size()).orElse(1);
    }

    private int countOpen() {
        return menu.list().map(RoomList::countOpen).orElse(1);
    }

    private UiElement showAll(Shown shown, int width) {
        UiContainer all = UiContainer.column(GAP, new UiSpacer(width, 0));
        shown.list().ifPresent(list -> {
            for (int i = 0; i < list.rooms().size(); i++) {
                all.add(show(list, i, width));
            }
        });
        return all;
    }

    private UiElement show(RoomList list, int index, int width) {
        RoomList.Entry room = list.rooms().get(index);
        boolean isChosen = index == list.chosen();
        boolean canClose = list.countOpen() > 1;
        int textWidth = width - CHOOSE_WIDTH - RENAME_WIDTH - CLOSE_WIDTH - BUTTON_GAP * 3;
        UiContainer texts = UiContainer.column(LINE_GAP, new UiSpacer(textWidth, 0),
                UiLabel.of(room.name().isEmpty() ? text("room", index + 1) : Component.literal(room.name()))
                        .color(colorOf(room, index)).wrap(textWidth),
                UiLabel.of(stateOf(room)).color(UiTheme.TEXT_HINT).wrap(textWidth));
        UiButton choose = new UiButton(CHOOSE_WIDTH, BUTTON_HEIGHT, text(isChosen ? "chosen" : "choose"),
                () -> send(RoomAction.CHOOSE, index, ""));
        choose.enabledWhen(() -> room.isOpen() && !isChosen).tooltip(text("choose.tip"));
        UiButton close = new UiButton(CLOSE_WIDTH, BUTTON_HEIGHT, text(room.isOpen() ? "close" : "open"),
                () -> send(room.isOpen() ? RoomAction.CLOSE : RoomAction.OPEN, index, ""));
        close.enabledWhen(() -> !room.isOpen() || canClose);
        close.tooltip(room.isOpen() ? text("close.tip") : text("open.tip"));
        return UiContainer.row(BUTTON_GAP, texts, choose,
                new UiButton(RENAME_WIDTH, BUTTON_HEIGHT, text("rename"), () -> startRenaming(index, room.name())),
                close);
    }

    private int colorOf(RoomList.Entry room, int index) {
        if (index == renaming) {
            return UiTheme.TEXT_TITLE;
        }
        return room.isOpen() ? UiTheme.TEXT : UiTheme.TEXT_HINT;
    }

    private static Component stateOf(RoomList.Entry room) {
        Component size = room.width() == 0 ? text("empty") : text("size", room.width(), room.width());
        return room.isOpen() ? size : text("closed", size);
    }

    // ACTIONS

    private boolean isRenaming() {
        return renaming != NONE;
    }

    private void startRenaming(int index, String before) {
        renaming = index;
        name.box().setValue(before);
        showNameField();
        setFocused(name.box());
    }

    private void rename() {
        if (isRenaming()) {
            send(RoomAction.RENAME, renaming, name.box().getValue());
            renaming = NONE;
            showNameField();
            setFocused(null);
        }
    }

    /** A hidden field must not take the clicks. */
    private void showNameField() {
        name.box().setVisible(isRenaming());
    }

    private void send(RoomAction action, int room, String newName) {
        PacketDistributor.sendToServer(new RoomActionPayload(menu.containerId, action, room, newName));
    }
}
