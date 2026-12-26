package net.ctd.ctdmod.client.page;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** The names of the parts of a page at its top. The one that is open is lit. */
public final class PageTabs extends UiContainer {
    public static final int HEIGHT = 18;
    private static final int GAP = 20;
    private static final int COUNT_GAP = 4;
    private static final int LIT_HEIGHT = 2;

    /**
     * @param count  how many things there are in it
     * @param isOpen whether it is the one that shows
     */
    public record Tab(Component name, IntSupplier count, BooleanSupplier isOpen, Runnable open) {
    }

    private final int fixedWidth;

    public PageTabs(int width, List<Tab> tabs) {
        super(Direction.ROW, GAP);
        fixedWidth = width;
        tabs.forEach(tab -> add(new Name(tab)));
    }

    @Override
    public void measure(Font font) {
        super.measure(font);
        width = fixedWidth;
        height = HEIGHT;
    }

    @Override
    public void render(UiContext context) {
        context.graphics().fill(x(), y() + HEIGHT - 1, x() + width, y() + HEIGHT, UiTheme.PANEL_BORDER);
        super.render(context);
    }

    private static final class Name extends UiContainer {
        private final Tab tab;

        Name(Tab tab) {
            super(Direction.ROW, COUNT_GAP);
            this.tab = tab;
            align(Align.END);
            add(Page.bigTitle(tab.name()).color(() -> color(UiTheme.TEXT_TITLE)),
                    UiLabel.of(() -> Component.literal(Integer.toString(tab.count().getAsInt()))).title().shadow()
                            .color(() -> color(UiTheme.TEXT)));
        }

        private int color(int lit) {
            return tab.isOpen().getAsBoolean() ? lit : Page.OFF;
        }

        @Override
        public void render(UiContext context) {
            super.render(context);
            boolean open = tab.isOpen().getAsBoolean();
            if (open || isMouseOver(context.mouseX(), context.mouseY())) {
                int bottom = y() + HEIGHT;
                context.graphics().fill(x(), bottom - (open ? LIT_HEIGHT : 1), x() + width, bottom, UiTheme.BORDER);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button != InputConstants.MOUSE_BUTTON_LEFT || !isMouseOver(mouseX, mouseY)
                    || tab.isOpen().getAsBoolean()) {
                return false;
            }
            Minecraft.getInstance().getSoundManager()
                    .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            tab.open().run();
            return true;
        }
    }
}
