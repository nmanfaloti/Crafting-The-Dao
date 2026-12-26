package net.ctd.ctdmod.client.formation.sect;

import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.formation.sect.SectView.Choice;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageSides;
import net.ctd.ctdmod.client.page.PageSign;
import net.ctd.ctdmod.client.page.PageSignButton;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.formation.sect.SectGroup;
import net.ctd.ctdmod.formation.sect.SectLine;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** The name of what the player chose in the list. With the pencil, a field takes its place to write another one. */
final class SectName {
    /** The pencil is higher than the name, over the line. */
    static final int HEIGHT = Page.BUTTON_HEIGHT + 4;
    private static final int GAP = 3;
    private static final int BUTTON_WIDTH = 56;

    private final SectView view;
    private final Font font;
    private final SectTab.Fields fields;
    /** Room for the name before the pencil. */
    private final int room;
    private final UiTextField field;
    private final UiElement element;
    /** What the text is about. */
    private Optional<Choice> named = Optional.empty();
    private boolean writing;

    /** @param before the one it takes the place of when the screen changes size: what was being written stays */
    SectName(SectView view, Font font, int width, SectTab.Fields fields, @Nullable SectName before) {
        this.view = view;
        this.font = font;
        this.fields = fields;
        room = width - Page.BUTTON_HEIGHT - GAP;
        field = Page.field(font, width - BUTTON_WIDTH - GAP, SectScreen.text("name.hint"), SectEdit.MAX_NAME_LENGTH);
        fields.add(box());
        if (before != null) {
            named = before.named;
            writing = before.writing;
            box().setValue(before.box().getValue());
        }
        element = UiContainer.column(0,
                Page.heading(new PageSides(width, new UiLive<>(this::shown, this::show),
                        UiContainer.row(0, new UiSpacer(0, Page.BUTTON_HEIGHT),
                                new PageSignButton(PageSign.Sign.PENCIL, this::write)
                                        .tooltip(SectScreen.text("name.apply")).visibleWhen(this::canName))),
                        width).visibleWhen(() -> !writing && view.choice().isPresent()),
                UiContainer.column(0, UiContainer.row(GAP, field,
                        Page.button(BUTTON_WIDTH, SectScreen.text("name.apply"), this::apply)
                                .enabledWhen(this::isChanged)), new UiSpacer(0, HEIGHT - Page.BUTTON_HEIGHT))
                        .visibleWhen(() -> writing));
    }

    EditBox box() {
        return field.box();
    }

    UiElement element() {
        return element;
    }

    // THE NAME

    private Component shown() {
        return view.chosenLine().map(SectLine::name)
                .or(() -> view.chosenGroup().map(group -> view.groupName(group.id()))).orElse(Component.empty());
    }

    private UiElement show(Component name) {
        Component fitting = Page.fit(font, name, room, UiSkin::grandTitre);
        UiLabel label = Page.bigTitle(fitting);
        return fitting == name ? label : label.tooltip(name);
    }

    /** The place of the formations in no group has no name to change. */
    private boolean canName() {
        return view.chosenLine().isPresent()
                || view.chosenGroup().filter(group -> group.id() != SectGroup.NONE).isPresent();
    }

    private String current() {
        return view.chosenLine().map(SectLine::given)
                .or(() -> view.chosenGroup().map(SectGroup::name)).orElse("");
    }

    // WRITING

    /** Shows the field with the name now, all of it chosen, to write another one. */
    void write() {
        writing = canName();
        if (writing) {
            box().visible = true;
            box().setValue(current());
            fields.focus(box());
            box().moveCursorToEnd(false);
            box().setHighlightPos(0);
        }
    }

    private void stop() {
        writing = false;
        box().visible = false;
        box().setFocused(false);
    }

    /** Gives up what is being written. Returns whether there was something. */
    boolean cancel() {
        boolean was = writing;
        stop();
        return was;
    }

    /** What is being written stays until something else is chosen. */
    void follow() {
        Optional<Choice> choice = view.choice();
        if (choice.isPresent() != named.isPresent()
                || choice.isPresent() && !choice.get().isSame(named.get())) {
            named = choice;
            stop();
        }
        box().visible = writing;
    }

    private boolean isChanged() {
        String written = box().getValue().strip();
        return !written.equals(current()) && (view.chosenLine().isPresent() || !written.isEmpty());
    }

    /** Asks the server for the name that is written. */
    void apply() {
        if (isChanged()) {
            String written = box().getValue().strip();
            view.chosenLine().ifPresentOrElse(
                    line -> SectScreen.send(SectEdit.RENAME_FORMATION, SectEdit.Args.of(line.core(), written)),
                    () -> SectScreen.send(SectEdit.RENAME_GROUP,
                            SectEdit.Args.of(view.chosenGroup().orElseThrow().id(), written)));
        }
        stop();
    }
}
