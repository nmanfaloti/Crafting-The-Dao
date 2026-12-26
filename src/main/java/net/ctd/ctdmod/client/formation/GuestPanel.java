package net.ctd.ctdmod.client.formation;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Either;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageHead;
import net.ctd.ctdmod.client.page.PageRow;
import net.ctd.ctdmod.client.page.PageSides;
import net.ctd.ctdmod.client.page.PageSign;
import net.ctd.ctdmod.client.page.PageSignButton;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiPerTick;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.ctd.ctdmod.formation.guest.Guest;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.menu.FormationMenu;
import net.ctd.ctdmod.network.FormationGuestPayload;
import net.ctd.ctdmod.network.GuestRightPayload;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** The guests of the owner of a formation: a name to write, the players who are online, and the list. */
final class GuestPanel {
    private static final int GAP = 3;
    private static final int SECTION_GAP = 6;
    private static final int COUNT_GAP = 4;
    private static final int ADD_WIDTH = 46;
    private static final int HEAD = 14;
    private static final int BUTTON_SIZE = 12;
    private static final int BUTTON_GAP = 2;
    /** The rights, then the cross a little further. */
    private static final int BUTTONS_WIDTH = (BUTTON_SIZE + BUTTON_GAP) * (GuestRight.values().length + 1) + BUTTON_GAP;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;

    private final FormationMenu menu;
    private final Font font;
    private final int width;
    private final UiTextField name;

    GuestPanel(FormationMenu menu, Font font, int width) {
        this.menu = menu;
        this.font = font;
        this.width = width;
        name = Page.field(font, width - ADD_WIDTH - GAP, FormationScreen.text("guests.name"),
                FormationGuestPayload.MAX_NAME_LENGTH);
    }

    /** Where the name of a new guest is written. */
    UiTextField nameField() {
        return name;
    }

    UiElement build(int height) {
        int listHeight = height - Page.HEADING_HEIGHT - Page.BUTTON_HEIGHT - SECTION_GAP * 2;
        return UiContainer.column(SECTION_GAP,
                Page.heading(UiContainer.row(COUNT_GAP, Page.bigTitle(FormationScreen.text("guests")),
                        UiLabel.of(() -> Component.literal(Integer.toString(menu.status().guests().size()))).title()
                                .shadow()).align(UiContainer.Align.END), width)
                        .tooltip(FormationScreen.text("guests.tip")),
                UiContainer.row(GAP, name,
                        Page.button(ADD_WIDTH, FormationScreen.text("guests.add"), this::addWritten)
                                .enabledWhen(() -> !name.box().getValue().isBlank())),
                new UiScrollPanel(listHeight, GAP, new UiLive<>(() -> menu.status().guests(), this::showGuests),
                        new UiLive<>(new UiPerTick<>(this::strangers), this::showStrangers)));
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

    private UiElement showGuests(Map<UUID, Guest> guests) {
        UiContainer list = UiContainer.column(GAP);
        if (guests.isEmpty()) {
            list.add(Page.hint(FormationScreen.text("guests.none")).wrap(width - SCROLLBAR_ROOM));
        }
        guests.entrySet().stream().sorted(Map.Entry.comparingByValue(
                        Comparator.comparing(Guest::name, String.CASE_INSENSITIVE_ORDER)))
                .forEach(guest -> list.add(showGuest(guest.getKey(), guest.getValue())));
        return list;
    }

    private UiElement showGuest(UUID id, Guest guest) {
        int rowWidth = width - SCROLLBAR_ROOM;
        Component whole = Component.literal(guest.name());
        Component shown = Page.fit(font, whole, rowWidth - HEAD - GAP * 2 - BUTTONS_WIDTH);
        UiLabel label = Page.note(shown)
                .color(() -> OnlinePlayers.isOnline(id) ? UiTheme.TEXT : UiTheme.TEXT_HINT);
        UiContainer buttons = UiContainer.row(BUTTON_GAP);
        for (GuestRight right : GuestRight.values()) {
            buttons.add(showRight(id, right, guest.rights().contains(right)));
        }
        buttons.add(new UiSpacer(0, 0), new PageSignButton(PageSign.Sign.CROSS, BUTTON_SIZE,
                () -> send(Either.right(id))).color(UiTheme.DANGER_TEXT)
                .tooltip(FormationScreen.text("guests.remove", guest.name())));
        return new PageSides(rowWidth, UiContainer.row(GAP, new PageHead(id, HEAD),
                shown == whole ? label : label.tooltip(whole)).align(UiContainer.Align.CENTER), buttons);
    }

    /** A button with the first letter of a right, crossed out without it. */
    private UiElement showRight(UUID guest, GuestRight right, boolean given) {
        String key = "guests.right." + right.getSerializedName();
        Component letter = FormationScreen.text(key + ".letter").copy()
                .withStyle(style -> style.withStrikethrough(!given));
        return new UiButton(BUTTON_SIZE, BUTTON_SIZE, Page.small(letter),
                () -> PacketDistributor.sendToServer(new GuestRightPayload(menu.containerId, guest, right)))
                .color(given ? UiTheme.GOOD_TEXT : Page.OFF)
                .tooltip(() -> List.of(FormationScreen.text(given ? "guests.right.yes" : "guests.right.no",
                        FormationScreen.text(key)), FormationScreen.text(key + ".tip")));
    }

    /** The other players who are online and not invited, whose name contains what is written. */
    private List<String> strangers() {
        return OnlinePlayers.toInvite(menu.status().guests().keySet(), name.box().getValue()).stream()
                .map(GameProfile::getName).toList();
    }

    private UiElement showStrangers(List<String> players) {
        int rowWidth = width - SCROLLBAR_ROOM;
        UiContainer list = UiContainer.column(0);
        players.forEach(player -> list.add(new PageRow(rowWidth, () -> false, (mouseX, mouseY) -> add(player),
                new PageSides(rowWidth - PageRow.PADDING * 2, Page.hint(Component.literal(player)),
                        Page.note(SectEdit.text("guests.add.plus")).color(UiTheme.GOOD_TEXT)))));
        return list;
    }
}
