package net.ctd.ctdmod.herb;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** The herbs in a Sandalwood Box, which do not age. Immutable, like every item component: changes return a new one. */
public final class BoxedHerbs {
    /** Herbs a box holds, all kinds together. */
    public static final int CAPACITY = 64;
    public static final BoxedHerbs EMPTY = new BoxedHerbs(List.of());

    public static final Codec<BoxedHerbs> CODEC = ItemStack.CODEC.listOf().xmap(BoxedHerbs::new, BoxedHerbs::herbs);
    public static final StreamCodec<RegistryFriendlyByteBuf, BoxedHerbs> STREAM_CODEC =
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).map(BoxedHerbs::new, BoxedHerbs::herbs);

    private final List<ItemStack> herbs;

    private BoxedHerbs(List<ItemStack> herbs) {
        this.herbs = herbs.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
    }

    public List<ItemStack> herbs() {
        return herbs.stream().map(ItemStack::copy).toList();
    }

    public boolean isEmpty() {
        return herbs.isEmpty();
    }

    public int count() {
        return herbs.stream().mapToInt(ItemStack::getCount).sum();
    }

    public record Inserted(BoxedHerbs box, int amount) {
    }

    /** Puts as many of the stack as fit, and stops their age there; the stack itself is not changed. */
    public Inserted insert(ItemStack stack, long today) {
        int amount = Math.min(stack.getCount(), CAPACITY - count());
        if (amount <= 0 || !(stack.getItem() instanceof HerbItem)) {
            return new Inserted(this, 0);
        }
        ItemStack kept = stack.copyWithCount(amount);
        HerbAge.set(kept, HerbAge.of(stack).kept(today));
        List<ItemStack> next = new ArrayList<>(herbs());
        next.stream().filter(herb -> ItemStack.isSameItemSameComponents(herb, kept)).findFirst()
                .ifPresentOrElse(same -> same.grow(amount), () -> next.add(kept));
        return new Inserted(new BoxedHerbs(next), amount);
    }

    public record Removed(BoxedHerbs box, ItemStack taken) {
    }

    /** Takes the last herbs out, which start to age. */
    public Removed removeLast(long today) {
        if (isEmpty()) {
            return new Removed(this, ItemStack.EMPTY);
        }
        List<ItemStack> next = new ArrayList<>(herbs());
        ItemStack last = next.getLast();
        ItemStack taken = last.split(last.getMaxStackSize());
        HerbAge.set(taken, HerbAge.of(taken).aging(today));
        return new Removed(new BoxedHerbs(next), taken);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BoxedHerbs box && ItemStack.listMatches(herbs, box.herbs);
    }

    @Override
    public int hashCode() {
        return ItemStack.hashStackList(herbs);
    }
}
