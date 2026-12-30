package net.ctd.ctdmod.village;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.DiscoveryRules;
import net.ctd.ctdmod.items.formation.FormationManuscriptItem;
import net.minecraft.Util;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/** The manuscripts of formations that merchants may sell, from the {@link DiscoveryRules}. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class FormationTrades {
    private static final int USES = 1;
    private static final float PRICE_CHANGE = 0.05f;

    private FormationTrades() {
    }

    @SubscribeEvent
    static void onVillagerTrades(VillagerTradesEvent event) {
        if (hasRules(event.getRegistryAccess())) {
            DiscoveryRules.of(event.getRegistryAccess()).merchants().stream()
                    .filter(merchant -> merchant.profession().filter(event.getType()::equals).isPresent())
                    .forEach(merchant -> event.getTrades().get(merchant.professionLevel()).add(manuscript(merchant)));
        }
    }

    @SubscribeEvent
    static void onWandererTrades(WandererTradesEvent event) {
        if (hasRules(event.getRegistryAccess())) {
            DiscoveryRules.of(event.getRegistryAccess()).merchants().stream()
                    .filter(merchant -> merchant.profession().isEmpty())
                    .forEach(merchant -> event.getRareTrades().add(manuscript(merchant)));
        }
    }

    /** Other mods can ask for the trades without a world. */
    private static boolean hasRules(RegistryAccess registries) {
        return registries.registry(CTDRegistries.FORMATION_DISCOVERY).isPresent();
    }

    /** One formation, chosen once for each merchant. */
    public static ItemListing manuscript(DiscoveryRules.Merchant seller) {
        return (merchant, random) -> {
            RegistryAccess registries = merchant.level().registryAccess();
            return Util.getRandomSafe(DiscoveryRules.of(registries).soldBy(seller, registries), random)
                    .map(formation -> new MerchantOffer(new ItemCost(Items.EMERALD, seller.emeralds()),
                            FormationManuscriptItem.of(formation), USES, seller.xp(), PRICE_CHANGE))
                    .orElse(null);
        };
    }
}
