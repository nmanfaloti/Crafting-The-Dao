package net.ctd.ctdmod.skill.effect;

import java.util.List;

import org.joml.Vector3f;
import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.core.definition.CTDEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** The skin that someone left standing in their place. It falls to dust. */
public final class EmptySkin extends Decoy {
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(EmptySkin.class, EntityDataSerializers.INT);
    public static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.78f, 0.68f, 0.5f), 0.8f);
    private static final int SPECKS = 60;
    /** Ticks it takes to fall to dust, and the specks of each of them. */
    private static final float CRUMBLES = 13;
    private static final int FALLING = 5;

    public EmptySkin(EntityType<? extends EmptySkin> type, Level level) {
        super(type, level);
    }

    /** Where they stand, as they are turned. */
    static EmptySkin leave(ServerPlayer caster, int life) {
        EmptySkin skin = new EmptySkin(CTDEntities.EMPTY_SKIN.get(), caster.level());
        skin.entityData.set(LIFE, life);
        skin.stand(caster, caster.position(), life, List.of(skin));
        return skin;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LIFE, 1);
    }

    /** Ticks it has in all. */
    public int life() {
        return entityData.get(LIFE);
    }

    /** How much of it is dust already, 0 to 1. */
    public float dust(float partialTick) {
        return Mth.clamp((tickCount + partialTick - life() + CRUMBLES) / CRUMBLES, 0, 1);
    }

    /** What comes off it, where it is crumbling. */
    @Override
    protected void show() {
        float dust = dust(0);
        for (int i = 0; dust > 0 && i < FALLING; i++) {
            level().addParticle(DUST, getRandomX(0.6), getY() + getBbHeight() * (1.05 - dust), getRandomZ(0.6), 0, 0, 0);
        }
    }

    /** By itself, it was already dust. */
    @Override
    protected void vanish(@Nullable LivingEntity striker) {
        ServerLevel level = (ServerLevel) level();
        if (striker != null) {
            level.sendParticles(DUST, getX(), getY() + 0.9, getZ(), SPECKS, 0.2, 0.45, 0.2, 0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SAND_BREAK, getSoundSource(), 0.6f, 1.4f);
    }
}
