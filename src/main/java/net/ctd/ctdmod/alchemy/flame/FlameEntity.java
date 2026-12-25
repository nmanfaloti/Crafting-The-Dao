package net.ctd.ctdmod.alchemy.flame;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Part of an attack that lives in the world for a while. It dies with its owner, and is never saved. */
public abstract class FlameEntity extends Projectile {
    private static final EntityDataAccessor<String> FLAME = SynchedEntityData.defineId(FlameEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> POWER = SynchedEntityData.defineId(FlameEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(FlameEntity.class, EntityDataSerializers.FLOAT);

    /** Age at the last blow each target took from it. */
    private final Map<Integer, Integer> struck = new HashMap<>();

    protected FlameEntity(EntityType<? extends FlameEntity> type, Level level) {
        super(type, level);
    }

    protected void ignite(ServerPlayer owner, Holder.Reference<AlchemyFlame> flame, float power) {
        setOwner(owner);
        entityData.set(FLAME, flame.key().location().toString());
        entityData.set(POWER, power);
        entityData.set(SIZE, FlameAttack.size(power, FlameMastery.growth(owner, flame.value())));
    }

    public Optional<Holder.Reference<AlchemyFlame>> flame() {
        ResourceLocation id = ResourceLocation.tryParse(entityData.get(FLAME));
        return id == null ? Optional.empty() : registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).getHolder(id);
    }

    /** Share of the flame's full power, 0 to 1. */
    public float power() {
        return entityData.get(POWER);
    }

    /** Size of the attack compared to the one its JSON gives; it follows the power of the flame and the realm of its owner. */
    public float size() {
        return entityData.get(SIZE);
    }

    /** The attack it is part of, if it is of this kind. */
    public <T> Optional<T> attack(Class<T> kind) {
        return flame().flatMap(flame -> flame.value().carried()).flatMap(AlchemyFlame.Carried::attack)
                .filter(kind::isInstance).map(kind::cast);
    }

    /** Whether the target took no blow from it in the last ticks. */
    boolean spared(LivingEntity target, int ticks) {
        Integer last = struck.get(target.getId());
        return last == null || tickCount - last >= ticks;
    }

    void strike(LivingEntity target, FlameHit hit, Vec3 from) {
        struck.put(target.getId(), tickCount);
        hit.strike(this, target, from);
    }

    boolean hasStruck(LivingEntity target) {
        return struck.containsKey(target.getId());
    }

    /** As {@link #strike}, but the blow does not push the target as any other would. */
    void strikeInPlace(LivingEntity target, FlameHit hit, Vec3 from) {
        Vec3 motion = target.getDeltaMovement();
        boolean marked = target.hurtMarked;
        strike(target, hit, from);
        target.setDeltaMovement(motion);
        target.hurtMarked = marked;                            // what the client of a player does with its own motion is left alone
    }

    /** Holds the target where it is; what throws it still moves it. */
    void hold(LivingEntity target, Holder<MobEffect> grip) {
        if (target.getType().is(CTDMobEffects.IGNORES_SPEED)) {
            drag(target, Vec3.ZERO);
        } else {
            Grip.hold(target, grip);
        }
    }

    /** Share of its strength that something that moves the target keeps. */
    static double yielding(LivingEntity target) {
        return Math.max(0, 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
    }

    /** Drags the target with a flame that moves, at this speed in blocks per tick. Heavy ones resist. */
    void drag(LivingEntity target, Vec3 way) {
        // the server does not know how fast a player falls
        pull(target, new Vec3(way.x, target instanceof Player ? -target.getGravity() : target.getDeltaMovement().y, way.z));
    }

    /** As {@link #drag}, upwards and downwards too. */
    void pull(LivingEntity target, Vec3 way) {
        Vec3 motion = target.getDeltaMovement().lerp(way, yielding(target));
        if (target instanceof ServerPlayer player && player.connection != null) {
            // at once: until the game sends it, the server slows it down as if the player had already moved
            player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), motion));
            player.hurtMarked = false;
        } else {
            target.setDeltaMovement(motion);
            target.hurtMarked = true;
        }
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
        builder.define(SIZE, 1f);
    }
}
