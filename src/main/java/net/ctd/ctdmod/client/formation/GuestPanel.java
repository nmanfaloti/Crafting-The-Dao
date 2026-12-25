package net.ctd.ctdmod.client.formation;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Either;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLink;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.ctd.ctdmod.menu.FormationMenu;
import net.ctd.ctdmod.network.FormationGuestPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** The guests of the owner of a formation: a name to write, the players who are online, and the list. */
final class GuestPanel {
    static final int FIELD_HEIGHT = 14;
    private static final int GAP = 3;
    private static final int ADD_WIDTH = 46;
    private static final int REMOVE_SIZE = 11;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;

    private final FormationMenu menu;
    private final int width;
    private final UiTextField name;

    GuestPanel(FormationMenu menu, Font font, int width) {
        this.menu = menu;
        this.width = width;
        name = new UiTextField(font, width - ADD_WIDTH - GAP, FIELD_HEIGHT, FormationScreen.text("guests.name"),
                FormationGuestPayload.MAX_NAME_LENGTH);
    }

    /** Where the name of a new guest is written. */
    EditBox nameBox() {
        return name.box();
    }

    /** @param listHeight for the players, who can be scrolled */
    UiElement build(int listHeight) {
        return UiContainer.column(GAP,
                UiLabel.of(() -> FormationScreen.text("guests", menu.status().guests().size()))
                        .color(UiTheme.TEXT_TITLE).tooltip(FormationScreen.text("guests.tip")),
                UiContainer.row(GAP, name,
                        new UiButton(ADD_WIDTH, FIELD_HEIGHT, FormationScreen.text("guests.add"), this::addWritten)
                                .enabledWhen(() -> !name.box().getValue().isBlank())),
                new UiScrollPanel(listHeight, GAP, new UiLive<>(() -> menu.status().guests(), this::showGuests),
                        new UiLive<>(this::strangers, this::showStrangers)));
    }

    // CHANGES

    /** Invites the player whose name is written. */
    void addWritten() {
        if (!name.box().getValue().isBlank()) {
            add(name.box().getValue().strip());
        }
    }

    private void add(String player) {
        name.box().setValue("");
        send(Either.left(player));
    }

    private void send(Either<String, UUID> guest) {
        PacketDistributor.sendToServer(new FormationGuestPayload(menu.containerId, guest));
    }

    // LISTS

    private UiElement showGuests(Map<UUID, String> guests) {
        UiContainer list = UiContainer.column(GAP);
        if (guests.isEmpty()) {
            list.add(UiLabel.of(FormationScreen.text("guests.none")).color(UiTheme.TEXT_HINT)
                    .wrap(width - SCROLLBAR_ROOM));
        }
        guests.entrySet().stream().sorted(Map.Entry.comparingByValue(String.CASE_INSENSITIVE_ORDER))
                .forEach(guest -> list.add(showGuest(guest.getKey(), guest.getValue())));
        return list;
    }

    private UiElement showGuest(UUID id, String guest) {
        return UiContainer.row(GAP,
                new UiButton(REMOVE_SIZE, REMOVE_SIZE, Component.literal("×"), () -> send(Either.right(id)))
                        .color(UiTheme.DANGER_TEXT).tooltip(FormationScreen.text("guests.remove", guest)),
                UiLabel.of(Component.literal(guest))).align(UiContainer.Align.CENTER);
    }

    /** The other players who are online and not invited, whose name contains what is written. */
    private List<String> strangers() {
        Minecraft minecraft = Minecraft.getInstance();
        String written = name.box().getValue().strip().toLowerCase(Locale.ROOT);
        return minecraft.getConnection().getOnlinePlayers().stream().map(PlayerInfo::getProfile)
                .filter(player -> !player.getId().equals(minecraft.player.getUUID())
                        && !menu.status().guests().containsKey(player.getId()))
                .map(GameProfile::getName).filter(player -> player.toLowerCase(Locale.ROOT).contains(written))
                .sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private UiElement showStrangers(List<String> players) {
        UiContainer list = UiContainer.column(GAP);
        if (!players.isEmpty()) {
            list.add(UiLabel.of(FormationScreen.text("guests.online")).color(UiTheme.TEXT_HINT)
                    .wrap(width - SCROLLBAR_ROOM));
        }
        players.forEach(player -> list.add(new UiLink(Component.literal("+ " + player), () -> add(player))
                .color(UiTheme.GOOD_TEXT)));
        return list;
    }
}
