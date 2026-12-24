package net.ctd.ctdmod.formation.trap;

import net.minecraft.core.BlockPos;

/**
 * What an enemy remembers of the {@link Labyrinth} they are in.
 *
 * @param core  centre of the formation
 * @param since when they entered
 */
public record LabyrinthStay(BlockPos core, long since) {
    public static final LabyrinthStay NONE = new LabyrinthStay(BlockPos.ZERO, 0);
}
