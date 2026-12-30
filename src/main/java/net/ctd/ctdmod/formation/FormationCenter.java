package net.ctd.ctdmod.formation;

import java.util.Optional;

import net.ctd.ctdmod.blockentity.formation.FormationAnimation;
import net.ctd.ctdmod.formation.brief.BriefFormations;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** A block entity standing at the centre of a formation, whatever it is built with. */
public interface FormationCenter {
    /** The formation of this centre. */
    FormationRunner runner();

    /** What the client shows of it. */
    FormationAnimation formationAnimation();

    /** The centre at a position: a block, or one that a skill drew for a moment. Loads its chunk if needed. */
    static Optional<FormationCenter> at(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FormationCenter center ? Optional.of(center)
                : BriefFormations.at(level, pos).map(FormationCenter.class::cast);
    }

    /** The formation, running or not, whose centre is at a position. Loads its chunk if needed. */
    static Optional<FormationRunner> runnerAt(Level level, BlockPos pos) {
        return at(level, pos).map(FormationCenter::runner);
    }

    /** The same, only for a centre that is a block: what a player clicks on. */
    static Optional<FormationRunner> builtAt(Level level, BlockPos pos) {
        return runnerAt(level, pos).filter(formation -> !formation.isBrief());
    }

    /** The formation, running or not, whose centre a player looks at from close enough to touch it. */
    static Optional<FormationRunner> lookedAtBy(Player player) {
        return player.pick(player.blockInteractionRange(), 1, false) instanceof BlockHitResult hit
                ? builtAt(player.level(), hit.getBlockPos()) : Optional.empty();
    }
}
