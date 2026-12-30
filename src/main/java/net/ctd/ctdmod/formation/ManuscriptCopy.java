package net.ctd.ctdmod.formation;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.items.formation.FormationManuscriptItem;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Writes the manuscript of a formation that the player knows, for someone else to read. */
public final class ManuscriptCopy {
    private ManuscriptCopy() {
    }

    /** What it costs, with how many of each. Also works on the client. */
    public static Map<Item, Integer> cost(Player player, ResourceKey<Formation> key) {
        DiscoveryRules.Copy copy = DiscoveryRules.of(player.registryAccess()).copy();
        Map<Item, Integer> cost = new LinkedHashMap<>(copy.items());
        cost.merge(copy.crystal(), copy.crystals().get(formation(player, key).minLevel()), Integer::sum);
        return cost;
    }

    /** What keeps the player from writing it, if anything does. Also works on the client. */
    public static Optional<Component> problem(Player player, ResourceKey<Formation> key) {
        Formation formation = formation(player, key);
        if (formation == null || !FormationKnowledge.canUse(player, key)) {
            return Optional.of(Component.translatable(FormationKnowledge.UNKNOWN));
        }
        if (player.hasInfiniteMaterials()) {
            return Optional.empty();
        }
        if (!FormationKnowledge.masters(player, key)) {
            return Optional.of(Component.translatable("message.ctdmod.formation.copy.level",
                    formation.minLevel().displayName()));
        }
        return cost(player, key).entrySet().stream()
                .filter(asked -> player.getInventory().countItem(asked.getKey()) < asked.getValue()).findFirst()
                .map(asked -> Component.translatable("message.ctdmod.formation.copy.missing", asked.getValue(),
                        asked.getKey().getDescription()));
    }

    /** Takes what it costs and gives the manuscript, or tells the player why not. */
    public static void write(ServerPlayer player, ResourceKey<Formation> key) {
        Optional<Component> problem = problem(player, key);
        if (problem.isPresent()) {
            FormationRunner.tell(player, problem.get());
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            cost(player, key).forEach((item, count) -> take(player.getInventory(), item, count));
        }
        ItemHandlerHelper.giveItemToPlayer(player, FormationManuscriptItem.of(key));
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1f);
    }

    /** Those of the lowest grade first. */
    private static void take(Inventory inventory, Item item, int count) {
        List<ItemStack> stacks = inventory.items.stream().filter(stack -> stack.is(item))
                .sorted(Comparator.comparing(FormationFuel::gradeOf)).toList();
        int left = count;
        for (ItemStack stack : stacks) {
            int taken = Math.min(left, stack.getCount());
            stack.shrink(taken);
            left -= taken;
        }
        if (left > 0) {
            inventory.offhand.getFirst().shrink(left);
        }
        inventory.setChanged();
    }

    @Nullable
    private static Formation formation(Player player, ResourceKey<Formation> key) {
        return player.registryAccess().registryOrThrow(CTDRegistries.FORMATION).get(key);
    }
}
