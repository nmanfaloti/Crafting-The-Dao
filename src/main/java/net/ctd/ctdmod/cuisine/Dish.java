package net.ctd.ctdmod.cuisine;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import net.ctd.ctdmod.core.definition.CTDGarden;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDOrchard;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.Tags;

/** What can be cooked, and of what. Each has at least one spirit herb, whose age counts; none is the beginning of another. */
public enum Dish implements StringRepresentable {
    JADE_CONGEE(0xBFE8B0, 8, Part.WHEAT, Part.WHEAT, Part.GINSENG),
    GINGER_SOUP(0xE39A45, 9, Part.GINGER, Part.MEAT, Part.WHEAT),
    TEA_EGGS(0x8A5A33, 8, Part.TEA, Part.EGG, Part.DEW),
    HONEY_CAKES(0xF2C45A, 8, Part.HONEY, Part.WHEAT, Part.DEW),
    PEACH_COMPOTE(0xF59A8E, 7, Part.PEACH, Part.HONEY, Part.GINSENG),
    MUSHROOM_NOODLES(0x9C7BB8, 9, Part.WHEAT, Part.EGG, Part.MUSHROOM),
    BAMBOO_SHOOTS(0x8CCB6A, 7, Part.BAMBOO, Part.BAMBOO, Part.GINGER),
    HUNTER_STEW(0x9C4A2C, 12, Part.MEAT, Part.MUSHROOM, Part.GINSENG, Part.WHEAT);

    public static final Codec<Dish> CODEC = StringRepresentable.fromEnum(Dish::values);
    public static final StreamCodec<ByteBuf, Dish> STREAM_CODEC =
            ByteBufCodecs.idMapper(ByIdMap.continuous(Dish::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP), Dish::ordinal);

    /** One of the things that go in the pot. */
    private enum Part {
        WHEAT(() -> Ingredient.of(CTDHerbs.JADE_WHEAT_EAR.get())),
        GINSENG(() -> Ingredient.of(CTDHerbs.GINSENG.item().get())),
        GINGER(() -> Ingredient.of(CTDHerbs.MILLENNIAL_GINGER.item().get())),
        DEW(() -> Ingredient.of(CTDHerbs.SPIRIT_DEW_GRASS.item().get())),
        MUSHROOM(() -> Ingredient.of(CTDHerbs.SHADOW_MUSHROOM.item().get())),
        TEA(() -> Ingredient.of(CTDOrchard.TEA_LEAVES.get())),
        PEACH(() -> Ingredient.of(CTDOrchard.SPIRIT_PEACH.get())),
        BAMBOO(() -> Ingredient.of(CTDOrchard.JADE_BAMBOO.stack())),
        HONEY(() -> Ingredient.of(CTDGarden.SPIRIT_HONEY.get())),
        MEAT(() -> Ingredient.of(Tags.Items.FOODS_RAW_MEAT)),
        EGG(() -> Ingredient.of(Tags.Items.EGGS));

        private final Supplier<Ingredient> what;

        Part(Supplier<Ingredient> what) {
            this.what = what;
        }

        private boolean is(ItemStack stack) {
            return what.get().test(stack);
        }
    }

    private final int color;
    private final int nutrition;
    private final List<Part> parts;

    Dish(int color, int nutrition, Part... parts) {
        this.color = color;
        this.nutrition = nutrition;
        this.parts = List.of(parts);
    }

    /** Of its broth. */
    public int color() {
        return color;
    }

    public int nutrition() {
        return nutrition;
    }

    /** One of each thing it is made of, to show. */
    public List<ItemStack> ingredients() {
        return parts.stream().map(part -> part.what.get().getItems()[0].copyWithCount(1)).toList();
    }

    /** What is still missing once these are in, or empty if one of them has nothing to do there. */
    private Optional<List<Part>> missing(List<ItemStack> inside) {
        List<Part> left = new ArrayList<>(parts);
        for (ItemStack stack : inside) {
            Optional<Part> found = left.stream().filter(part -> part.is(stack)).findFirst();
            if (found.isEmpty()) {
                return Optional.empty();
            }
            left.remove(found.get());
        }
        return Optional.of(left);
    }

    /** The one these make, all of them and nothing more. */
    public static Optional<Dish> of(List<ItemStack> inside) {
        return Arrays.stream(values()).filter(dish -> dish.missing(inside).filter(List::isEmpty).isPresent()).findFirst();
    }

    /** Whether these are the beginning of something. */
    public static boolean isStart(List<ItemStack> inside) {
        return Arrays.stream(values()).anyMatch(dish -> dish.missing(inside).isPresent());
    }

    public Component displayName() {
        return Component.translatable("item.ctdmod." + getSerializedName());
    }

    public Component description() {
        return Component.translatable("tooltip.ctdmod." + getSerializedName());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
