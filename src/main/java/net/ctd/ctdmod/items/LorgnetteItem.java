package net.ctd.ctdmod.items;

import net.ctd.ctdmod.insight.EquippedItemSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Discerning Lorgnette: grants the insight held or worn (it is in the
 * {@link EquippedItemSource#GRANTS_INSIGHT} tag). Right-click puts it on the head, where it is
 * drawn over the eyes.
 */
public class LorgnetteItem extends Item implements Equipable {
    public LorgnetteItem(Properties properties) {
        super(properties);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }
}
