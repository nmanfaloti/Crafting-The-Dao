package net.ctd.ctdmod.items.formation;

import net.ctd.ctdmod.client.guide.GuideScreen;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.OrnateItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A book that explains the formations and their runes, see {@link GuideScreen}. */
public class FormationTreatiseItem extends OrnateItem {
    public FormationTreatiseItem(Properties properties) {
        super(properties, ItemGrade.EARTHLY);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            GuideScreen.open();
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }
}
