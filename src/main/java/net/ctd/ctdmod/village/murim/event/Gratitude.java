package net.ctd.ctdmod.village.murim.event;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

/** Those who helped a village pay less there, for a few days. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Gratitude {
    /** Whoever trades with a player is this near, in blocks. */
    private static final double NEAR = 16;

    private Gratitude() {
    }

    /** @return what they pay instead, never nothing */
    public static int price(Village village, Player player, int count) {
        return village.chronicle().isThankful(player) ? Math.max(1, (int) Math.ceil(count * (1 - VillageLife.of(player.registryAccess()).calendar().discount()))) : count;
    }

    /** The prices are told right after this, and the game forgets what was taken off once the trade is over. */
    @SubscribeEvent
    static void onTrade(PlayerContainerEvent.Open event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !(event.getContainer() instanceof MerchantMenu)) {
            return;
        }
        for (Villager one : player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(NEAR), one -> one.getTradingPlayer() == player)) {
            Optional<Village> village = Villages.of(one);
            village.ifPresent(home -> one.getOffers().forEach(offer -> cut(home, player, offer)));
        }
    }

    private static void cut(Village village, Player player, MerchantOffer offer) {
        int now = offer.getCostA().getCount();
        offer.addToSpecialPriceDiff(price(village, player, now) - now);
    }
}
