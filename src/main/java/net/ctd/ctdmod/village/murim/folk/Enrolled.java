package net.ctd.ctdmod.village.murim.folk;

import java.util.Optional;

import net.minecraft.core.BlockPos;

/** Someone a {@link Village} knows. */
public interface Enrolled {
    /** The village, as in {@link Villages}. */
    long village();

    /** Their place there, where the village was made with them; nothing for those it does not replace. */
    Optional<BlockPos> place();
}
