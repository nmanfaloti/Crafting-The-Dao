package net.ctd.ctdmod.formation;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.core.definition.CTDDataMaps;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;

/**
 * How long an item feeds a formation, in ticks for each grade. Listed by item in
 * {@code data/ctdmod/data_maps/item/formation_fuel.json}. An item without a grade counts as mortal.
 */
public record FormationFuel(Map<ItemGrade, Integer> durations) {
    private static final Codec<ItemGrade> GRADE_CODEC = Codec.stringResolver(FormationFuel::gradeName,
            name -> Arrays.stream(ItemGrade.values()).filter(grade -> gradeName(grade).equals(name))
                    .findFirst().orElse(null));

    public static final Codec<FormationFuel> CODEC = Codec.unboundedMap(GRADE_CODEC, ExtraCodecs.POSITIVE_INT)
            .xmap(FormationFuel::new, FormationFuel::durations);

    /** How long one item of the stack burns, in ticks, or 0 if it is not a fuel. */
    public static int durationOf(ItemStack stack) {
        FormationFuel fuel = stack.getItemHolder().getData(CTDDataMaps.FORMATION_FUEL);
        if (stack.isEmpty() || fuel == null) {
            return 0;
        }
        ItemGrade grade = ItemGrade.fromLevel(GradedItemStack.getGradeFromStack(stack));
        return fuel.durations().getOrDefault(grade, 0);
    }

    public static boolean isFuel(ItemStack stack) {
        return durationOf(stack) > 0;
    }

    private static String gradeName(ItemGrade grade) {
        return grade.name().toLowerCase(Locale.ROOT);
    }
}
