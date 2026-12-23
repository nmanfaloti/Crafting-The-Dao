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
 * @param durations how long one item burns, in ticks for each grade
 * @param permanent when the item is a catalyst instead, which is never used up
 */
public record FormationFuel(Map<ItemGrade, Integer> durations, Optional<Permanent> permanent) {
    /** The lowest grade of the item and level of the owner that make a formation last for ever. */
    public record Permanent(ItemGrade minGrade, FormationLevel minLevel) {
    }

    /** Codec of a grade, by its name in lower case. */
    public static final Codec<ItemGrade> GRADE_CODEC = Codec.stringResolver(FormationFuel::gradeName,
            name -> Arrays.stream(ItemGrade.values()).filter(grade -> gradeName(grade).equals(name))
                    .findFirst().orElse(null));

    private static final Codec<Permanent> PERMANENT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GRADE_CODEC.fieldOf("min_grade").forGetter(Permanent::minGrade),
            FormationLevel.CODEC.fieldOf("min_level").forGetter(Permanent::minLevel)
    ).apply(instance, Permanent::new));

    public static final Codec<FormationFuel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(GRADE_CODEC, ExtraCodecs.POSITIVE_INT).fieldOf("durations")
                    .forGetter(FormationFuel::durations),
            PERMANENT_CODEC.optionalFieldOf("permanent").forGetter(FormationFuel::permanent)
    ).apply(instance, FormationFuel::new));

    /** How long one item of the stack burns, in ticks, or 0 if it is not a fuel. */
    public static int durationOf(ItemStack stack) {
        return of(stack).map(fuel -> fuel.durations().getOrDefault(gradeOf(stack), 0)).orElse(0);
    }

    /** Whether the stack makes the formation of an owner of this level last for ever, without being used up. */
    public static boolean isPermanent(ItemStack stack, FormationLevel level) {
        return of(stack).flatMap(FormationFuel::permanent)
                .filter(needed -> gradeOf(stack).compareTo(needed.minGrade()) >= 0
                        && level.compareTo(needed.minLevel()) >= 0)
                .isPresent();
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
