package net.ctd.ctdmod.alchemy.pill;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * The pills in a Jade Vial, and the one that is swallowed next. Immutable, like every item
 * component: changes return a new one.
 */
public final class VialContents {
    /** Pills a vial holds, all kinds together. */
    public static final int CAPACITY = 16;
    public static final VialContents EMPTY = new VialContents(List.of(), 0);

    public static final Codec<VialContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.listOf().fieldOf("pills").forGetter(VialContents::pills),
            Codec.INT.optionalFieldOf("selected", 0).forGetter(VialContents::selected)
    ).apply(instance, VialContents::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, VialContents> STREAM_CODEC = StreamCodec.composite(
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()), VialContents::pills,
            ByteBufCodecs.VAR_INT, VialContents::selected,
            VialContents::new);

    private final List<ItemStack> pills;
    private final int selected;

    public VialContents(List<ItemStack> pills, int selected) {
        this.pills = pills.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
        this.selected = this.pills.isEmpty() ? 0 : Math.floorMod(selected, this.pills.size());
    }

    public List<ItemStack> pills() {
        return pills.stream().map(ItemStack::copy).toList();
    }

    public int selected() {
        return selected;
    }

    public boolean isEmpty() {
        return pills.isEmpty();
    }

    public int count() {
        return pills.stream().mapToInt(ItemStack::getCount).sum();
    }

    public int room() {
        return CAPACITY - count();
    }

    /** A copy of the pill swallowed next, or empty. */
    public ItemStack selectedPill() {
        return isEmpty() ? ItemStack.EMPTY : pills.get(selected).copy();
    }

    /** Puts as many of the stack as fit; returns the new contents and how many went in. */
    public Inserted insert(ItemStack stack) {
        int amount = Math.min(stack.getCount(), room());
        if (amount <= 0 || !(stack.getItem() instanceof PillItem)) {
            return new Inserted(this, 0);
        }
        List<ItemStack> next = new ArrayList<>(pills());
        ItemStack same = next.stream().filter(p -> ItemStack.isSameItemSameComponents(p, stack)).findFirst().orElse(null);
        if (same != null) {
            same.grow(amount);
        } else {
            next.add(stack.copyWithCount(amount));
        }
        return new Inserted(new VialContents(next, same != null ? selected : next.size() - 1), amount);
    }

    public record Inserted(VialContents contents, int amount) {
    }

    /** Takes {@code amount} of the selected pill out. */
    public Removed removeSelected(int amount) {
        if (isEmpty()) {
            return new Removed(this, ItemStack.EMPTY);
        }
        List<ItemStack> next = new ArrayList<>(pills());
        ItemStack taken = next.get(selected).split(amount);
        return new Removed(new VialContents(next, selected), taken);
    }

    public record Removed(VialContents contents, ItemStack taken) {
    }

    /** Selects the next ({@code step > 0}) or previous pill. */
    public VialContents cycle(int step) {
        return new VialContents(pills, selected + step);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof VialContents contents && selected == contents.selected
                && ItemStack.listMatches(pills, contents.pills);
    }

    @Override
    public int hashCode() {
        return 31 * ItemStack.hashStackList(pills) + selected;
    }
}
