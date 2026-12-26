package net.ctd.ctdmod.client.formation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.formation.teleportation.Destination;
import net.ctd.ctdmod.formation.teleportation.DestinationAction;
import net.ctd.ctdmod.formation.teleportation.SpatialLink;
import net.ctd.ctdmod.formation.teleportation.TeleportationInsight;
import net.ctd.ctdmod.menu.DestinationMenu;
import net.ctd.ctdmod.network.DestinationActionPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/** Where a Teleportation can lead: a click opens the rift. Its owner can also rename and remove the destinations. */
public class DestinationScreen extends PageMenuScreen<DestinationMenu> {
    private static final int MAX_WIDTH = 364;
    private static final int MAX_HEIGHT = 223;
    private static final int GAP = 6;
    private static final int LINE_GAP = 1;
    private static final int BUTTON_GAP = 3;
    private static final int OPEN_WIDTH = 50;
    /** The pencil and the cross, or what takes their place to be sure. */
    private static final int CHANGE_WIDTH = Page.BUTTON_HEIGHT * 2 + BUTTON_GAP;
    private static final String DOT = "•";
    private static final int DOT_WIDTH = 8;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;

    /** What the list shows. */
    private record Shown(Optional<List<Destination>> destinations, @Nullable UUID removing) {
    }

    @Nullable
    private PageNaming<UUID> naming;
    /** The destination that a second click removes. */
    @Nullable
    private UUID removing;

    public DestinationScreen(DestinationMenu menu, Inventory inventory, Component title) {
        super(menu, title);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.ctdmod.destinations." + key, args);
    }

    // LAYOUT

    @Override
    protected void build() {
        int pageWidth = pageWidth(MAX_WIDTH);
        int listHeight = pageHeight(MAX_HEIGHT) - Page.HEADING_HEIGHT - Page.BUTTON_HEIGHT - GAP * 2;
        naming = new PageNaming<>(font, pageWidth, SpatialLink.MAX_NAME_LENGTH,
                new PageNaming.Texts(text("name"), text("rename")),
                (frequency, name) -> send(DestinationAction.RENAME, frequency, name), this::setFocused, naming);
        addField(naming.field(), naming::apply);
        add(UiContainer.column(GAP,
                Page.heading(new PageSides(pageWidth, Page.bigTitle(text("title")), Page.note(this::count)
                        .color(UiTheme.TEXT_HINT)),
                        pageWidth),
                new UiScrollPanel(listHeight, 0, new UiLive<>(() -> new Shown(menu.destinations(), removing),
                        shown -> showAll(shown, pageWidth - SCROLLBAR_ROOM))),
                naming.element(),
                new UiSpacer(0, Page.BUTTON_HEIGHT).visibleWhen(() -> !naming.isWriting())), UiAnchor.CENTER, 0);
    }

    /** How many there are, and how many there can be if there is a limit. */
    private Component count() {
        int size = menu.destinations().map(List::size).orElse(0);
        return menu.places().map(places -> text("places", size, places))
                .orElseGet(() -> Component.literal(String.valueOf(size)));
    }

    private UiElement showAll(Shown shown, int width) {
        UiContainer list = UiContainer.column(LINE_GAP, new UiSpacer(width, 0));
        shown.destinations().ifPresent(destinations -> {
            if (destinations.isEmpty()) {
                list.add(Page.hint(text("empty")).wrap(width));
            }
            destinations.forEach(destination -> list.add(show(destination, width),
                    new PageRule(width, UiTheme.SLOT_BORDER)));
        });
        return list;
    }

    private UiElement show(Destination destination, int width) {
        UUID frequency = destination.frequency();
        boolean isUsable = destination.problem().isEmpty();
        UiContainer buttons = UiContainer.row(BUTTON_GAP, Page.button(OPEN_WIDTH, text("open"),
                () -> send(DestinationAction.OPEN, frequency, "")).enabledWhen(() -> isUsable));
        int textWidth = width - PageRow.PADDING * 2 - DOT_WIDTH - OPEN_WIDTH - BUTTON_GAP;
        if (menu.isOwner()) {
            buttons.add(frequency.equals(removing) ? sureButton(frequency) : changeButtons(destination));
            textWidth -= CHANGE_WIDTH + BUTTON_GAP;
        }
        UiLabel dot = Page.bigTitle(Component.literal(DOT)).color(isUsable ? UiTheme.GOOD_TEXT : UiTheme.DANGER_TEXT);
        return new PageRow(width, () -> naming.isAbout(frequency), null, new PageSides(width - PageRow.PADDING * 2,
                UiContainer.row(0, UiContainer.column(0, dot, new UiSpacer(DOT_WIDTH, 0)),
                        describe(destination, textWidth)), buttons));
    }

    private UiElement describe(Destination destination, int width) {
        Component place = TeleportationInsight.placeName(destination.place());
        Component distance = distanceTo(destination);
        boolean isNamed = !destination.name().isEmpty();
        UiContainer texts = UiContainer.column(LINE_GAP,
                Page.note(isNamed ? Component.literal(destination.name()) : place)
                        .color(() -> titleColor(destination)).wrap(width),
                Page.hint(isNamed ? text("place", place, distance) : distance).wrap(width));
        destination.problem().ifPresent(
                problem -> texts.add(Page.note(problem).color(UiTheme.DANGER_TEXT).wrap(width)));
        return texts;
    }

    private int titleColor(Destination destination) {
        if (naming.isAbout(destination.frequency())) {
            return UiTheme.TEXT_TITLE;
        }
        return destination.problem().isEmpty() ? UiTheme.TEXT : UiTheme.TEXT_HINT;
    }

    private Component distanceTo(Destination destination) {
        return minecraft.level.dimension().equals(destination.place().dimension())
                ? text("distance", Mth.ceil(Math.sqrt(menu.core().distSqr(destination.place().pos()))))
                : text("other_dimension");
    }

    // ACTIONS

    private UiElement changeButtons(Destination destination) {
        return UiContainer.row(BUTTON_GAP,
                new PageSignButton(PageSign.Sign.PENCIL,
                        () -> naming.start(destination.frequency(), destination.name())).tooltip(text("rename")),
                new PageSignButton(PageSign.Sign.CROSS, () -> removing = destination.frequency())
                        .color(UiTheme.DANGER_TEXT).tooltip(text("remove.tip")));
    }

    /** A Void Stone is lost with the link: it takes two clicks. */
    private UiElement sureButton(UUID frequency) {
        return Page.button(CHANGE_WIDTH, text("remove.sure"), () -> {
            send(DestinationAction.REMOVE, frequency, "");
            removing = null;
        }).color(UiTheme.DANGER_TEXT).tooltip(text("remove.tip"));
    }

    private void send(DestinationAction action, UUID frequency, String newName) {
        PacketDistributor.sendToServer(new DestinationActionPayload(menu.containerId, action, frequency, newName));
    }
}
