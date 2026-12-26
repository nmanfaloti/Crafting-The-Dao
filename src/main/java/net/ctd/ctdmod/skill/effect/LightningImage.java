package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.alchemy.flame.Stuns;
import net.ctd.ctdmod.client.skill.LikenessKeeper;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.LightningImagePayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** An image that a player leaves behind: it does nothing but stand there, and stuns whoever strikes it. It bursts then, or goes away by itself. */
public final class LightningImage extends LivingEntity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(LightningImage.class, EntityDataSerializers.INT);
    /** How far its end is seen from, in blocks. */
    private static final double SEEN = 48;

    @Nullable
    private ServerPlayer caster;
    private int life;
    private int stun;
    /** All those of the same cast. */
    private List<LightningImage> together = List.of();
    /** The monsters that take it for its caster. */
    private final List<Mob> fooled = new ArrayList<>();

    public LightningImage(EntityType<? extends LightningImage> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setSilent(true);
    }

    static LightningImage leave(ServerPlayer caster, Vec3 at, LightningStep.Images images, List<LightningImage> together) {
        LightningImage image = new LightningImage(CTDEntities.LIGHTNING_IMAGE.get(), caster.level());
        image.caster = caster;
        image.life = images.life();
        image.stun = images.stun();
        image.together = together;
        image.entityData.set(OWNER, caster.getId());
        image.moveTo(at.x, at.y, at.z, caster.getYRot(), 0);
        image.yBodyRot = caster.getYRot();
        image.yHeadRot = caster.getYRot();
        caster.level().addFreshEntity(image);
        return image;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, 0);
    }

    /** The number of the player it looks like. */
    public int owner() {
        return entityData.get(OWNER);
    }

    @Override
    public void tick() {
        baseTick();
        if (level().isClientSide) {
            LikenessKeeper.stands(this);
        } else if (caster == null || caster.isRemoved() || caster.level() != level() || tickCount >= life) {
            end(null);
        }
    }

    // ------------------------------------------------------------------ the monsters

    /** The monsters around that wanted the caster now want the nearest image. */
    static void fool(ServerPlayer caster, List<LightningImage> images, float around) {
        for (Mob mob : caster.level().getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(around), mob -> wants(mob, caster))) {
            nearest(images, mob).ifPresent(image -> image.attract(mob));
        }
    }

    private static Optional<LightningImage> nearest(List<LightningImage> images, Mob mob) {
        return images.stream().filter(image -> !image.isRemoved()).min(Comparator.comparingDouble(mob::distanceToSqr));
    }

    private void attract(Mob mob) {
        fooled.add(mob);
        aim(mob, this);
    }

    private static boolean wants(Mob mob, LivingEntity target) {
        return mob.isAlive() && (mob.getTarget() == target || thinks(mob) && mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).filter(target::equals).isPresent());
    }

    private static boolean thinks(Mob mob) {
        return mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED);
    }

    private static void aim(Mob mob, LivingEntity target) {
        mob.setTarget(target);
        if (thinks(mob)) {
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
        }
    }

    // ------------------------------------------------------------------ its end

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) {
            return false;
        }
        Entity striker = source.getEntity();
        if (striker != null && (striker == caster || caster != null && caster.isAlliedTo(striker))) {
            return false;
        }
        end(striker instanceof LivingEntity living ? living : null);
        return true;
    }

    @Override
    public void kill() {
        end(null);
    }

    /** @param striker who made it burst, if someone did */
    private void end(@Nullable LivingEntity striker) {
        discard();
        CTDNetworking.sendNear((ServerLevel) level(), position(), SEEN,
                new LightningImagePayload(position(), striker == null ? LightningImagePayload.NOBODY : striker.getId(), stun));
        for (Mob mob : fooled) {
            if (wants(mob, this)) {
                nearest(together, mob).ifPresentOrElse(other -> other.attract(mob), () -> {
                    if (caster != null && caster.isAlive() && caster.level() == mob.level() && mob.canAttack(caster)) {
                        aim(mob, caster);
                    }
                });
            }
        }
        if (striker != null) {
            Stuns.stun(striker, stun);
        }
    }

    // ------------------------------------------------------------------ no more than an image

    /** The caster sees through their own. */
    @Override
    public boolean isPickable() {
        return super.isPickable() && !(level().isClientSide && LikenessKeeper.isOwn(this));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
