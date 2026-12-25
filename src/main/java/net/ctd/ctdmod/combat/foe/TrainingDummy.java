package net.ctd.ctdmod.combat.foe;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.DummyScreen;
import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The body of straw that stands on a {@link TrainingDummyBlock}: it strikes, hardly hurts and never kills, and shows what it receives. */
public final class TrainingDummy extends Mob implements CombatFoe {
    private static final EntityDataAccessor<Float> LAST_DAMAGE = SynchedEntityData.defineId(TrainingDummy.class, EntityDataSerializers.FLOAT);
    /** So much that no single blow empties it. */
    private static final double HEALTH = 1024;
    /** From how far it looks at someone, and strikes them, in blocks. */
    private static final double SEES = 10;
    private static final double STRIKES = 3.4;
    /** Ticks a blow is held for, when it is announced and when it is not. */
    private static final int ANNOUNCED = 12;
    private static final int PLAIN = 3;
    /** Ticks after which it forgets the damage it shows. */
    private static final int SHOWN = 60;
    private static final int CHECK = 20;
    /** Half a heart, whatever is worn and even in a peaceful world. */
    private static final ResourceKey<DamageType> TRAINING = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "training"));
    private static final float HURTS = 1;

    private int pause;
    private int next;
    private int calm;

    public TrainingDummy(EntityType<? extends TrainingDummy> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WOODEN_SWORD));
        setPersistenceRequired();
    }

    static TrainingDummy on(Level level, BlockPos pos) {
        TrainingDummy dummy = new TrainingDummy(CTDEntities.TRAINING_DUMMY.get(), level);
        dummy.moveTo(pos.getX() + 0.5, pos.getY() + TrainingDummyBlock.HEIGHT / 16.0, pos.getZ() + 0.5, 0, 0);
        return dummy;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LAST_DAMAGE, 0f);
    }

    /** What the last blow did, or 0 when it was long ago. */
    public float lastDamage() {
        return entityData.get(LAST_DAMAGE);
    }

    @Nullable
    private TrainingDummyBlockEntity base() {
        return level().getBlockEntity(blockPosition()) instanceof TrainingDummyBlockEntity base ? base : null;
    }

    // ------------------------------------------------------------------ what it does

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        TrainingDummyBlockEntity base = base();
        if (base == null && tickCount % CHECK == 0) {
            discard();
            return;
        }
        if (++calm == SHOWN) {
            entityData.set(LAST_DAMAGE, 0f);
        }
        Fighter fighter = Fighter.of(this);
        Player opponent = level().getNearestPlayer(this, SEES);
        if (opponent != null && !(fighter.action() instanceof StrikeAction)) {
            face(opponent.position());
        }
        if (base != null && opponent != null && fighter.action() == null && fighter.isFree() && --pause <= 0 && distanceTo(opponent) < STRIKES && base.isAwake()) {
            strike(fighter, base.blows().signal(random));
            pause = base.rhythm().pause();
        }
        fighter.tick(true);
        CombatSync.send(fighter);
    }

    private void face(Vec3 at) {
        float yaw = (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.approachDegrees(getYRot(), yaw, 12));
        setYHeadRot(getYRot());
        setYBodyRot(getYRot());
    }

    /** The blows of its style, one after the other; those that are announced are held, for the opponent to read them. */
    private void strike(Fighter fighter, Signal signal) {
        CombatStyle rules = fighter.rules();
        if (rules == null) {
            return;
        }
        StrikeProfile blow = signal == Signal.GOLD ? rules.heavy() : rules.strikes().get(next++ % rules.strikes().size());
        int wait = signal == Signal.PLAIN ? PLAIN : ANNOUNCED;
        fighter.begin(new StrikeAction(blow, signal, (who, held) -> held < wait, 1, 0));
    }

    @Override
    public boolean threatens(LivingEntity target) {
        return target instanceof Player player && !player.isSpectator();
    }

    /** Takes half a heart; who has no more left, or cannot be hurt, only feels it: their posture suffers all the same. */
    @Override
    public void hit(LivingEntity target, StrikeAction blow) {
        DamageSource source = damageSources().source(TRAINING, this);
        if (target.getHealth() > HURTS && !(target instanceof Player player && player.getAbilities().invulnerable)) {
            Blows.wound(Fighter.of(this), blow, target, source, HURTS);
            return;
        }
        Fighter defender = Fighter.of(target);
        if (defender != null && Defence.receive(defender, Incoming.of(this, blow)) == Defence.Outcome.RECEIVED) {
            level().broadcastDamageEvent(target, source);
            level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_WEAK, getSoundSource(), 1, 0.8f);
        }
    }

    // ------------------------------------------------------------------ what it receives

    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        boolean hurt = super.hurt(source, amount);
        if (!level().isClientSide && hurt && before > getHealth()) {
            entityData.set(LAST_DAMAGE, before - getHealth());
            calm = 0;
            setHealth(getMaxHealth());
        }
        return hurt;
    }

    /** It only goes with its block. */
    @Override
    public void setHealth(float health) {
        super.setHealth(Math.max(1, health));
    }

    @Override
    public void kill() {
        discard();
    }

    /** With a weapon, the right button guards: the settings are for the other hands, or for someone who sneaks. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || TrainingDummyBlock.isArmed(player) && !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide) {
            DummyScreen.open(blockPosition());
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void travel(Vec3 way) {
        // it stays where it is, but the steps that a blow gives to its legs have to die out
        calculateEntityAnimation(false);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GRASS_BREAK;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }
}
