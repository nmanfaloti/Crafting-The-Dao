package net.ctd.ctdmod.village.murim.talk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What something costs. In creative nothing is paid. */
public record Price(Item item, int count) {
    public static final Codec<Price> CODEC = RecordCodecBuilder.create(in -> in.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Price::item),
            ExtraCodecs.POSITIVE_INT.fieldOf("count").forGetter(Price::count)).apply(in, Price::new));

    public ItemStack stack() {
        return new ItemStack(item, count);
    }

    public int missing(Player player) {
        return player.hasInfiniteMaterials() ? 0 : Math.max(0, count - player.getInventory().countItem(item));
    }

    public Component refusal(Player player) {
        return Component.translatable("talk.ctdmod.missing", missing(player));
    }

    void take(Player player) {
        if (!player.hasInfiniteMaterials()) {
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), count, player.inventoryMenu.getCraftSlots());
            player.inventoryMenu.broadcastChanges();
        }
    }
}
