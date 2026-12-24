package net.ctd.ctdmod.formation.effect;

import java.util.List;
import java.util.stream.Stream;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** An effect that helps other formations, see {@link net.ctd.ctdmod.formation.FormationProtector}. */
public interface ProtectorEffect extends FormationEffect {
    /** Centres of all the formations linked to it, even those it cannot help now. Also called on the client. */
    List<BlockPos> linkedTo(ActiveFormation formation);

    /** Centres of the formations it helps while it runs. Also called on the client. */
    List<BlockPos> protectedBy(ActiveFormation formation);

    /** The running formations that a formation helps now. Only on the server. */
    static Stream<FormationRunner> helpedBy(ActiveFormation protection) {
        if (!(protection.formation().effect() instanceof ProtectorEffect effect)) {
            return Stream.empty();
        }
        Level level = protection.level();
        return effect.protectedBy(protection).stream().filter(level::isLoaded)
                .flatMap(core -> FormationCenter.runnerAt(level, core).stream())
                .filter(runner -> runner.isActive() && runner.formation() != null && runner.protector().isActive());
    }
}
