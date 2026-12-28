package net.ctd.ctdmod.herb;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Age of a picked herb. Out of a Sandalwood Box it loses a century each day, wherever it is: the loss is counted from the
 * date when the herb is looked at again, so nothing has to tick in chests. All herbs lose it at the same moment, so those of
 * the same age still stack.
 *
 * @param years when it was last looked at
 * @param day   last day of the world it still has these years, or {@link #KEPT} as long as it does not age
 * @param pure  whether iron or a bare hand never soiled it, see {@link JadeShearsItem}
 */
public record HerbAge(int years, long day, boolean pure) {
    public static final int CENTURY = 100;
    public static final int OLDEST = HerbStage.ANCESTRAL.years();
    private static final long KEPT = -1;
    private static final long DAY = Level.TICKS_PER_DAY;

    /** Of an herb that comes from a command or a recipe without saying. */
    public static final HerbAge DEFAULT = kept(CENTURY, true);

    public static final Codec<HerbAge> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.intRange(CENTURY, OLDEST).fieldOf("years").forGetter(HerbAge::years),
            Codec.LONG.optionalFieldOf("day", KEPT).forGetter(HerbAge::day),
            Codec.BOOL.optionalFieldOf("pure", true).forGetter(HerbAge::pure)
    ).apply(instance, HerbAge::new));

    public static final StreamCodec<ByteBuf, HerbAge> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HerbAge::years,
            ByteBufCodecs.VAR_LONG, HerbAge::day,
            ByteBufCodecs.BOOL, HerbAge::pure,
            HerbAge::new);

    /** An herb that does not age. */
    public static HerbAge kept(int years, boolean pure) {
        return new HerbAge(years, KEPT, pure);
    }

    /** An herb just picked: it stays as it is until the end of the next day. */
    public static HerbAge picked(int years, boolean pure, long today) {
        return new HerbAge(years, today + 1, pure);
    }

    public static long today(Level level) {
        return level.getGameTime() / DAY;
    }

    public static HerbAge of(ItemStack stack) {
        return stack.getOrDefault(CTDDataComponents.HERB_AGE.get(), DEFAULT);
    }

    public static void set(ItemStack stack, HerbAge age) {
        stack.set(CTDDataComponents.HERB_AGE.get(), age);
    }

    public HerbStage stage() {
        return HerbStage.of(years);
    }

    public boolean isKept() {
        return day == KEPT;
    }

    /** What it has become by that day. It never gets younger than a century. */
    public HerbAge on(long today) {
        if (isKept() || today <= day) {
            return this;
        }
        return new HerbAge((int) Math.max(CENTURY, years - (today - day) * CENTURY), today, pure);
    }

    /** The herb out of a box, which starts to age. */
    public HerbAge aging(long today) {
        return isKept() ? picked(years, pure, today) : on(today);
    }

    /** The herb in a box, which stops to age. */
    public HerbAge kept(long today) {
        return kept(on(today).years, pure);
    }

    /** The stack as it is that day: itself if nothing changes, otherwise a copy. */
    public static ItemStack settle(ItemStack stack, long today) {
        if (!(stack.getItem() instanceof HerbItem)) {
            return stack;
        }
        HerbAge age = of(stack);
        HerbAge now = age.on(today);
        if (now == age) {
            return stack;
        }
        ItemStack settled = stack.copy();
        set(settled, now);
        return settled;
    }
}
