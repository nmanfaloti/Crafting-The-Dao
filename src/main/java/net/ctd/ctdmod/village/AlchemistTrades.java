package net.ctd.ctdmod.village;

import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.manual.RecipeManual;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/**
 * What merchants sell for alchemy. The alchemist villager has two offers for each of its levels, so both always
 * show up; the recipes of rank 4 are left to the bosses.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class AlchemistTrades {
    private static final int USES = 12;
    private static final float PRICE_CHANGE = 0.05f;

    private AlchemistTrades() {
    }

    @SubscribeEvent
    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != AlchemistVillager.ALCHEMIST.get()) {
            return;
        }
        offers(event, 1, scroll(1, 1, 8, 5), sells(3, CTDHerbs.SPIRIT_DEW_GRASS.seeds().stack(1), 2));
        offers(event, 2, scroll(1, 1, 8, 10), sells(6, CTDBlocks.ALCHEMY_CAULDRON.stack(1), 10), sells(4, CTDHerbs.GINSENG.seeds().stack(1), 10));
        offers(event, 3, scroll(2, 2, 20, 20), buys(Items.AMETHYST_SHARD, 10, 20), sells(8, CTDHerbs.JADE_SHEARS.stack(1), 20));
        offers(event, 4, scroll(2, 2, 20, 30), sells(16, CTDItems.JADE_VIAL.stack(1), 30));
        offers(event, 5, scroll(3, 3, 48, 0), sells(24, CTDHerbs.SANDALWOOD_BOX.stack(1), 0));
    }

    @SubscribeEvent
    public static void onWandererTrades(WandererTradesEvent event) {
        event.getRareTrades().add(scroll(1, 3, 32, 0));
    }

    private static void offers(VillagerTradesEvent event, int level, ItemListing... offers) {
        event.getTrades().get(level).addAll(List.of(offers));
    }

    /** One scroll of a random recipe, chosen once for each merchant. */
    private static ItemListing scroll(int minRank, int maxRank, int emeralds, int xp) {
        return (merchant, random) -> RecipeManual
                .randomScroll(merchant.level().getRecipeManager(), minRank, maxRank, random)
                .map(scroll -> new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), scroll, 1, xp, PRICE_CHANGE))
                .orElse(null);
    }

    private static ItemListing sells(int emeralds, ItemStack stack, int xp) {
        return new BasicItemListing(emeralds, stack, USES, xp, PRICE_CHANGE);
    }

    private static ItemListing buys(Item item, int count, int xp) {
        return new BasicItemListing(new ItemStack(item, count), new ItemStack(Items.EMERALD), USES, xp, PRICE_CHANGE);
    }
}
