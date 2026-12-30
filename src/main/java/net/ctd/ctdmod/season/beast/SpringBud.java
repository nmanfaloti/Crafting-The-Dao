package net.ctd.ctdmod.season.beast;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A lotus the Azure Dragon plants in a fight: it gives it its life back until someone cuts it. */
public class SpringBud extends Mob implements Enemy {
    private static final EntityDataAccessor<Integer> DRAGON = SynchedEntityData.defineId(SpringBud.class, EntityDataSerializers.INT);

    public SpringBud(EntityType<? extends SpringBud> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, DragonSettings.BUD_HEALTH).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DRAGON, 0);
    }

    void feed(AzureDragon dragon) {
        entityData.set(DRAGON, dragon.getId());
    }

    /** The number of who it feeds. */
    public int dragon() {
        return entityData.get(DRAGON);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > DragonSettings.BUD_LASTS) {
            discard();
        }
    }

    @Override
    public void travel(Vec3 input) {
        super.travel(Vec3.ZERO);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SPORE_BLOSSOM_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }
}
