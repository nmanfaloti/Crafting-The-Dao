package net.ctd.ctdmod.client.formation.sect;

import net.ctd.ctdmod.client.ui.UiElement;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** A part of the {@link SectScreen}, behind its name at the top. */
interface SectTab {
    /** The fields of the screen, where the keys go. */
    interface Fields {
        /** To call for each field when the tab is built. */
        void add(EditBox box);

        /** Makes the keys go to a field. */
        void focus(EditBox box);
    }

    Component name();

    /** How many things there are in it. */
    int count();

    /** Makes what it shows, again each time the screen changes size. */
    UiElement build(Font font, int width, int height, Fields fields);

    /** Called when it is opened, before it is built. */
    default void open() {
    }

    /** Called at each tick while it is open. */
    default void tick() {
    }

    /** Called at each image, before anything is drawn. */
    default void update(int mouseX, int mouseY) {
    }

    /** Draws over the rest. */
    default void renderOver(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
    }

    /** The Enter key was pressed in a field. */
    default void enter(EditBox box) {
    }

    /** The Escape key was pressed. Returns whether there was something to give up, or else the screen closes. */
    default boolean cancel() {
        return false;
    }

    /** The mouse button was let go. Returns whether something was dragged. */
    default boolean release(double mouseX, double mouseY) {
        return false;
    }
}
