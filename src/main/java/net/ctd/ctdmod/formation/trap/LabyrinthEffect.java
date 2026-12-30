package net.ctd.ctdmod.formation.trap;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import it.unimi.dsi.fastutil.HashCommon;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Brings back the enemies who leave the zone, unless they take the good one of its eight doors, see {@link Labyrinth}.
 * Doors are numbered clockwise from the east, and each one takes an eighth of the way around.
 *
 * @param doorSeconds     for each level, how long the same door stays the good one
 * @param freeExitMinutes after this time, an enemy can leave from everywhere
 * @param energyPerReturn energy used to bring an enemy back, in ticks of normal use
 */
public record LabyrinthEffect(Map<FormationLevel, Integer> doorSeconds, float freeExitMinutes, int energyPerReturn)
        implements FormationEffect {
    public static final int DOORS = 8;
    private static final int TICKS_PER_SECOND = 20;
    private static final int TICKS_PER_MINUTE = 60 * TICKS_PER_SECOND;

    public static final MapCodec<LabyrinthEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(ExtraCodecs.POSITIVE_INT).fieldOf("door_seconds")
                    .forGetter(LabyrinthEffect::doorSeconds),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("free_exit_minutes").forGetter(LabyrinthEffect::freeExitMinutes),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("energy_per_return").forGetter(LabyrinthEffect::energyPerReturn)
    ).apply(instance, LabyrinthEffect::new));

    @Override
    public MapCodec<LabyrinthEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(FormationEffect.line("labyrinth", doorSeconds.get(level)),
                FormationEffect.line("labyrinth.free_exit", RuneEffect.number(freeExitMinutes)),
                FormationEffect.line("labyrinth.cost", FormationEffect.seconds(energyPerReturn)));
    }

    /** The door that lets out now. Both sides find the same one, and it is never twice the same in a row. */
    public int goodDoor(ActiveFormation formation) {
        long turn = formation.level().getGameTime() / doorTicks(formation);
        long luck = HashCommon.mix(HashCommon.mix(formation.shape().core().asLong()) + turn);
        // Turn by turn a door of the sides, then one of the corners
        return (int) Math.floorMod(luck, DOORS / 2) * 2 + (int) (turn % 2);
    }

    long doorTicks(ActiveFormation formation) {
        return Math.max(1, Math.round(doorSeconds.get(formation.powerLevel()) * TICKS_PER_SECOND
                / formation.runes().change(RuneValues.DOOR_CHANGES, 1, 1)));
    }

    /** The door someone takes to leave at a position. */
    static int doorTo(BlockPos core, Vec3 position) {
        Vec3 way = position.subtract(core.getCenter());
        return Math.floorMod(Math.round((float) (Mth.atan2(way.z, way.x) / Mth.TWO_PI) * DOORS), DOORS);
    }

    /** How well the lights of the doors tell the good one, 1 being the normal strength. */
    public static float hintStrength(ActiveFormation formation) {
        return formation.runes().change(RuneValues.DOOR_HINT, 1, 1);
    }

    long freeExitTicks(ActiveFormation formation) {
        return Math.round(formation.runes().change(RuneValues.FREE_EXIT, freeExitMinutes, 1) * TICKS_PER_MINUTE);
    }

    static float pearlFailure(ActiveFormation formation) {
        return formation.runes().change(RuneValues.PEARL_FAILURE, 0, formation.efficiency());
    }

    @Override
    public boolean bars(ActiveFormation formation, LivingEntity entity) {
        return FormationFriends.isEnemy(formation, entity);
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new Labyrinth(formation, this);
    }
}
