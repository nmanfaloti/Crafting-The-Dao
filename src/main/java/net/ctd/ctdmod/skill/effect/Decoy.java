package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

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

/** What someone leaves where they stood, that monsters take for them. It does nothing but stand there; it ends as soon as it is struck, or by itself. */
public abstract class Decoy extends LivingEntity {
    @Nullable
    private ServerPlayer caster;
    private int life;
    /** All those of the same cast. */
    private List<? extends Decoy> together = List.of();
    /** The monsters that take it for its caster. */
    private final List<Mob> fooled = new ArrayList<>();

    protected Decoy(EntityType<? extends Decoy> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setSilent(true);
    }

    /** Puts it in the world, turned as its caster is. @param life in ticks */
    final void stand(ServerPlayer from, Vec3 at, int life, List<? extends Decoy> together) {
        caster = from;
        this.life = life;
        this.together = together;
        moveTo(at.x, at.y, at.z, from.getYRot(), 0);
        yBodyRot = from.getYRot();
        yHeadRot = from.getYRot();
        from.level().addFreshEntity(this);
    }

    /** The one it was made by; on the server only. */
    @Nullable
    final ServerPlayer caster() {
        return caster;
    }

    /** Whether it is still there after a blow. */
    protected boolean endures(DamageSource source, float amount) {
        return false;
    }

    /** At each tick of the clients. */
    protected void show() {
    }

    /** It is no more. @param striker who struck it, if someone did */
    protected abstract void vanish(@Nullable LivingEntity striker);

    @Override
    public void tick() {
        baseTick();
        if (level().isClientSide) {
            show();
        } else if (caster == null || caster.isRemoved() || caster.level() != level() || tickCount >= life) {
            end(null);
        }
    }

    // ------------------------------------------------------------------ the monsters

    /** The monsters around that wanted the caster now want the nearest image. */
    static void fool(ServerPlayer caster, List<? extends Decoy> images, float around) {
        for (Mob mob : caster.level().getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(around), mob -> wants(mob, caster))) {
            nearest(images, mob).ifPresent(image -> image.attract(mob));
        }
    }

    private static Optional<? extends Decoy> nearest(List<? extends Decoy> images, Mob mob) {
        return images.stream().filter(image -> !image.isRemoved()).min(Comparator.comparingDouble(mob::distanceToSqr));
    }

    /** Whether some monster takes it for its caster. */
    boolean fools() {
        return !fooled.isEmpty();
    }

    final void attract(Mob mob) {
        if (!fooled.contains(mob)) {
            fooled.add(mob);
        }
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
        if (!endures(source, amount)) {
            end(striker instanceof LivingEntity living ? living : null);
        }
        return true;
    }

    @Override
    public void kill() {
        end(null);
    }

    /** @param striker who made it burst, if someone did */
    private void end(@Nullable LivingEntity striker) {
        discard();
        for (Mob mob : fooled) {
            if (wants(mob, this)) {
                nearest(together, mob).ifPresentOrElse(other -> other.attract(mob), () -> {
                    if (caster != null && caster.isAlive() && caster.level() == mob.level() && mob.canAttack(caster)) {
                        aim(mob, caster);
                    }
                });
            }
        }
        vanish(striker);
    }

    // ------------------------------------------------------------------ no more than an image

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
