package net.ctd.ctdmod.formation.source;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.nbt.CompoundTag;

/**
 * What a {@link SpiritSource} saves with its formation. Also known on the client.
 *
 * @param reserve in ticks of use of a normal formation
 * @param rate    how many normal formations it can feed all the time now
 * @param blocked whether a stronger one collects in its place
 */
record CollectedQi(float reserve, float rate, boolean blocked) {
    private static final String TAG_RESERVE = "CollectedQi";
    private static final String TAG_RATE = "CollectionRate";
    private static final String TAG_BLOCKED = "CollectionBlocked";

    static CollectedQi of(ActiveFormation formation) {
        CompoundTag data = formation.effectData();
        return new CollectedQi(data.getFloat(TAG_RESERVE), data.getFloat(TAG_RATE), data.getBoolean(TAG_BLOCKED));
    }

    void saveTo(ActiveFormation formation) {
        CompoundTag data = formation.effectData().copy();
        data.putFloat(TAG_RESERVE, reserve);
        data.putFloat(TAG_RATE, rate);
        data.putBoolean(TAG_BLOCKED, blocked);
        formation.setEffectData(data);
    }
}
