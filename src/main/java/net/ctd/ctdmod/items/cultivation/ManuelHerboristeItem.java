package net.ctd.ctdmod.items.cultivation;

import net.ctd.ctdmod.client.cultivation.livre.LivreScreen;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.OrnateItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Le manuel des herbes, de leurs gardiens et des insectes venimeux, voir {@link LivreScreen}. */
public class ManuelHerboristeItem extends OrnateItem {
    public ManuelHerboristeItem(Properties properties) {
        super(properties, ItemGrade.EARTHLY);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            LivreScreen.ouvrirHerboriste();
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }
}
