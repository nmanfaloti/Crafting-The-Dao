package net.ctd.ctdmod.season.beast;

import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.ctd.ctdmod.season.Season;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** The divine beasts, one for each season. */
public enum DivineKind {
    AZURE_DRAGON(Season.SPRING),
    VERMILION_BIRD(Season.SUMMER),
    WHITE_TIGER(Season.AUTUMN),
    BLACK_TORTOISE(Season.WINTER);

    public static final StreamCodec<ByteBuf, DivineKind> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], DivineKind::ordinal);

    private final Season season;

    DivineKind(Season season) {
        this.season = season;
    }

    public Season season() {
        return season;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
