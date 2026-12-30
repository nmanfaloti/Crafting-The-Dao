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
import net.minecraft.util.StringRepresentable;

/** How good a dish is: old herbs, the right fire, a ladle that turns, and the right moment. The best one needs them all. */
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

    /**
     * @param herb   the youngest herb in it
     * @param tended whether it cooked over the fire it likes
     * @param caught how many times it stuck to the bottom
     */
    public static Quality of(HerbStage herb, Doneness doneness, boolean tended, int caught) {
        if (doneness == Doneness.BURNT) {
            return BURNT;
        }
        int points = Math.max(0, herb.ordinal() - HerbStage.YOUNG.ordinal()) + (doneness == Doneness.PERFECT ? 1 : 0) + (tended ? 1 : 0) - caught;
        return points >= 4 ? HEAVENLY : points >= 2 ? REFINED : points == 1 ? GOOD : BLAND;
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
