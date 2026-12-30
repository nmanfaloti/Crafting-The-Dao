package net.ctd.ctdmod.season.seal;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.FlameTargets;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.season.beast.BeastArtPayload;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** The spirit of a divine beast, for the time of one art. The world never saves it, and it goes with who called it. */
public class SealSpirit extends Entity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(SealSpirit.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CALLER = SynchedEntityData.defineId(SealSpirit.class, EntityDataSerializers.INT);
    private static final int GLIDES = 3;

    private final Set<Integer> struck = new HashSet<>();
    private Vec3 way = Vec3.ZERO;
    /** On a client: where it goes, in so many ticks. */
    private Vec3 seenAt = Vec3.ZERO;
    private int glides;

    public SealSpirit(EntityType<? extends SealSpirit> type, Level level) {
        super(type, level);
        blocksBuilding = false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(CALLER, 0);
    }

    public DivineKind kind() {
        return DivineKind.values()[Math.floorMod(entityData.get(KIND), DivineKind.values().length)];
    }

    /** Null when they are gone, or too far to be known. */
    public Player caller() {
        return level().getEntity(entityData.get(CALLER)) instanceof Player player ? player : null;
    }

    static SealSpirit call(ServerPlayer caller, DivineKind kind) {
        ServerLevel level = caller.serverLevel();
        SealSpirit spirit = new SealSpirit(CTDDivineBeasts.SEAL_SPIRIT.get(), level);
        spirit.entityData.set(KIND, kind.ordinal());
        spirit.entityData.set(CALLER, caller.getId());
        spirit.way = Vec3.directionFromRotation(0, caller.getYRot());
        spirit.setPos(caller.position());
        spirit.setYRot(caller.getYRot());
        spirit.setOldPosAndRot();
        level.addFreshEntity(spirit);
        if (kind == DivineKind.VERMILION_BIRD) {
            caller.startRiding(spirit, true);
            spirit.setDeltaMovement(0, SealSettings.BIRD_SPEED, 0);
        }
        spirit.playSound(cry(kind), 2, 1.3f);
        return spirit;
    }

    static SoundEvent cry(DivineKind kind) {
        return switch (kind) {
            case AZURE_DRAGON -> SoundEvents.ENDER_DRAGON_GROWL;
            case VERMILION_BIRD -> SoundEvents.PHANTOM_SWOOP;
            case WHITE_TIGER -> SoundEvents.RAVAGER_ROAR;
            case BLACK_TORTOISE -> SoundEvents.ELDER_GUARDIAN_CURSE;
        };
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.PLAYERS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (glides > 0) {
                setPos(position().lerp(seenAt, 1.0 / glides--));
            }
            return;
        }
        if (!(caller() instanceof ServerPlayer caller) || !caller.isAlive() || tickCount > SealSettings.lasts(kind()) || !act(level, caller)) {
            goAway();
        }
    }

    private void goAway() {
        if (kind() == DivineKind.VERMILION_BIRD && caller() != null) {
            caller().addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SealSettings.LANDS_SOFTLY, 0, false, false, true));
        }
        ejectPassengers();
        discard();
    }

    /** @return whether it stays */
    private boolean act(ServerLevel level, ServerPlayer caller) {
        return switch (kind()) {
            case AZURE_DRAGON -> grow(level, caller);
            case VERMILION_BIRD -> fly(level, caller);
            case WHITE_TIGER -> charge(level, caller);
            case BLACK_TORTOISE -> guard(level, caller);
        };
    }

    // WHO IS WHO

    /** Its foes are those of who called it; another player is one only once they have fought. */
    static boolean isFoe(Player caller, LivingEntity other) {
        return FlameTargets.isFoe(caller, other) && (!(other instanceof Player) || caller.getLastHurtByMob() == other || caller.getLastHurtMob() == other);
    }

    static boolean isFriend(Player caller, LivingEntity other) {
        return other == caller || caller.isAlliedTo(other) || other instanceof Player && !isFoe(caller, other)
                || other instanceof OwnableEntity pet && caller.getUUID().equals(pet.getOwnerUUID());
    }

    private List<LivingEntity> foes(ServerLevel level, Player caller, AABB box) {
        return level.getEntitiesOfClass(LivingEntity.class, box, other -> isFoe(caller, other));
    }

    private boolean isWithin(Entity other, double radius) {
        return other.position().distanceToSqr(position()) <= radius * radius;
    }

    // THE DRAGON: it heals, holds and makes grow

    private boolean grow(ServerLevel level, ServerPlayer caller) {
        double radius = SealSettings.DRAGON_RADIUS;
        AABB zone = AABB.ofSize(position(), 2 * radius, 2 * radius, 2 * radius);
        if (tickCount % SealSettings.HEALS_EVERY == 0) {
            for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, zone, LivingEntity::isAlive)) {
                if (!isWithin(body, radius)) {
                    continue;
                }
                if (isFriend(caller, body)) {
                    if (body.getHealth() < body.getMaxHealth()) {
                        body.heal(SealSettings.HEALS);
                        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, body.getX(), body.getY() + 1, body.getZ(), 5, 0.4, 0.5, 0.4, 0);
                    }
                } else if (isFoe(caller, body)) {
                    body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SealSettings.ROOTS, 6, false, true), caller);
                    level.sendParticles(ParticleTypes.CHERRY_LEAVES, body.getX(), body.getY() + 0.3, body.getZ(), 6, 0.4, 0.2, 0.4, 0);
                }
            }
        }
        if (tickCount % SealSettings.GROWS_EVERY == 0) {
            int wide = (int) radius;
            for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-wide, -SealSettings.GROWS_HIGH, -wide), blockPosition().offset(wide, SealSettings.GROWS_HIGH, wide))) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof BushBlock && state.isRandomlyTicking()) {
                    state.randomTick(level, pos.immutable(), level.random);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.3, 0.2, 0.3, 0);
                }
            }
        }
        return true;
    }

    // THE BIRD: it carries who called it, and burns what is under it

    private boolean fly(ServerLevel level, ServerPlayer caller) {
        if (caller.getVehicle() != this) {
            return false;
        }
        Vec3 wanted = caller.getLookAngle().scale(SealSettings.BIRD_SPEED);
        setDeltaMovement(getDeltaMovement().lerp(wanted, SealSettings.BIRD_TURNS));
        move(MoverType.SELF, getDeltaMovement());
        setYRot(caller.getYRot());
        setXRot(caller.getXRot());
        if (tickCount % SealSettings.BIRD_BURNS_EVERY == 0) {
            AABB under = new AABB(getX() - SealSettings.BIRD_WIDE, getY() - SealSettings.BIRD_DEEP, getZ() - SealSettings.BIRD_WIDE, getX() + SealSettings.BIRD_WIDE, getY() + 1, getZ() + SealSettings.BIRD_WIDE);
            for (LivingEntity foe : foes(level, caller, under)) {
                if (foe.hasLineOfSight(this) && foe.hurt(damageSources().indirectMagic(this, caller), SealSettings.BIRD_DAMAGE)) {
                    foe.igniteForSeconds(SealSettings.BIRD_BURNS);
                }
            }
            playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.2f, 1.4f);
        }
        return true;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && kind() == DivineKind.VERMILION_BIRD;
    }

    // THE TIGER: it runs straight ahead

    private boolean charge(ServerLevel level, ServerPlayer caller) {
        Vec3 before = position();
        move(MoverType.SELF, way.scale(SealSettings.TIGER_SPEED).add(0, onGround() ? -0.1 : -0.6, 0));
        float damage = Math.max(SealSettings.TIGER_DAMAGE, SealSettings.TIGER_STRIKES * (float) caller.getAttributeValue(Attributes.ATTACK_DAMAGE));
        for (LivingEntity foe : foes(level, caller, getBoundingBox().inflate(SealSettings.TIGER_RADIUS, 1, SealSettings.TIGER_RADIUS))) {
            if (foe.distanceToSqr(this) <= Mth.square(SealSettings.TIGER_RADIUS + foe.getBbWidth() / 2) && struck.add(foe.getId())) {
                foe.hurt(damageSources().indirectMagic(this, caller), damage);
                foe.knockback(1.2, -way.x, -way.z);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, foe.getX(), foe.getY(0.5), foe.getZ(), 2, 0.4, 0.4, 0.4, 0);
            }
        }
        if (tickCount % SealSettings.BLADES_EVERY == 0) {
            CTDNetworking.sendNear(level, position(), 64, new BeastArtPayload(DivineKind.WHITE_TIGER, BeastArtPayload.Art.BLADE, getId(), position(), position(), 0, 10));
        }
        return position().subtract(before).horizontalDistance() > 0.3 * SealSettings.TIGER_SPEED;
    }

    // THE TORTOISE: a dome that nothing hostile goes through

    private boolean guard(ServerLevel level, ServerPlayer caller) {
        AABB zone = AABB.ofSize(position(), 2 * SealSettings.DOME, 2 * SealSettings.DOME, 2 * SealSettings.DOME);
        for (LivingEntity foe : foes(level, caller, zone)) {
            if (isWithin(foe, SealSettings.DOME)) {
                Vec3 out = foe.position().subtract(position()).multiply(1, 0, 1);
                out = out.lengthSqr() < 0.01 ? way : out.normalize();
                double yields = 1 - Math.min(1, foe.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                foe.push(out.x * SealSettings.PUSHES * yields, 0.05 * yields, out.z * SealSettings.PUSHES * yields);
                foe.hurtMarked = true;
            }
        }
        for (Projectile thrown : level.getEntitiesOfClass(Projectile.class, zone, thrown -> isWithin(thrown, SealSettings.DOME))) {
            if (thrown.getDeltaMovement().lengthSqr() > 0.01 && (thrown.getOwner() instanceof LivingEntity shooter ? !isFriend(caller, shooter) : thrown.getOwner() == null)) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, thrown.getX(), thrown.getY(), thrown.getZ(), 12, 0.1, 0.1, 0.1, 0.1);
                level.playSound(null, thrown.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1, 0.8f);
                thrown.discard();
            }
        }
        return true;
    }

    /** What still comes to its friends is weaker. */
    @EventBusSubscriber(modid = CTDMod.MODID)
    static final class Dome {
        private Dome() {
        }

        @SubscribeEvent
        static void onHurt(LivingIncomingDamageEvent event) {
            LivingEntity body = event.getEntity();
            if (body.level().isClientSide() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
            boolean isGuarded = body.level().getEntitiesOfClass(SealSpirit.class, body.getBoundingBox().inflate(SealSettings.DOME)).stream().anyMatch(spirit ->
                    spirit.kind() == DivineKind.BLACK_TORTOISE && spirit.isWithin(body, SealSettings.DOME) && spirit.caller() != null && isFriend(spirit.caller(), body));
            if (isGuarded) {
                event.setAmount(event.getAmount() * SealSettings.THROUGH);
            }
        }
    }

    // A SPIRIT

    @Override
    public float maxUpStep() {
        return 1.1f;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        seenAt = new Vec3(x, y, z);
        glides = GLIDES;
        setRot(yaw, pitch);
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
