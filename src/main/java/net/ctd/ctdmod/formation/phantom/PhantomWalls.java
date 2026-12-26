package net.ctd.ctdmod.formation.phantom;

import java.util.Optional;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationGuard;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Finds the phantom blocks of the running formations. Works on both sides. */
public final class PhantomWalls {
    /** A block that vanished comes back once the player is this much farther, so that it does not blink. */
    public static final double RETURN = 0.5;

    private PhantomWalls() {
    }

    /** What a running formation does, if it is a Phantom Wall. */
    public static Optional<PhantomWallEffect> effectOf(ActiveFormation formation) {
        return formation.isActive() && formation instanceof FormationRunner runner
                && runner.effect() instanceof PhantomWallEffect effect ? Optional.of(effect) : Optional.empty();
    }

    /** The formation that shows a phantom block at a position. A place only belongs to one of them. */
    public static Optional<ActiveFormation> at(Level level, BlockPos pos) {
        for (ActiveFormation formation : FormationGuard.in(level)) {
            Optional<PhantomWallEffect> effect = effectOf(formation);
            if (effect.isPresent() && effect.get().shownBy(formation).containsKey(pos)) {
                return Optional.of(formation);
            }
        }
        return Optional.empty();
    }

    /** Whether what is at a place lets a phantom block show there: it hides neither blocks nor water. */
    public static boolean hasRoom(BlockState real) {
        return real.isAir() || real.canBeReplaced() && real.getFluidState().isEmpty();
    }

    /** The place of a player and of what they ride. */
    public static AABB bodyOf(Player player) {
        return player.getRootVehicle().getBoundingBox().minmax(player.getBoundingBox());
    }

    /** Whether a player surely sees a phantom block at a position: they are neither close to it nor placing blocks. */
    static boolean isSeenBy(Player player, BlockPos pos) {
        return at(player.level(), pos).filter(formation -> !PhantomBlocks.of(formation).isPlacedBy(player)
                && !bodyOf(player).inflate(effectOf(formation).orElseThrow().distanceFor(formation, player) + RETURN)
                        .intersects(new AABB(pos))).isPresent();
    }
}
