package net.ctd.ctdmod.alchemy.flame;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;

/**
 * What a flame changes in the refining. A flame that gives only part of its power is nearer to {@link #NEUTRAL}.
 *
 * @param progress     how fast the refining advances (1 = normal)
 * @param temperature  how fast the temperature moves
 * @param zoneSpeed    how fast the green zone moves
 * @param experience   alchemist experience gained
 * @param doubleChance chance that the pills are doubled
 * @param refund       chance that a failure leaves the ingredients whole
 * @param purity       share of the toxicity of the pills that burns away
 * @param pillGrade    best grade it can give to a pill, whatever its power
 */
public record FlameInfluence(float progress, float temperature, float zoneSpeed, float experience, float doubleChance, float refund,
        float purity, int pillGrade) {
    public static final FlameInfluence NEUTRAL = new FlameInfluence(1, 1, 1, 1, 0, 0, 0, ItemGrade.HEAVENLY.level());
    private static final String KEY = "flame_influence.ctdmod.";

    public static final MapCodec<FlameInfluence> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("progress_multiplier", 1f).forGetter(FlameInfluence::progress),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("temperature_multiplier", 1f).forGetter(FlameInfluence::temperature),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("zone_speed_multiplier", 1f).forGetter(FlameInfluence::zoneSpeed),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("experience_multiplier", 1f).forGetter(FlameInfluence::experience),
            Codec.floatRange(0f, 1f).optionalFieldOf("double_chance", 0f).forGetter(FlameInfluence::doubleChance),
            Codec.floatRange(0f, 1f).optionalFieldOf("refund_chance", 0f).forGetter(FlameInfluence::refund),
            Codec.floatRange(0f, 1f).optionalFieldOf("pill_purity", 0f).forGetter(FlameInfluence::purity),
            ItemGrade.CODEC.xmap(ItemGrade::level, ItemGrade::fromLevel).optionalFieldOf("best_pill_grade", ItemGrade.HEAVENLY.level())
                    .forGetter(FlameInfluence::pillGrade)
    ).apply(instance, FlameInfluence::new));

    /** The influence of the flame when it gives this share of its power, 0 to 1. */
    public FlameInfluence at(float power) {
        return new FlameInfluence(Mth.lerp(power, 1, progress), Mth.lerp(power, 1, temperature), Mth.lerp(power, 1, zoneSpeed),
                Mth.lerp(power, 1, experience), doubleChance * power, refund * power,
                purity * power, pillGrade);
    }

    /** One line for each thing it changes. */
    public List<Component> describe() {
        List<Component> lines = new ArrayList<>();
        line(lines, "progress", progress - 1);
        line(lines, "temperature", temperature - 1);
        line(lines, "zone_speed", zoneSpeed - 1);
        line(lines, "experience", experience - 1);
        line(lines, "double_chance", doubleChance);
        line(lines, "refund_chance", refund);
        line(lines, "pill_purity", -purity);
        if (pillGrade > NEUTRAL.pillGrade) {
            lines.add(Component.translatable(KEY + "pill_grade", ItemGrade.fromLevel(pillGrade).displayName()));
        }
        return lines;
    }

    private static void line(List<Component> lines, String name, float change) {
        int percent = Math.round(change * 100);
        if (percent != 0) {
            lines.add(Component.translatable(KEY + name, (percent > 0 ? "+" : "") + percent));
        }
    }
}
