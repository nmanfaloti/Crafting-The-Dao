package net.ctd.ctdmod.cuisine;

import java.util.List;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** An empty table to fill at a pot, or one with its feast. */
public class FeastItem extends BlockItem {
    public FeastItem(Block block, Properties properties) {
        super(block, properties.stacksTo(1));
    }

    @Override
    public Component getName(ItemStack stack) {
        Feast feast = stack.get(CTDDataComponents.FEAST.get());
        return feast == null ? super.getName(stack) : Component.translatable("block.ctdmod.feast.of", feast.meal().dish().displayName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Feast feast = stack.get(CTDDataComponents.FEAST.get());
        if (feast == null) {
            lines.add(Component.translatable("tooltip.ctdmod.feast").withStyle(ChatFormatting.GRAY));
            return;
        }
        DishItem.describe(feast.meal(), lines);
        lines.add(Component.translatable("tooltip.ctdmod.feast.servings", feast.servings()).withStyle(ChatFormatting.GRAY));
    }
}
