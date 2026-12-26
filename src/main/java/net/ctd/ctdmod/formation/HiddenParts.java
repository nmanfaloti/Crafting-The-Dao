package net.ctd.ctdmod.formation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Hides from strangers the blocks some running formations are made of: their centre, their corners and their runes, see
 * {@link FormationLook#hidesParts}. The blocks are still there: a stranger can bump into them, or break them. They show
 * again once the formation is off or breached.
 */
public final class HiddenParts {
    private HiddenParts() {
    }

    /** Whether a player does not see the blocks of a running formation. Works on both sides. */
    public static boolean areHiddenFrom(ActiveFormation formation, Player player) {
        return formation.look().hidesParts() && FormationFriends.isStranger(formation, player);
    }

    /** Whether a player does not see what a formation has at a position. Works on both sides. */
    public static boolean isHiddenFrom(Player player, Level level, BlockPos pos) {
        for (ActiveFormation formation : FormationGuard.withPartAt(level, pos)) {
            if (areHiddenFrom(formation, player)) {
                return true;
            }
        }
        return false;
    }

    /** The same for the player of this client. */
    public static boolean isHiddenHere(Level level, BlockPos pos) {
        if (!FormationGuard.withPartAt(level, pos).isEmpty()) {
            for (Player player : level.players()) {
                if (player.isLocalPlayer()) {
                    return isHiddenFrom(player, level, pos);
                }
            }
        }
        return false;
    }
}
