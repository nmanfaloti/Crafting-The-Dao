package net.ctd.ctdmod.formation;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDDataMaps;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;

/**
 * How an item feeds a formation. Listed by item in {@code data/ctdmod/data_maps/item/formation_fuel.json}.
 * An item without a grade counts as mortal.
 *
 * @param durations how long one item burns for a novice, in ticks for each grade
 */
public record FormationFuel(Map<ItemGrade, Integer> durations) {
    /** Codec of a grade, by its name in lower case. */
    public static final Codec<ItemGrade> GRADE_CODEC = Codec.stringResolver(FormationFuel::gradeName,
            name -> Arrays.stream(ItemGrade.values()).filter(grade -> gradeName(grade).equals(name))
                    .findFirst().orElse(null));

    public static final Codec<FormationFuel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(GRADE_CODEC, ExtraCodecs.POSITIVE_INT).fieldOf("durations")
                    .forGetter(FormationFuel::durations)
    ).apply(instance, FormationFuel::new));

    /** How long one item of the stack burns for a novice, in ticks, or 0 if it is not a fuel. */
    public static int durationOf(ItemStack stack) {
        return of(stack).map(fuel -> fuel.durations().getOrDefault(gradeOf(stack), 0)).orElse(0);
    }

    private static Optional<FormationFuel> of(ItemStack stack) {
        return stack.isEmpty() ? Optional.empty()
                : Optional.ofNullable(stack.getItemHolder().getData(CTDDataMaps.FORMATION_FUEL));
    }

    /** The grade of a fuel. Without one, it counts as mortal. */
    public static ItemGrade gradeOf(ItemStack stack) {
        return ItemGrade.fromLevel(GradedItemStack.getGradeFromStack(stack));
    }

    public static boolean isFuel(ItemStack stack) {
        return durationOf(stack) > 0;
    }

    private static String gradeName(ItemGrade grade) {
        return grade.name().toLowerCase(Locale.ROOT);
    }
}
