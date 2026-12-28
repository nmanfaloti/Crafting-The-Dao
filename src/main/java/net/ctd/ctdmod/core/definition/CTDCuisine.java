package net.ctd.ctdmod.core.definition;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.cuisine.Dish;
import net.ctd.ctdmod.cuisine.DishItem;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.lang3.StringUtils;

/** The dishes. The pot and the table of the feast are with the other blocks. */
public final class CTDCuisine {
    private static final Map<Dish, ItemDefinition<DishItem>> DISHES = new EnumMap<>(Dish.class);

    static {
        for (Dish dish : Dish.values()) {
            DISHES.put(dish, CTDItems.item(englishName(dish), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, dish.getSerializedName()),
                    properties -> new DishItem(properties, dish), CTDCreativeTabIds.ALCHEMY));
        }
    }

    private CTDCuisine() {
    }

    private static String englishName(Dish dish) {
        return Arrays.stream(dish.getSerializedName().split("_")).map(StringUtils::capitalize).collect(Collectors.joining(" "));
    }

    public static DishItem dish(Dish dish) {
        return DISHES.get(dish).get();
    }

    /** Loads the class, before the items are registered. */
    public static void init() {
    }
}
