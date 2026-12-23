package net.ctd.ctdmod.formation;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** A block entity standing at the centre of a formation, whatever it is built with. */
public interface FormationCenter {
    /** The formation of this centre. */
    FormationRunner runner();

    /** The formation, running or not, whose centre is at a position. Loads its chunk if needed. */
    static Optional<FormationRunner> runnerAt(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FormationCenter center ? Optional.of(center.runner())
                : Optional.empty();
    }
}
