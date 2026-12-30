package net.ctd.ctdmod.season.beast;

import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.cuisine.DishItem;
import net.ctd.ctdmod.cuisine.Quality;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbItem;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.season.Season;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What a divine beast takes from who comes in peace: a heavenly dish, or an ancestral herb of its element. */
public final class BeastOffering {
    private BeastOffering() {
    }

    public static boolean isWorthy(ItemStack stack, Season season, long today) {
        if (stack.getItem() instanceof DishItem) {
            return DishItem.quality(stack) == Quality.HEAVENLY;
        }
        return stack.getItem() instanceof HerbItem && HerbAge.of(stack).on(today).stage() == HerbStage.ANCESTRAL
                && CTDHerbs.all().stream().anyMatch(herb -> stack.is(herb.item().get()) && herb.plant().get().element() == season.element());
    }

    static boolean isHeldBy(Player player, Season season) {
        long today = HerbAge.today(player.level());
        return isWorthy(player.getMainHandItem(), season, today) || isWorthy(player.getOffhandItem(), season, today);
    }
}
