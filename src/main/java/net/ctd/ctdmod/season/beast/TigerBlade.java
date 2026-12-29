package net.ctd.ctdmod.season.beast;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** A great sword the White Tiger planted in the ground. The only thing that breaks its armour, if it leaps against it. */
public class TigerBlade extends Entity {
    private static final EntityDataAccessor<Boolean> LIT = SynchedEntityData.defineId(TigerBlade.class, EntityDataSerializers.BOOLEAN);

    public TigerBlade(EntityType<? extends TigerBlade> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LIT, false);
    }

    /** Whether it stands in the way of the tiger, which is about to leap. */
    public boolean isLit() {
        return entityData.get(LIT);
    }

    void light(boolean isLit) {
        entityData.set(LIT, isLit);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > TigerSettings.BLADE_LASTS) {
            discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
