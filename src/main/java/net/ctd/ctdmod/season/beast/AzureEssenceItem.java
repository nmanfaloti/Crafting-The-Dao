package net.ctd.ctdmod.season.beast;

import java.util.List;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

/** What the Azure Dragon leaves: one of the four divine essences. */
public class AzureEssenceItem extends CTDBaseItem {
    public AzureEssenceItem(Properties properties) {
        super(properties.rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("tooltip.ctdmod.azure_essence").withStyle(ChatFormatting.GRAY));
    }
}
