package net.ctd.ctdmod.core.definition;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.cuisine.Dish;
import net.ctd.ctdmod.cuisine.DishItem;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.apache.commons.lang3.StringUtils;

/** The dishes. The pot and the table of the feast are with the other blocks. */
public final class CTDCuisine {
    private static final Map<Dish, ItemDefinition<DishItem>> DISHES = new EnumMap<>(Dish.class);

    /** Of the beasts that guard herbs. */
    private static final Map<GuardianKind, ItemDefinition<CTDBaseItem>> MEATS = new EnumMap<>(GuardianKind.class);
    /** Wakes the fire under a pot. */
    public static final ItemDefinition<CTDBaseItem> FAN = tool("Cooking Fan", "cooking_fan");
    /** Keeps what cooks from sticking. */
    public static final ItemDefinition<CTDBaseItem> LADLE = tool("Ladle", "ladle");

    static {
        for (Dish dish : Dish.values()) {
            DISHES.put(dish, CTDItems.item(englishName(dish.getSerializedName()), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, dish.getSerializedName()),
                    properties -> new DishItem(properties, dish), CTDCreativeTabIds.ALCHEMY));
        }
        for (GuardianKind kind : GuardianKind.values()) {
            String path = kind.getSerializedName() + "_meat";
            MEATS.put(kind, CTDItems.item(englishName(path), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path), CTDBaseItem::new, CTDCreativeTabIds.ALCHEMY));
        }
    }

    private CTDCuisine() {
    }

    private static ItemDefinition<CTDBaseItem> tool(String name, String path) {
        return CTDItems.item(name, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path), properties -> new CTDBaseItem(properties.stacksTo(1)), CTDCreativeTabIds.ALCHEMY);
    }

    private static String englishName(String path) {
        return Arrays.stream(path.split("_")).map(StringUtils::capitalize).collect(Collectors.joining(" "));
    }

    public static DishItem dish(Dish dish) {
        return DISHES.get(dish).get();
    }

    public static Item meat(GuardianKind kind) {
        return MEATS.get(kind).get();
    }

    /** Loads the class, before the items are registered. */
    public static void init() {
    }
}
