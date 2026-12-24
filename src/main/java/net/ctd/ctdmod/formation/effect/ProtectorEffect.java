package net.ctd.ctdmod.formation.effect;

import java.util.List;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.core.BlockPos;

/** An effect that helps other formations, see {@link net.ctd.ctdmod.formation.FormationProtector}. */
public interface ProtectorEffect extends FormationEffect {
    /** Centres of all the formations linked to it, even those it cannot help now. Also called on the client. */
    List<BlockPos> linkedTo(ActiveFormation formation);

    /** Centres of the formations it helps while it runs. Also called on the client. */
    List<BlockPos> protectedBy(ActiveFormation formation);
}
