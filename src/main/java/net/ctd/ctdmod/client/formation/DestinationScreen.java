package net.ctd.ctdmod.client.formation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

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
public class DestinationScreen extends CTDMenuScreen<DestinationMenu> {
    private static final int MARGIN = 8;
    private static final int PADDING = 8;
    private static final int MAX_WIDTH = 380;
    private static final int MAX_HEIGHT = 230;
    private static final int GAP = 7;
    private static final int LINE_GAP = 2;
    private static final int BUTTON_GAP = 3;
    private static final int BUTTON_HEIGHT = 14;
    private static final int OPEN_WIDTH = 46;
    private static final int RENAME_WIDTH = 58;
    private static final int REMOVE_WIDTH = 34;
    private static final int TITLE_HEIGHT = 9;
    /** Room kept by a scroll panel for its bar. */
    private static final int SCROLLBAR_ROOM = 6;

    /** What the list shows. */
    private record Shown(Optional<List<Destination>> destinations, @Nullable UUID removing,
            @Nullable UUID renaming) {
    }

    private UiTextField name;
    /** The destination whose name is written. */
    @Nullable
    private UUID renaming;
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
        int innerWidth = Math.min(width - MARGIN * 2, MAX_WIDTH) - PADDING * 2;
        int innerHeight = Math.min(height - MARGIN * 2, MAX_HEIGHT) - PADDING * 2;
        int listHeight = innerHeight - TITLE_HEIGHT - BUTTON_HEIGHT - GAP * 2;
        name = new UiTextField(font, innerWidth - OPEN_WIDTH - BUTTON_GAP, BUTTON_HEIGHT, text("name"),
                SpatialLink.MAX_NAME_LENGTH);
        addField(name, this::rename);
        showNameField();
        add(UiPanel.column(GAP,
                UiLabel.of(() -> text("title", menu.destinations().map(List::size).orElse(0), menu.places()))
                        .color(UiTheme.TEXT_TITLE),
                new UiScrollPanel(listHeight, GAP, new UiLive<>(
                        () -> new Shown(menu.destinations(), removing, renaming),
                        shown -> showAll(shown, innerWidth - SCROLLBAR_ROOM))),
                UiContainer.row(BUTTON_GAP, name,
                        new UiButton(OPEN_WIDTH, BUTTON_HEIGHT, text("rename.done"), this::rename))
                        .visibleWhen(() -> renaming != null),
                new UiSpacer(0, BUTTON_HEIGHT).visibleWhen(() -> renaming == null)), UiAnchor.CENTER, 0);
    }

    private UiElement showAll(Shown shown, int width) {
        UiContainer list = UiContainer.column(GAP, new UiSpacer(width, 0));
        shown.destinations().ifPresent(destinations -> {
            if (destinations.isEmpty()) {
                list.add(UiLabel.of(text("empty")).color(UiTheme.TEXT_HINT).wrap(width));
            }
            destinations.forEach(destination -> list.add(show(destination, width)));
        });
        return list;
    }

    private UiElement show(Destination destination, int width) {
        int buttonsWidth = OPEN_WIDTH + (menu.isOwner() ? RENAME_WIDTH + REMOVE_WIDTH + BUTTON_GAP * 2 : 0);
        int textWidth = width - buttonsWidth - BUTTON_GAP;
        boolean isUsable = destination.problem().isEmpty();
        Component place = TeleportationInsight.placeName(destination.place());
        boolean isNamed = !destination.name().isEmpty();
        UiContainer texts = UiContainer.column(LINE_GAP, new UiSpacer(textWidth, 0),
                UiLabel.of(isNamed ? Component.literal(destination.name()) : place)
                        .color(titleColor(destination)).wrap(textWidth));
        if (isNamed) {
            texts.add(UiLabel.of(place).color(UiTheme.TEXT_HINT).wrap(textWidth));
        }
        texts.add(UiLabel.of(distanceTo(destination)).color(UiTheme.TEXT_HINT).wrap(textWidth));
        destination.problem().ifPresent(
                problem -> texts.add(UiLabel.of(problem).color(UiTheme.DANGER_TEXT).wrap(textWidth)));
        UiContainer row = UiContainer.row(BUTTON_GAP, texts, new UiButton(OPEN_WIDTH, BUTTON_HEIGHT, text("open"),
                () -> send(DestinationAction.OPEN, destination.frequency(), "")).enabledWhen(() -> isUsable));
        if (menu.isOwner()) {
            row.add(new UiButton(RENAME_WIDTH, BUTTON_HEIGHT, text("rename"), () -> startRenaming(destination)));
            row.add(removeButton(destination.frequency()));
        }
        return row;
    }

    private int titleColor(Destination destination) {
        if (destination.frequency().equals(renaming)) {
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

    /** A Void Stone is lost with the link: it takes two clicks. */
    private UiButton removeButton(UUID frequency) {
        boolean isSure = frequency.equals(removing);
        return new UiButton(REMOVE_WIDTH, BUTTON_HEIGHT, isSure ? text("remove.sure") : Component.literal("×"), () -> {
            if (isSure) {
                send(DestinationAction.REMOVE, frequency, "");
            }
            removing = isSure ? null : frequency;
        }).color(UiTheme.DANGER_TEXT).tooltip(text("remove.tip"));
    }

    private void startRenaming(Destination destination) {
        renaming = destination.frequency();
        name.box().setValue(destination.name());
        showNameField();
        setFocused(name.box());
    }

    private void rename() {
        if (renaming != null) {
            send(DestinationAction.RENAME, renaming, name.box().getValue());
            renaming = null;
            showNameField();
            setFocused(null);
        }
    }

    /** A hidden field must not take the clicks. */
    private void showNameField() {
        name.box().setVisible(renaming != null);
    }

    private void send(DestinationAction action, UUID frequency, String newName) {
        PacketDistributor.sendToServer(new DestinationActionPayload(menu.containerId, action, frequency, newName));
    }
}
