package net.ctd.ctdmod.formation;

import java.util.List;
import java.util.stream.Stream;

import net.ctd.ctdmod.formation.effect.ProtectorEffect;
import net.ctd.ctdmod.formation.source.SpiritSourceEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

/** What a formation gets from the {@link EnergySource}s linked to the same protection, before using its own energy. */
final class SharedEnergy {
    private static final String TAG_USED = "UsesSharedEnergy";

    private final FormationRunner runner;
    private List<EnergySource> sources = List.of();
    /** Whether the sources were looked for since the formation started or was loaded. */
    private boolean known;
    /** Whether the last energy came from a source: the formation may then count on it. */
    private boolean used;

    SharedEnergy(FormationRunner runner) {
        this.runner = runner;
    }

    /** Looks for the sources again. */
    void refresh() {
        known = true;
        sources = protection().flatMap(ProtectorEffect::helpedBy)
                .flatMap(linked -> linked.ticker() instanceof EnergySource source ? Stream.of(source) : Stream.empty())
                .toList();
    }

    void forget() {
        known = false;
        sources = List.of();
    }

    /** The formation that links the sources to this one, which may be itself. */
    private Stream<FormationRunner> protection() {
        return runner.effect() instanceof ProtectorEffect ? Stream.of(runner) : runner.protector().active().stream();
    }

    /** Takes some energy, see {@link EnergySource#draw}. */
    boolean draw(float ticks) {
        if (!known) {
            refresh();
        }
        for (EnergySource source : sources) {
            if (source.draw(ticks)) {
                used = true;
                return true;
            }
        }
        return false;
    }

    /** Whether the last energy came from a source. */
    boolean isUsed() {
        return used;
    }

    /** Whether the formation counts on a source that is maybe not in the world now, or is breached. */
    boolean isAwaited() {
        return used && protection().anyMatch(SharedEnergy::hasSomeoneAway);
    }

    private static boolean hasSomeoneAway(FormationRunner protection) {
        return protection.effect() instanceof ProtectorEffect effect
                && effect.protectedBy(protection).stream().anyMatch(core -> isAway(protection, core));
    }

    private static boolean isAway(FormationRunner protection, BlockPos core) {
        // Its chunk may be there while the game did not start it yet
        return !protection.level().isLoaded(core) || FormationCenter.runnerAt(protection.level(), core)
                .filter(linked -> linked.isBreached() || linked.isActive() && linked.formation() == null).isPresent();
    }

    /** Whether a source is linked to it, for its tooltip. Also works on the client. */
    boolean hasSource() {
        Level level = runner.level();
        return protection().filter(FormationRunner::isActive)
                .flatMap(protection -> ((ProtectorEffect) protection.effect()).protectedBy(protection).stream())
                .filter(level::isLoaded).flatMap(core -> FormationCenter.runnerAt(level, core).stream())
                .anyMatch(linked -> linked.isActive() && linked.effect() instanceof SpiritSourceEffect);
    }

    /** The formation used its own energy. */
    void onOwnEnergyUsed() {
        used = false;
    }

    void save(CompoundTag tag) {
        if (used) {
            tag.putBoolean(TAG_USED, true);
        }
    }

    void load(CompoundTag tag) {
        used = tag.getBoolean(TAG_USED);
    }
}
