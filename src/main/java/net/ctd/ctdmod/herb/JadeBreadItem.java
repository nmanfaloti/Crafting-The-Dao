package net.ctd.ctdmod.herb;

import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.data.SourceQi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Bread that also gives Qi back. */
public class JadeBreadItem extends CTDBaseItem {
    /** Share of the reserve it gives back. */
    public static final float QI = 0.25f;

    public JadeBreadItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            SourceQi.rendre(player, SourceQi.max(player) * QI);
        }
        return super.finishUsingItem(stack, level, entity);
    }
}
