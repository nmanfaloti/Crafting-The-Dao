package net.ctd.ctdmod.forge;

import java.util.List;

import net.ctd.ctdmod.forge.weapon.Workmanship;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Too hot to touch: the Qi of the smith holds it over their hand. See {@link Billet}. */
public class MoltenMetalItem extends Item {
    public MoltenMetalItem(Properties properties) {
        super(properties.stacksTo(1).fireResistant());
    }

    @Override
    public Component getName(ItemStack stack) {
        Billet billet = stack.get(Forge.BILLET.get());
        return billet == null || !billet.shaped() ? super.getName(stack) : Component.translatable("item.ctdmod.molten_metal.shaped", billet.result().getName(ItemStack.EMPTY));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Billet billet = stack.get(Forge.BILLET.get());
        if (billet == null) {
            return;
        }
        if (!billet.shaped()) {
            tooltip.add(Component.translatable("item.ctdmod.molten_metal.becomes", billet.result().getName(ItemStack.EMPTY)).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.ctdmod.molten_metal.quality", Workmanship.Grade.of(billet.melted()).displayName(), Math.round(billet.melted() * 100)).withStyle(ChatFormatting.GRAY));
        billet.element().ifPresent(element -> tooltip.add(Component.translatable("forge.ctdmod.weapon.element", element.displayName(), element.effect()).withStyle(ChatFormatting.GRAY)));
        billet.flame().ifPresent(flame -> tooltip.add(Component.translatable("forge.ctdmod.weapon.flame", Component.translatable(flame.toLanguageKey("alchemy_flame"))).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
        tooltip.add(Component.translatable("item.ctdmod.molten_metal." + (billet.shaped() ? "to_water" : "to_anvil")).withStyle(ChatFormatting.GOLD));
    }
}
