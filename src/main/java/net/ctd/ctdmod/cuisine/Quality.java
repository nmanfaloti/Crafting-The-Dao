package net.ctd.ctdmod.cuisine;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.ctd.ctdmod.herb.HerbStage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;

/** How good a dish is: old herbs, and the right moment to take it off the fire. */
public enum Quality implements StringRepresentable {
    BURNT(ChatFormatting.DARK_GRAY),
    BLAND(ChatFormatting.GRAY),
    GOOD(ChatFormatting.GREEN),
    REFINED(ChatFormatting.AQUA),
    HEAVENLY(ChatFormatting.GOLD);

    public static final Codec<Quality> CODEC = StringRepresentable.fromEnum(Quality::values);
    public static final StreamCodec<ByteBuf, Quality> STREAM_CODEC =
            ByteBufCodecs.idMapper(ByIdMap.continuous(Quality::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP), Quality::ordinal);

    private final ChatFormatting color;

    Quality(ChatFormatting color) {
        this.color = color;
    }

    /** @param herb the youngest herb in it */
    public static Quality of(HerbStage herb, Doneness doneness) {
        if (doneness == Doneness.BURNT) {
            return BURNT;
        }
        int points = Math.max(0, herb.ordinal() - HerbStage.YOUNG.ordinal()) + (doneness == Doneness.PERFECT ? 1 : 0);
        return values()[Mth.clamp(BLAND.ordinal() + points, BLAND.ordinal(), HEAVENLY.ordinal())];
    }

    /** Not for a burnt dish, which does nothing. */
    int pick(int[] byQuality) {
        return byQuality[Math.max(0, ordinal() - BLAND.ordinal())];
    }

    public Component displayName() {
        return Component.translatable("quality.ctdmod.dish." + getSerializedName()).withStyle(color);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
