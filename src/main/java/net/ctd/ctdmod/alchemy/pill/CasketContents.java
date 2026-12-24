package net.ctd.ctdmod.alchemy.pill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * The state of a pill casket. Like every item component, never changed: each change makes a new one.
 *
 * @param pill    the pill inside, or empty
 * @param open    whether the lid is open, or opening
 * @param movedAt game time when the lid last started to move
 */
public record CasketContents(ItemStack pill, boolean open, long movedAt) {
    /** Closed, for long enough not to look like it is closing. */
    public static final CasketContents EMPTY = new CasketContents(ItemStack.EMPTY, false, Long.MIN_VALUE / 2);

    public static final Codec<CasketContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("pill", ItemStack.EMPTY).forGetter(CasketContents::pill),
            Codec.BOOL.optionalFieldOf("open", false).forGetter(CasketContents::open),
            Codec.LONG.optionalFieldOf("moved_at", EMPTY.movedAt).forGetter(CasketContents::movedAt)
    ).apply(instance, CasketContents::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CasketContents> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, CasketContents::pill,
            ByteBufCodecs.BOOL, CasketContents::open,
            ByteBufCodecs.VAR_LONG, CasketContents::movedAt,
            CasketContents::new);

    public CasketContents {
        pill = pill.copy();
    }

    @Override
    public ItemStack pill() {
        return pill.copy();
    }

    public CasketContents withPill(ItemStack newPill) {
        return new CasketContents(newPill, open, movedAt);
    }

    public CasketContents toggled(long time) {
        return new CasketContents(pill, !open, time);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CasketContents casket && open == casket.open && movedAt == casket.movedAt
                && ItemStack.matches(pill, casket.pill);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * ItemStack.hashItemAndComponents(pill) + Boolean.hashCode(open)) + Long.hashCode(movedAt);
    }
}
