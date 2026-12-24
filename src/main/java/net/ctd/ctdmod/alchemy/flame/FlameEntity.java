package net.ctd.ctdmod.alchemy.flame;

import java.util.Optional;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;

/** Part of an attack that lives in the world for a while. It dies with its owner, and is never saved. */
public abstract class FlameEntity extends Projectile {
    private static final EntityDataAccessor<String> FLAME = SynchedEntityData.defineId(FlameEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> POWER = SynchedEntityData.defineId(FlameEntity.class, EntityDataSerializers.FLOAT);

    protected FlameEntity(EntityType<? extends FlameEntity> type, Level level) {
        super(type, level);
    }

    protected void ignite(ServerPlayer owner, Holder.Reference<AlchemyFlame> flame, float power) {
        setOwner(owner);
        entityData.set(FLAME, flame.key().location().toString());
        entityData.set(POWER, power);
    }

    public Optional<Holder.Reference<AlchemyFlame>> flame() {
        ResourceLocation id = ResourceLocation.tryParse(entityData.get(FLAME));
        return id == null ? Optional.empty() : registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).getHolder(id);
    }

    /** Share of the flame's full power, 0 to 1. */
    public float power() {
        return entityData.get(POWER);
    }

    /** The attack it is part of, if it is of this kind. */
    public <T> Optional<T> attack(Class<T> kind) {
        return flame().flatMap(flame -> flame.value().carried()).flatMap(AlchemyFlame.Carried::attack)
                .filter(kind::isInstance).map(kind::cast);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && (!(getOwner() instanceof ServerPlayer owner) || !owner.isAlive()
                || owner.level() != level || !act(level, owner))) {
            discard();
        }
    }

    /** @return whether it goes on burning */
    protected abstract boolean act(ServerLevel level, ServerPlayer owner);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FLAME, "");
        builder.define(POWER, 1f);
    }
}
