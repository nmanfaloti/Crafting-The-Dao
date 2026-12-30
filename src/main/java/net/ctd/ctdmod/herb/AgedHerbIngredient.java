package net.ctd.ctdmod.herb;

import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;

/** An herb of at least some age: {@code {"type": "ctdmod:aged_herb", "herb": "ctdmod:ginseng", "min_years": 500}}. */
public record AgedHerbIngredient(Item herb, int minYears) implements ICustomIngredient {
    public static final MapCodec<AgedHerbIngredient> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("herb").forGetter(AgedHerbIngredient::herb),
            ExtraCodecs.intRange(HerbAge.CENTURY, HerbAge.OLDEST).optionalFieldOf("min_years", HerbAge.CENTURY).forGetter(AgedHerbIngredient::minYears)
    ).apply(instance, AgedHerbIngredient::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, AgedHerbIngredient> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), AgedHerbIngredient::herb,
            ByteBufCodecs.VAR_INT, AgedHerbIngredient::minYears,
            AgedHerbIngredient::new);

    @Override
    public boolean test(ItemStack stack) {
        return stack.is(herb) && HerbAge.of(stack).years() >= minYears;
    }

    @Override
    public Stream<ItemStack> getItems() {
        ItemStack stack = new ItemStack(herb);
        HerbAge.set(stack, HerbAge.kept(minYears, true));
        return Stream.of(stack);
    }

    /** The age has to be looked at. */
    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return net.ctd.ctdmod.core.definition.CTDHerbs.AGED_HERB.get();
    }
}
