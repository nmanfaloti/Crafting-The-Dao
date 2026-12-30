package net.ctd.ctdmod.season;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * Where the world is in the year. It follows the age of the world, not the hour of the day, which commands change and rules stop.
 *
 * @param ahead      ticks to add to the age of the world: the nights that were slept through, and what commands asked for
 * @param starsUntil age of the world at which the rain of stars ends
 */
public record SkyCalendar(long ahead, long starsUntil) {
    public static final SkyCalendar NEW = new SkyCalendar(0, 0);
    public static final Codec<SkyCalendar> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.optionalFieldOf("ahead", 0L).forGetter(SkyCalendar::ahead),
            Codec.LONG.optionalFieldOf("stars_until", 0L).forGetter(SkyCalendar::starsUntil)
    ).apply(instance, SkyCalendar::new));
    public static final StreamCodec<ByteBuf, SkyCalendar> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, SkyCalendar::ahead, ByteBufCodecs.VAR_LONG, SkyCalendar::starsUntil, SkyCalendar::new);

    private static final long YEAR = Season.values().length * SeasonSettings.LENGTH;

    private long inYear(long age) {
        return Math.floorMod(age + ahead, YEAR);
    }

    public Season season(long age) {
        return Season.values()[(int) (inYear(age) / SeasonSettings.LENGTH)];
    }

    /** How much of the season is over, from 0 to 1. */
    public float part(long age) {
        return (inYear(age) % SeasonSettings.LENGTH) / (float) SeasonSettings.LENGTH;
    }

    /** How far the colours have gone to those of the next season: 0 most of the time, then a few steps. */
    public float turning(long age) {
        float turned = Mth.clamp((part(age) - SeasonSettings.TURNS_FROM) / (1 - SeasonSettings.TURNS_FROM), 0, 1);
        return Mth.floor(turned * SeasonSettings.STEPS) / (float) SeasonSettings.STEPS;
    }

    public boolean isStarRain(long age) {
        return age < starsUntil;
    }

    SkyCalendar later(long ticks) {
        return new SkyCalendar(Math.floorMod(ahead + ticks, YEAR), starsUntil);
    }

    /** At the first moment of this season. */
    SkyCalendar at(Season season, long age) {
        return later(season.ordinal() * SeasonSettings.LENGTH - inYear(age));
    }

    SkyCalendar starsUntil(long age) {
        return new SkyCalendar(ahead, age);
    }
}
