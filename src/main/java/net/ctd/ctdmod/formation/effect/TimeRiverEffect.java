package net.ctd.ctdmod.formation.effect;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.ActiveRunes;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.AddMachinesEffect;
import net.minecraft.util.ExtraCodecs;

/**
 * Makes the machines of the zone work faster, see {@link TimeRiver}.
 *
 * @param speeds      for each level, what their speed is multiplied by
 * @param maxMachines how many machines it reaches at most
 */
public record TimeRiverEffect(Map<FormationLevel, Float> speeds, int maxMachines) implements FormationEffect {
    public static final MapCodec<TimeRiverEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Codec.floatRange(1, Float.MAX_VALUE)).fieldOf("speeds")
                    .forGetter(TimeRiverEffect::speeds),
            ExtraCodecs.POSITIVE_INT.fieldOf("max_machines").forGetter(TimeRiverEffect::maxMachines)
    ).apply(instance, TimeRiverEffect::new));

    @Override
    public MapCodec<TimeRiverEffect> codec() {
        return CODEC;
    }

    int machinesOf(ActiveFormation formation) {
        double added = formation.runes().effects(AddMachinesEffect.class)
                .mapToDouble(applied -> applied.effect().machines() * applied.strength()).sum();
        return maxMachines + (int) Math.round(added);
    }

    /** What the speed of a machine is multiplied by. */
    float speedOf(ActiveFormation formation, boolean isBrewing) {
        ActiveRunes runes = formation.runes();
        float speed = speeds.get(formation.powerLevel()) * runes.change(RuneValues.MACHINE_SPEED, 1, 1);
        if (isBrewing) {
            speed *= runes.change(RuneValues.BREWING_SPEED, 1, 1);
        }
        return 1 + (runes.limit(RuneValues.TIME_SPEED, speed) - 1) * formation.efficiency();
    }

    /** Share of the fuel that furnaces do not use. */
    static float savedFuel(ActiveFormation formation) {
        return 1 - formation.runes().change(RuneValues.FURNACE_FUEL, 1, formation.efficiency());
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new TimeRiver(formation, this);
    }
}
