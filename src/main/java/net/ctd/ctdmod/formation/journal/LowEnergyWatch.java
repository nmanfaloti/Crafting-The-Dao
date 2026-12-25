package net.ctd.ctdmod.formation.journal;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.OwnerAlert;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;

/** Tells the owner of a formation when its energy is almost used up, once until it gets some more. */
public final class LowEnergyWatch {
    private static final String TAG = "ToldLowEnergy";
    public static final int LOW_MINUTES = 5;
    /** With more than this it counts as fed again, so that a change of runes does not tell twice. */
    private static final int FED_MINUTES = 6;

    private boolean told;

    /** When the formation starts: its owner just saw how much energy there is. */
    public void start(float ticksLeft) {
        told = isUnder(LOW_MINUTES, ticksLeft);
    }

    /** @param ticksLeft how long the formation can still run with its own energy */
    public void check(ActiveFormation formation, float ticksLeft) {
        if (!isUnder(FED_MINUTES, ticksLeft)) {
            told = false;
        } else if (!told && isUnder(LOW_MINUTES, ticksLeft)) {
            told = true;
            OwnerAlert.tellEvent(formation, FormationEventKind.LOW_ENERGY, String.valueOf(LOW_MINUTES));
        }
    }

    private static boolean isUnder(int minutes, float ticks) {
        return ticks < minutes * SharedConstants.TICKS_PER_MINUTE;
    }

    public void save(CompoundTag tag) {
        tag.putBoolean(TAG, told);
    }

    public void load(CompoundTag tag) {
        told = tag.getBoolean(TAG);
    }
}
