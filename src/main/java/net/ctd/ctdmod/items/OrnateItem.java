package net.ctd.ctdmod.items;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** An item with a sculpted look and always the same aura. */
public class OrnateItem extends Item implements AuraSource {
    private final int auraLevel;

    public OrnateItem(Properties properties, ItemGrade aura) {
        super(properties);
        this.auraLevel = aura.level();
    }

    @Override
    public int auraLevel(ItemStack stack) {
        return auraLevel;
    }
}
