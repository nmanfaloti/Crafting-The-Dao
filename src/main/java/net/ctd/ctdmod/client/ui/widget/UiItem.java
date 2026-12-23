package net.ctd.ctdmod.client.ui.widget;

import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Shows an item stack (with its count and durability bar), optionally in a slot frame, with the
 * item's tooltip on hover. For display only: real slots belong to a container menu.
 */
public class UiItem extends UiElement {
    private final Supplier<ItemStack> stack;
    private boolean framed;

    public UiItem(Supplier<ItemStack> stack) {
        this.stack = stack;
        size(16, 16);
    }

    public static UiItem of(ItemStack stack) {
        return new UiItem(() -> stack);
    }

    /** Draws a slot frame around the item. */
    public UiItem framed() {
        this.framed = true;
        size(18, 18);
        return this;
    }

    @Override
    public void render(UiContext context) {
        int itemX = framed ? x() + 1 : x();
        int itemY = framed ? y() + 1 : y();
        if (framed) {
            UiTheme.drawSlot(context.graphics(), x(), y());
        }
        ItemStack item = stack.get();
        if (!item.isEmpty()) {
            context.graphics().renderItem(item, itemX, itemY);
            context.graphics().renderItemDecorations(context.font(), item, itemX, itemY);
        }
    }

    /** The item's own tooltip, unless another one was set. */
    @Nullable
    @Override
    public List<Component> tooltipAt(double mouseX, double mouseY) {
        List<Component> custom = super.tooltipAt(mouseX, mouseY);
        if (custom != null) {
            return custom;
        }
        ItemStack item = stack.get();
        return !item.isEmpty() && isMouseOver(mouseX, mouseY)
                ? Screen.getTooltipFromItem(Minecraft.getInstance(), item)
                : null;
    }
}
