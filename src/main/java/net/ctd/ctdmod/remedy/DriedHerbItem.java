package net.ctd.ctdmod.remedy;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** An herb off the {@link DryingRackBlock}: it no longer ages, and waits for the {@link MortarBlock}. */
public class DriedHerbItem extends RemedyItem {
    public DriedHerbItem(Properties properties) {
        super(properties, "dried_herb");
    }

    @Override
    protected Component description(ItemStack stack) {
        return Component.translatable("tooltip.ctdmod.dried_herb");
    }
}
