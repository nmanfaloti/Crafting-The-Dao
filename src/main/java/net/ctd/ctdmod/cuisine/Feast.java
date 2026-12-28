package net.ctd.ctdmod.cuisine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/** What is on the table of a feast. @param guests who already ate: one serving each */
public record Feast(Meal meal, int servings, List<UUID> guests) {
    public static final Codec<Feast> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Meal.CODEC.fieldOf("meal").forGetter(Feast::meal),
            ExtraCodecs.intRange(1, CookingSettings.FEAST).fieldOf("servings").forGetter(Feast::servings),
            UUIDUtil.CODEC.listOf().optionalFieldOf("guests", List.of()).forGetter(Feast::guests)
    ).apply(instance, Feast::new));
    public static final StreamCodec<ByteBuf, Feast> STREAM_CODEC = StreamCodec.composite(
            Meal.STREAM_CODEC, Feast::meal,
            ByteBufCodecs.VAR_INT, Feast::servings,
            UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list()), Feast::guests,
            Feast::new);

    static Feast of(Meal meal) {
        return new Feast(meal, CookingSettings.FEAST, List.of());
    }

    /** Once this one has eaten. Not for the last serving. */
    Feast after(UUID guest) {
        List<UUID> all = new ArrayList<>(guests);
        all.add(guest);
        return new Feast(meal, servings - 1, List.copyOf(all));
    }

    /** How much longer it is felt with this company. */
    float longer() {
        return 1 + CookingSettings.EACH_GUEST * Math.min(guests.size(), CookingSettings.MOST_GUESTS);
    }
}
