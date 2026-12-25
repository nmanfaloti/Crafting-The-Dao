package net.ctd.ctdmod.formation.journal;

import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What a player took in a Storage, as the detail of a {@link FormationEventKind#TAKEN}. */
public record Taking(String player, int count, ResourceLocation item) {
    /** Neither in a name nor in an id. */
    private static final String SEPARATOR = "|";

    public static Taking of(Player player, ItemStack taken) {
        return new Taking(player.getGameProfile().getName(), taken.getCount(),
                BuiltInRegistries.ITEM.getKey(taken.getItem()));
    }

    public String toDetail() {
        return String.join(SEPARATOR, player, String.valueOf(count), item.toString());
    }

    static Taking parse(String detail) {
        String[] parts = detail.split("\\" + SEPARATOR);
        return new Taking(parts[0], Integer.parseInt(parts[1]), ResourceLocation.parse(parts[2]));
    }

    /** Both together, if the same player took the same thing. */
    Optional<Taking> plus(Taking next) {
        return player.equals(next.player) && item.equals(next.item)
                ? Optional.of(new Taking(player, count + next.count, item)) : Optional.empty();
    }

    /** The name of the item is written in the language of the reader. */
    Component describe() {
        Item known = BuiltInRegistries.ITEM.get(item);
        return Component.translatable("gui.ctdmod.formation.event.taken", player, count, known.getDescription());
    }
}
