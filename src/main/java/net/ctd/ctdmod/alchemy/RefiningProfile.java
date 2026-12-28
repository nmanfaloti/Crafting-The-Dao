package net.ctd.ctdmod.alchemy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/**
 * Tuning of the refining mini-game. Every alchemy recipe can override any value in its JSON, in a
 * {@code "refining"} object; missing values keep the defaults of {@link #DEFAULT}:
 *
 * <pre>{@code
 * "refining": { "condensation_width": 0.12, "explosion_ticks": 40 }
 * }</pre>
 * Rates and speeds are per tick, on a temperature scale from 0 to 1. The zone moves at up to about
 * {@code 0.38 × speed × (1 + rank_speedup × (rank - 1))} per tick: keep that below the heat and
 * cool rates, or the zone can outrun the player.
 * {@code fusion_penalty} is the mastery lost per ingredient added in the wrong order; {@code opening_width} and
 * {@code opening_speed} are the zone and the swing (radians per tick) of the {@link OpeningGesture}.
 */
public record RefiningProfile(
        float heatRate,
        float coolRate,
        int explosionTicks,
        float extractionWidth,
        float extractionSpeed,
        float condensationWidth,
        float condensationSpeed,
        float rankNarrowing,
        float rankSpeedup,
        float failBelow,
        float earthlyFrom,
        float heavenlyFrom,
        float divineFrom,
        float fusionPenalty,
        float openingWidth,
        float openingSpeed) {

    public static final RefiningProfile DEFAULT = new RefiningProfile(
            0.025f, 0.02f, 60,
            0.32f, 0.025f,
            0.16f, 0.04f,
            0.15f, 0.15f,
            0.40f, 0.70f, 0.90f, 0.97f,
            0.10f, 0.16f, 0.09f);

    private static final Codec<Float> FRACTION = Codec.floatRange(0f, 1f);

    public static final Codec<RefiningProfile> CODEC = RecordCodecBuilder.<RefiningProfile>create(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("heat_rate", DEFAULT.heatRate).forGetter(RefiningProfile::heatRate),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("cool_rate", DEFAULT.coolRate).forGetter(RefiningProfile::coolRate),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("explosion_ticks", DEFAULT.explosionTicks).forGetter(RefiningProfile::explosionTicks),
            FRACTION.optionalFieldOf("extraction_width", DEFAULT.extractionWidth).forGetter(RefiningProfile::extractionWidth),
            FRACTION.optionalFieldOf("extraction_speed", DEFAULT.extractionSpeed).forGetter(RefiningProfile::extractionSpeed),
            FRACTION.optionalFieldOf("condensation_width", DEFAULT.condensationWidth).forGetter(RefiningProfile::condensationWidth),
            FRACTION.optionalFieldOf("condensation_speed", DEFAULT.condensationSpeed).forGetter(RefiningProfile::condensationSpeed),
            FRACTION.optionalFieldOf("rank_narrowing", DEFAULT.rankNarrowing).forGetter(RefiningProfile::rankNarrowing),
            FRACTION.optionalFieldOf("rank_speedup", DEFAULT.rankSpeedup).forGetter(RefiningProfile::rankSpeedup),
            FRACTION.optionalFieldOf("fail_below", DEFAULT.failBelow).forGetter(RefiningProfile::failBelow),
            FRACTION.optionalFieldOf("earthly_from", DEFAULT.earthlyFrom).forGetter(RefiningProfile::earthlyFrom),
            FRACTION.optionalFieldOf("heavenly_from", DEFAULT.heavenlyFrom).forGetter(RefiningProfile::heavenlyFrom),
            FRACTION.optionalFieldOf("divine_from", DEFAULT.divineFrom).forGetter(RefiningProfile::divineFrom),
            FRACTION.optionalFieldOf("fusion_penalty", DEFAULT.fusionPenalty).forGetter(RefiningProfile::fusionPenalty),
            FRACTION.optionalFieldOf("opening_width", DEFAULT.openingWidth).forGetter(RefiningProfile::openingWidth),
            FRACTION.optionalFieldOf("opening_speed", DEFAULT.openingSpeed).forGetter(RefiningProfile::openingSpeed)
    ).apply(instance, RefiningProfile::new)).validate(RefiningProfile::validate);

    public static final StreamCodec<ByteBuf, RefiningProfile> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeFloat(p.heatRate);
                buf.writeFloat(p.coolRate);
                ByteBufCodecs.VAR_INT.encode(buf, p.explosionTicks);
                buf.writeFloat(p.extractionWidth);
                buf.writeFloat(p.extractionSpeed);
                buf.writeFloat(p.condensationWidth);
                buf.writeFloat(p.condensationSpeed);
                buf.writeFloat(p.rankNarrowing);
                buf.writeFloat(p.rankSpeedup);
                buf.writeFloat(p.failBelow);
                buf.writeFloat(p.earthlyFrom);
                buf.writeFloat(p.heavenlyFrom);
                buf.writeFloat(p.divineFrom);
                buf.writeFloat(p.fusionPenalty);
                buf.writeFloat(p.openingWidth);
                buf.writeFloat(p.openingSpeed);
            },
            buf -> new RefiningProfile(buf.readFloat(), buf.readFloat(), ByteBufCodecs.VAR_INT.decode(buf),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat()));

    private static DataResult<RefiningProfile> validate(RefiningProfile profile) {
        if (!(profile.failBelow <= profile.earthlyFrom && profile.earthlyFrom <= profile.heavenlyFrom
                && profile.heavenlyFrom <= profile.divineFrom)) {
            return DataResult.error(() -> "Grade thresholds must be ordered: fail_below <= earthly_from <= heavenly_from <= divine_from");
        }
        if (profile.rankNarrowing * 3 >= 1f) {
            return DataResult.error(() -> "rank_narrowing is too high: the zone would vanish at rank 4");
        }
        return DataResult.success(profile);
    }

    /**
     * Grade from the mastery: 0 = failed, 1 = mortal, 2 = earthly, 3 = heavenly, 4 = divine.
     * The flame may not allow the best ones (see {@link net.ctd.ctdmod.alchemy.flame.FlameInfluence#pillGrade}), nor the
     * herbs (see {@link net.ctd.ctdmod.recipe.AlchemyRecipe#maxGrade}).
     */
    public int gradeFor(float mastery) {
        if (mastery < failBelow) {
            return 0;
        }
        if (mastery < earthlyFrom) {
            return 1;
        }
        if (mastery < heavenlyFrom) {
            return 2;
        }
        return mastery < divineFrom ? 3 : 4;
    }
}
