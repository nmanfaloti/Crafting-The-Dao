package net.ctd.ctdmod.client.formation.sect;

import java.util.Optional;

import net.ctd.ctdmod.client.formation.sect.SectView.Choice;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.formation.sect.SectGroup;
import net.ctd.ctdmod.formation.sect.SectLine;
import net.ctd.ctdmod.network.SectEditPayload;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.neoforged.neoforge.network.PacketDistributor;

/** Where the player writes the name of what they chose in the list. */
final class SectName {
    static final int HEIGHT = 14;
    private static final int GAP = 3;
    private static final int BUTTON_WIDTH = 56;

    private final SectView view;
    private final UiTextField field;
    private final UiElement element;
    /** What the text is about. */
    private Optional<Choice> named = Optional.empty();

    SectName(SectView view, Font font, int width) {
        this.view = view;
        field = new UiTextField(font, width - BUTTON_WIDTH - GAP, HEIGHT, SectScreen.text("name.hint"),
                SectEdit.MAX_NAME_LENGTH);
        element = UiContainer.row(GAP, field, new UiButton(BUTTON_WIDTH, HEIGHT, SectScreen.text("name.apply"),
                this::apply).enabledWhen(this::isChanged)).visibleWhen(this::canName);
    }

    EditBox box() {
        return field.box();
    }

    UiElement element() {
        return element;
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

    /** Shows the name of what is chosen now. What is being written stays. */
    void follow() {
        box().visible = canName();
        if (!box().visible) {
            box().setFocused(false);
        }
        Optional<Choice> choice = view.choice();
        if (choice.isPresent() != named.isPresent()
                || choice.isPresent() && !choice.get().isSame(named.get())) {
            named = choice;
            box().setValue(current());
        }
    }

    private boolean isChanged() {
        String written = box().getValue().strip();
        return !written.equals(current()) && (view.chosenLine().isPresent() || !written.isEmpty());
    }

    /** Asks the server for the name that is written. */
    void apply() {
        if (!isChanged()) {
            return;
        }
        String written = box().getValue().strip();
        PacketDistributor.sendToServer(view.chosenLine().map(
                line -> new SectEditPayload(SectEdit.RENAME_FORMATION, SectEdit.Args.of(line.core(), written)))
                .orElseGet(() -> new SectEditPayload(SectEdit.RENAME_GROUP,
                        SectEdit.Args.of(view.chosenGroup().orElseThrow().id(), written))));
        box().setFocused(false);
    }
}
