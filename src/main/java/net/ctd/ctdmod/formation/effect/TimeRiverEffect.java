package net.ctd.ctdmod.formation.effect;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.rune.ActiveRunes;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.AddMachinesEffect;
import net.ctd.ctdmod.formation.rune.effect.FreeFuelEffect;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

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

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(FormationEffect.line("time_river", RuneEffect.number(speeds.get(level))),
                FormationEffect.line("time_river.machines", maxMachines));
    }

    int machinesOf(ActiveFormation formation) {
        double added = formation.runes().effects(AddMachinesEffect.class)
                .mapToDouble(applied -> applied.effect().machines() * applied.strength()).sum();
        return maxMachines + (int) Math.round(added);
    }

    /** What the speed of a machine is multiplied by. */
    float speedOf(ActiveFormation formation, MachineKind kind) {
        ActiveRunes runes = formation.runes();
        float speed = speeds.get(formation.powerLevel()) * runes.change(RuneValues.MACHINE_SPEED, 1, 1)
                * kind.factorOf(runes);
        return 1 + (runes.limit(RuneValues.TIME_SPEED, speed) - 1) * formation.efficiency();
    }

    /** What a formation of any kind multiplies the speed of a machine by, 0 if it does not. */
    public static float speedOf(ActiveFormation formation, BlockEntity machine) {
        return formation.formation().effect() instanceof TimeRiverEffect river
                ? river.speedOf(formation, MachineKind.of(machine)) : 0;
    }

    /** The river that makes a machine work faster now, if any. */
    public static Optional<ActiveFormation> riverOver(ServerLevel level, BlockEntity machine) {
        return FormationManager.strongestAt(level, machine.getBlockPos().getCenter(),
                formation -> speedOf(formation, machine));
    }

    /** Share of the fuel that furnaces do not use. */
    public static float savedFuel(ActiveFormation formation) {
        return FreeFuelEffect.isFree(formation) ? 1
                : 1 - formation.runes().change(RuneValues.FURNACE_FUEL, 1, formation.efficiency());
    }

    /**
     * Adds what the runes bring to the experience that a furnace gives. Overlapping zones do not add up: the best one
     * counts.
     *
     * @param place where the experience appears
     * @param given what the furnace gives without them
     */
    public static void addExperience(ServerLevel level, BlockPos furnace, Vec3 place, float given) {
        FormationManager.strongestAt(level, furnace.getCenter(), TimeRiverEffect::addedExperience).ifPresent(river -> {
            float added = given * addedExperience(river);
            int points = (int) added + (level.getRandom().nextFloat() < added % 1 ? 1 : 0);
            ExperienceOrb.award(level, place, points);
        });
    }

    /** Share of their experience added to the one of the furnaces. */
    private static float addedExperience(ActiveFormation formation) {
        return formation.runes().change(RuneValues.FURNACE_EXPERIENCE, 0, formation.efficiency());
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new TimeRiver(formation, this);
    }
}
