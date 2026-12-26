package net.ctd.ctdmod.skill;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.skill.effect.SoulBanner;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

/** Keeps the souls of the monsters its bearer kills: see {@link SoulBanner}. */
public class SoulBannerItem extends Item {
    /** Kinds of monsters told by name; the others are only counted. */
    private static final int TOLD = 6;

    public SoulBannerItem(Properties properties) {
        super(properties.stacksTo(1).fireResistant().rarity(Rarity.RARE));
    }

    public static SoulStore store(ItemStack banner) {
        return banner.getOrDefault(CTDDataComponents.SOULS.get(), SoulStore.EMPTY);
    }

    public static void store(ItemStack banner, SoulStore souls) {
        banner.set(CTDDataComponents.SOULS.get(), souls);
    }

    /** The first banner that someone carries, obeys them, and is as wanted. */
    public static Optional<ItemStack> carried(Player player, Predicate<SoulStore> wanted) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof SoulBannerItem) {
                SoulStore souls = store(stack);
                if (souls.obeys(player) && wanted.test(souls)) {
                    return Optional.of(stack);
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SoulStore souls = store(stack);
        if (context.registries() != null) {
            context.registries().lookup(CTDRegistries.SKILL).flatMap(SoulBanner::keeper)
                    .ifPresent(keeper -> tooltip.add(Component.translatable("tooltip.ctdmod.soul_banner.souls", souls.count(), keeper.capacity()).withStyle(ChatFormatting.AQUA)));
        }
        List<net.minecraft.resources.ResourceLocation> kinds = souls.kinds();
        kinds.stream().limit(TOLD).forEach(kind -> tooltip.add(Component.translatable("tooltip.ctdmod.soul_banner.kind",
                BuiltInRegistries.ENTITY_TYPE.get(kind).getDescription(), souls.souls().get(kind)).withStyle(ChatFormatting.GRAY)));
        if (kinds.size() > TOLD) {
            tooltip.add(Component.translatable("tooltip.ctdmod.soul_banner.more", kinds.size() - TOLD).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(souls.owner().map(owner -> Component.translatable("tooltip.ctdmod.soul_banner.owner", owner.name()))
                .orElseGet(() -> Component.translatable("tooltip.ctdmod.soul_banner.free")).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** A soul more or less does not make the hand take it again. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean changedSlot) {
        return changedSlot || !before.is(now.getItem());
    }
}
