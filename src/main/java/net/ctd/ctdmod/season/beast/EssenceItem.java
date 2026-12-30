package net.ctd.ctdmod.season.beast;

import java.util.List;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.season.seal.SealForging;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

/** What a divine beast leaves: one of the four divine essences. */
public class EssenceItem extends CTDBaseItem {
    private final DivineKind kind;

    public EssenceItem(Properties properties, DivineKind kind) {
        super(properties.rarity(Rarity.EPIC).fireResistant());
        this.kind = kind;
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        SealForging.tick(entity, kind);
        return false;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("tooltip.ctdmod.divine_essence", kind.season().displayName()).withStyle(ChatFormatting.GRAY));
    }
}
