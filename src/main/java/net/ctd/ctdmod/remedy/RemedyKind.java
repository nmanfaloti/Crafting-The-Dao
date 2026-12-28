package net.ctd.ctdmod.remedy;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import java.util.Optional;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.herb.PoisonHerbBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/** What an herb is good for once dried. All poison herbs make the same antidote: venom fights venom. */
public enum RemedyKind implements StringRepresentable {
    GINSENG(0xE0A94E),
    GINGER(0xE2703A),
    DEW(0x5CC7B4),
    MUSHROOM(0x8E6BC4),
    ANTIDOTE(0x86B83C),
    DAWN(0xFFC23C),
    LILY(0xB9C4F2),
    LINGZHI(0xB3262B);

    public static final Codec<RemedyKind> CODEC = StringRepresentable.fromEnum(RemedyKind::values);
    public static final StreamCodec<ByteBuf, RemedyKind> STREAM_CODEC =
            ByteBufCodecs.idMapper(ByIdMap.continuous(RemedyKind::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP), RemedyKind::ordinal);

    private final int color;

    RemedyKind(int color) {
        this.color = color;
    }

    /** Of the powder, and of what is made with it. */
    public int color() {
        return color;
    }

    /** Whether its herb comes from a crossing: the manual does not tell of it. */
    public boolean isCrossed() {
        return this == DAWN || this == LILY || this == LINGZHI;
    }

    /** What this fresh herb becomes, or empty if it is not one that is dried. */
    public static Optional<RemedyKind> of(ItemStack herb) {
        return CTDHerbs.all().stream().filter(known -> herb.is(known.item().get())).findFirst().map(RemedyKind::of);
    }

    private static RemedyKind of(CTDHerbs.Herb herb) {
        return herb.plant().get() instanceof PoisonHerbBlock ? ANTIDOTE : herb == CTDHerbs.GINSENG ? GINSENG
                : herb == CTDHerbs.MILLENNIAL_GINGER ? GINGER : herb == CTDHerbs.SPIRIT_DEW_GRASS ? DEW
                : herb == CTDHerbs.SHADOW_MUSHROOM ? MUSHROOM
                : herb == CTDHerbs.DAWN_GINSENG ? DAWN : herb == CTDHerbs.MOON_DEW_LILY ? LILY : herb == CTDHerbs.BLOOD_LINGZHI ? LINGZHI : null;
    }

    /** @param form the item it is in, as in its id */
    Component description(String form) {
        return Component.translatable("tooltip.ctdmod." + form + "." + getSerializedName());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
