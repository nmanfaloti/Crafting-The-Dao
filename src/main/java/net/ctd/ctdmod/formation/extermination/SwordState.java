package net.ctd.ctdmod.formation.extermination;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.nbt.CompoundTag;

/**
 * The state of the sword of a gate, saved with the formation and also known on the client.
 *
 * @param damage   taken since it stands
 * @param fellAt   when it fell the last time
 * @param returnAt when it stands again after that
 */
public record SwordState(float damage, long fellAt, long returnAt) {
    private static final String TAG_DAMAGE = "Damage";
    private static final String TAG_FELL_AT = "FellAt";
    private static final String TAG_RETURN_AT = "ReturnAt";

    static SwordState of(ActiveFormation formation, SwordGate gate) {
        CompoundTag data = formation.effectData().getCompound(gate.tag());
        return new SwordState(data.getFloat(TAG_DAMAGE), data.getLong(TAG_FELL_AT), data.getLong(TAG_RETURN_AT));
    }

    void saveTo(ActiveFormation formation, SwordGate gate) {
        CompoundTag saved = new CompoundTag();
        saved.putFloat(TAG_DAMAGE, damage);
        saved.putLong(TAG_FELL_AT, fellAt);
        saved.putLong(TAG_RETURN_AT, returnAt);
        CompoundTag data = formation.effectData().copy();
        data.put(gate.tag(), saved);
        formation.setEffectData(data);
    }

    /** The same sword, standing again from this time. */
    SwordState standingAt(long time) {
        return new SwordState(0, fellAt, time);
    }

    public boolean isStanding(long time) {
        return time >= returnAt;
    }
}
