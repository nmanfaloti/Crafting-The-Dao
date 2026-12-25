package net.ctd.ctdmod.alchemy.repair;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * How a kind of cauldron is repaired, in the {@code "repair"} object of its tier. Only the material is needed:
 *
 * <pre>{@code
 * "repair": { "material": { "item": "minecraft:copper_ingot" }, "color": 14715466 }
 * }</pre>
 *
 * @param material       what is melted, one item for each round
 * @param color          colour of the material once molten, as RGB
 * @param meltTime       ticks to spend in the green zone to melt one
 * @param heatRate       how fast it heats, per tick
 * @param coolRate       how fast it cools, per tick
 * @param boilOverTicks  ticks in a row in the red zone after which the metal is lost
 * @param zoneWidth      width of the green zone
 * @param zoneSpeed      how fast the green zone moves
 * @param goodMastery    mastery of the melting from which one item can give two points
 * @param sealWidth      width of the golden zone of the sealing
 * @param sealSpeed      swing of its needle, in radians per tick
 */
public record RepairProfile(Ingredient material, int color, int meltTime, float heatRate, float coolRate, int boilOverTicks,
        float zoneWidth, float zoneSpeed, float goodMastery, float sealWidth, float sealSpeed) {
    private static final Codec<Float> FRACTION = Codec.floatRange(0f, 1f);

    public static final Codec<RepairProfile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("material").forGetter(RepairProfile::material),
            Codec.INT.optionalFieldOf("color", 0xFF9A2E).forGetter(RepairProfile::color),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("melt_time", 80).forGetter(RepairProfile::meltTime),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("heat_rate", 0.025f).forGetter(RepairProfile::heatRate),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("cool_rate", 0.02f).forGetter(RepairProfile::coolRate),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("boil_over_ticks", 60).forGetter(RepairProfile::boilOverTicks),
            FRACTION.optionalFieldOf("zone_width", 0.26f).forGetter(RepairProfile::zoneWidth),
            FRACTION.optionalFieldOf("zone_speed", 0.03f).forGetter(RepairProfile::zoneSpeed),
            FRACTION.optionalFieldOf("good_mastery", 0.7f).forGetter(RepairProfile::goodMastery),
            FRACTION.optionalFieldOf("seal_width", 0.16f).forGetter(RepairProfile::sealWidth),
            FRACTION.optionalFieldOf("seal_speed", 0.09f).forGetter(RepairProfile::sealSpeed)
    ).apply(instance, RepairProfile::new));
}
