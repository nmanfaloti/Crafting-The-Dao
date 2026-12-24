package net.ctd.ctdmod.formation;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.rune.ActiveRunes.Applied;
import net.ctd.ctdmod.formation.rune.effect.OutlastEffect;
import net.minecraft.nbt.CompoundTag;

/**
 * What keeps a formation with an {@link OutlastEffect} running for a while once it has no crystal left. Saved with the
 * formation. Turning it off by hand ends it.
 */
final class CrystalReserve {
    private static final String TAG_END = "ReserveEnd";
    private static final String TAG_READY_TIME = "ReserveReadyTime";

    private CrystalReserve() {
    }

    /** Whether the reserve gives the energy that is missing now. Starts it if it can. */
    static boolean covers(ActiveFormation formation) {
        CompoundTag saved = formation.effectData();
        long time = formation.level().getGameTime();
        if (saved.contains(TAG_END)) {
            // Without looking at the runes, which are not known yet when the world was just loaded
            return time < saved.getLong(TAG_END);
        }
        Applied<OutlastEffect> applied = formation.runes().effects(OutlastEffect.class).findFirst().orElse(null);
        if (applied == null || time < saved.getLong(TAG_READY_TIME)) {
            return false;
        }
        CompoundTag data = saved.copy();
        data.putLong(TAG_END, time + CTDMobEffects.ticks(
                applied.effect().seconds() * applied.strength() * formation.efficiency()));
        data.putLong(TAG_READY_TIME, time + CTDMobEffects.ticks(applied.effect().every()));
        formation.setEffectData(data);
        return true;
    }

    /**
     * The formation has a crystal again, or was turned off by hand: what is left of the reserve is lost. It starts
     * again when there is no crystal left, if enough time has passed.
     */
    static void end(ActiveFormation formation) {
        if (formation.effectData().contains(TAG_END)) {
            CompoundTag data = formation.effectData().copy();
            data.remove(TAG_END);
            formation.setEffectData(data);
        }
    }
}
