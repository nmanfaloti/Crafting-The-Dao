package net.ctd.ctdmod.items.cultivation;

import net.ctd.ctdmod.client.cultivation.livre.LivreScreen;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.OrnateItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Le livre qui explique la cultivation et ses quatorze royaumes, voir {@link LivreScreen}. */
public class LivreCultivationItem extends OrnateItem {
    public LivreCultivationItem(Properties properties) {
        super(properties, ItemGrade.EARTHLY);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            LivreScreen.ouvrir();
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }
}
