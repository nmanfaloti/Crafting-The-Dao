package net.ctd.ctdmod.village;

import java.util.Optional;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDHerbs.Herb;
import net.ctd.ctdmod.cuisine.Dish;
import net.ctd.ctdmod.cuisine.DishItem;
import net.ctd.ctdmod.cuisine.Quality;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbItem;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.season.Season;
import net.minecraft.world.item.ItemStack;

/**
 * What an herb stall gives for something.
 *
 * @param count how many of them it takes at once
 */
public record Deal(int count, int crystals) {
    /** @return empty if the stall does not want it */
    public static Optional<Deal> of(ItemStack stack, Season season, long today) {
        int worth = worth(stack, season, today);
        if (worth <= 0) {
            return Optional.empty();
        }
        return Optional.of(worth >= StallSettings.PARTS ? new Deal(1, worth / StallSettings.PARTS) : new Deal(Math.ceilDiv(StallSettings.PARTS, worth), 1));
    }

    private static int worth(ItemStack stack, Season season, long today) {
        if (stack.getItem() instanceof DishItem dish) {
            return dish(dish.dish(), DishItem.quality(stack));
        }
        if (stack.getItem() instanceof HerbItem) {
            return CTDHerbs.all().stream().filter(herb -> herb.item().is(stack)).findFirst()
                    .map(herb -> herb(herb, HerbAge.of(stack).on(today), season)).orElse(0);
        }
        return 0;
    }

    private static int dish(Dish dish, Quality quality) {
        if (dish.isDubious() || quality == Quality.BURNT) {
            return 0;
        }
        return StallSettings.DISH[quality.ordinal() - Quality.BLAND.ordinal()] * (dish.beast().isPresent() ? StallSettings.LEGENDARY : 1);
    }

    private static int herb(Herb herb, HerbAge age, Season season) {
        int worth = StallSettings.HERB[age.stage().ordinal() - HerbStage.YOUNG.ordinal()];
        if (herb.plant().get().isRare()) {
            worth *= StallSettings.RARE;
        } else if (!herb.wild()) {
            worth *= StallSettings.CROSSED;
        }
        if (isOutOfSeason(herb, season)) {
            worth *= StallSettings.OUT_OF_SEASON;
        }
        return age.pure() ? worth : worth / 2;
    }

    /** The herbs of the Earth have no season. */
    static boolean isOutOfSeason(Herb herb, Season season) {
        ForgeElement element = herb.plant().get().element();
        return element != ForgeElement.EARTH && element != season.element();
    }
}
