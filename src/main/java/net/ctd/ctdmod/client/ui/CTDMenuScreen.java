package net.ctd.ctdmod.client.ui;

import javax.annotation.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.ui.widget.UiTextField;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Base of the screens of a menu without slots. It closes as the screens with an inventory do, and can have a field to
 * write in, see {@link #addField}.
 */
public abstract class CTDMenuScreen<M extends AbstractContainerMenu> extends CTDScreen implements MenuAccess<M> {
    protected final M menu;
    @Nullable
    private EditBox field;
    private Runnable onEnter = () -> { };

    protected CTDMenuScreen(M menu, Component title) {
        super(title);
        this.menu = menu;
    }

    @Override
    public M getMenu() {
        return menu;
    }

    // WRITING

    /**
     * Makes a field work, to call in {@link #build()}. It keeps what was written when the screen is resized.
     *
     * @param enter called when the player presses Enter in it
     */
    protected void addField(UiTextField added, Runnable enter) {
        String written = field == null ? "" : field.getValue();
        field = addWidget(added.box());
        field.setValue(written);
        onEnter = enter;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (field != null && !field.isMouseOver(mouseX, mouseY)) {
            setFocused(null);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** While something is written, the keys only write: the inventory key does not close the screen. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (field != null && field.isFocused() && keyCode != InputConstants.KEY_ESCAPE) {
            if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
                onEnter.run();
            } else {
                field.keyPressed(keyCode, scanCode, modifiers);
            }
            return true;
        }
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode))) {
            onClose();
            return true;
        }
        return false;
    }

    // CLOSING

    @Override
    public void tick() {
        super.tick();
        if (!minecraft.player.isAlive() || minecraft.player.isRemoved()) {
            minecraft.player.closeContainer();
        }
    }

    @Override
    public void onClose() {
        minecraft.player.closeContainer();
        super.onClose();
    }

    @Override
    public void removed() {
        if (minecraft.player != null) {
            menu.removed(minecraft.player);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
