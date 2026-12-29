package net.ctd.ctdmod.village;

import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDHerbs.Herb;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.season.Season;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

/**
 * What the herbalist sells for spirit crystals: the herbs of the season, and dearer ones that are not. The goods are laid out
 * anew each morning, so the herbs are fresh and the season is right.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class HerbalistTrades {
    private static final String LAID_OUT = CTDMod.MODID + ":laid_out";
    /** As many as a villager takes of a list. */
    private static final int BY_LEVEL = 2;
    private static final int LEVELS = 5;
    private static final float PRICE_CHANGE = 0.05f;

    private HerbalistTrades() {
    }

    @SubscribeEvent
    static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != HerbalistVillager.HERBALIST.get()) {
            return;
        }
        for (int level = 1; level <= LEVELS; level++) {
            int learned = level;
            for (int i = 0; i < BY_LEVEL; i++) {
                int which = i;
                event.getTrades().get(level).add((merchant, random) -> goods(merchant.level(), learned).get(which));
            }
        }
    }

    private static List<MerchantOffer> goods(Level level, int learned) {
        Season season = HerbStallBlock.season(level);
        long today = HerbAge.today(level);
        Herb star = StallSettings.star(season);
        Herb late = StallSettings.star(season.next());
        int dear = StallSettings.OUT_OF_SEASON;
        return switch (learned) {
            case 1 -> List.of(sells(StallSettings.SEEDS, star.seeds().stack(1), 12, 2), sells(StallSettings.SEEDS, CTDHerbs.GINSENG.seeds().stack(1), 12, 2));
            case 2 -> List.of(sells(StallSettings.YOUNG, herb(star, HerbStage.YOUNG, StallSettings.YOUNG_COUNT, today), 8, 8),
                    sells(StallSettings.SEEDS * dear, late.seeds().stack(1), 6, 8));
            case 3 -> List.of(sells(StallSettings.MATURE, herb(star, HerbStage.MATURE, 1, today), 4, 15),
                    sells(StallSettings.MATURE * dear, herb(late, HerbStage.MATURE, 1, today), 2, 20));
            case 4 -> List.of(sells(StallSettings.MATURE, herb(CTDHerbs.GINSENG, HerbStage.MATURE, 1, today), 4, 20),
                    sells(StallSettings.SOIL, CTDBlocks.SPIRIT_SOIL.stack(1), 4, 20));
            default -> List.of(sells(StallSettings.ANCESTRAL, herb(star, HerbStage.ANCESTRAL, 1, today), 1, 0),
                    sells(StallSettings.BOX, CTDHerbs.SANDALWOOD_BOX.stack(1), 2, 0));
        };
    }

    private static ItemStack herb(Herb herb, HerbStage stage, int count, long today) {
        ItemStack stack = herb.item().stack(count);
        HerbAge.set(stack, HerbAge.picked(stage.years(), true, today));
        return stack;
    }

    private static MerchantOffer sells(int crystals, ItemStack stack, int uses, int xp) {
        return new MerchantOffer(new ItemCost(CTDItems.SPIRIT_CRYSTAL.get(), crystals), stack, uses, xp, PRICE_CHANGE);
    }

    /** Lays the goods of the day out, once a day. */
    static void layOut(Villager villager) {
        // A day belongs to one season, unless a command changes it
        String now = HerbAge.today(villager.level()) + " " + HerbStallBlock.season(villager.level()).id();
        if (villager.isTrading() || now.equals(villager.getPersistentData().getString(LAID_OUT))) {
            return;
        }
        MerchantOffers offers = new MerchantOffers();
        for (int level = 1; level <= villager.getVillagerData().getLevel(); level++) {
            offers.addAll(goods(villager.level(), level));
        }
        villager.setOffers(offers);
        villager.getPersistentData().putString(LAID_OUT, now);
    }

    /** What was just cut goes to the stall. */
    static void restock(Villager villager, Herb herb) {
        layOut(villager);
        for (MerchantOffer offer : villager.getOffers()) {
            if (herb.item().is(offer.getResult()) || herb.seeds().is(offer.getResult())) {
                offer.resetUses();
            }
        }
    }

    @SubscribeEvent
    static void onTalk(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide() && event.getTarget() instanceof Villager villager && !villager.isBaby() && HerbalistVillager.is(villager)) {
            layOut(villager);
        }
    }
}
