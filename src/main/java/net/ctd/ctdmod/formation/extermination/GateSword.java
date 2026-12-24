package net.ctd.ctdmod.formation.extermination;

import javax.annotation.Nullable;

import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * What an enemy hits to knock down the sword of a gate. It only gives the sword a place in the world: its state belongs
 * to the formation, which also draws it.
 */
public final class GateSword extends Entity {
    public static final float WIDTH = 1.1f;
    public static final float LENGTH = 3.6f;
    /** From the ground to its point. */
    public static final float HEIGHT = 3;

    /** On the server. */
    @Nullable
    private ActiveFormation formation;
    @Nullable
    private SwordGate gate;

    public GateSword(EntityType<? extends GateSword> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    GateSword(ServerLevel level, ActiveFormation formation, SwordGate gate, BlockPos place) {
        this(CTDEntities.GATE_SWORD.get(), level);
        this.formation = formation;
        this.gate = gate;
        setPos(place.getX() + 0.5, place.getY() + HEIGHT, place.getZ() + 0.5);
    }

    @Override
    public void tick() {
        // It never moves
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (formation == null || gate == null || !formation.isActive() || amount <= 0
                || !(source.getEntity() instanceof LivingEntity attacker)
                || !FormationFriends.isEnemy(formation, attacker)) {
            return false;
        }
        Extermination.damage(formation, gate, this, amount);
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // Its state is synced with the formation
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        // Never saved
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        // Never saved
    }
}
