package net.ctd.ctdmod.herb;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Plants a spirit herb, and tells where. */
public class HerbSeedItem extends ItemNameBlockItem {
    public HerbSeedItem(HerbBlock herb, Properties properties) {
        super(herb, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".soil").withStyle(ChatFormatting.GRAY));
        HerbNeed need = ((HerbBlock) getBlock()).need();
        if (need != HerbNeed.NONE) {
            lines.add(need.description().copy().withStyle(ChatFormatting.GRAY));
        }
    }
}
