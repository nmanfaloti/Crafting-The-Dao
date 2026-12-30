package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.List;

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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** An image that a player leaves behind: it does nothing but stand there, and stuns whoever strikes it. It bursts then, or goes away by itself. */
public final class LightningImage extends Decoy {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(LightningImage.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHADOW = SynchedEntityData.defineId(LightningImage.class, EntityDataSerializers.BOOLEAN);
    /** How far its end is seen from, in blocks. */
    private static final double SEEN = 48;
    /** Ticks between two times a double draws the monsters. */
    private static final int AGAIN = 10;

    private int stun;
    /** What it is when it is no lightning, and what it can still take then, in half hearts. */
    @Nullable
    private ShadowClone shadow;
    private float strength;

    public LightningImage(EntityType<? extends LightningImage> type, Level level) {
        super(type, level);
    }

    static LightningImage leave(ServerPlayer caster, Vec3 at, LightningStep.Images images, List<LightningImage> together) {
        LightningImage image = new LightningImage(CTDEntities.LIGHTNING_IMAGE.get(), caster.level());
        image.stun = images.stun();
        image.entityData.set(OWNER, caster.getId());
        image.stand(caster, at, images.life(), together);
        return image;
    }

    /** A double that stays longer, takes some blows and never stops drawing the monsters. */
    static LightningImage stand(ServerPlayer caster, ShadowClone shadow, int rank) {
        List<LightningImage> alone = new ArrayList<>();
        LightningImage clone = leave(caster, caster.position(), new LightningStep.Images(shadow.lasts(rank), 0, shadow.draws(), 1), alone);
        alone.add(clone);
        clone.shadow = shadow;
        clone.entityData.set(SHADOW, true);
        clone.strength = shadow.strength();
        fool(caster, alone, shadow.draws());
        return clone;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, 0);
        builder.define(SHADOW, false);
    }

    /** The number of the player it looks like. */
    public int owner() {
        return entityData.get(OWNER);
    }

    /** Whether it is a double of the clone, and no lightning. */
    public boolean isShadow() {
        return entityData.get(SHADOW);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !isRemoved() && shadow != null && tickCount % AGAIN == 0) {
            fool(caster(), List.of(this), shadow.draws());
        }
    }

    @Override
    protected boolean endures(DamageSource source, float amount) {
        strength -= amount;
        if (shadow == null || strength <= 0) {
            return false;
        }
        // it makes no noise by itself
        level().playSound(null, blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1, 1);
        level().broadcastDamageEvent(this, source);
        return true;
    }

    @Override
    protected void show() {
        LikenessKeeper.stands(this);
    }

    @Override
    protected void vanish(@Nullable LivingEntity striker) {
        if (shadow == null) {
            CTDNetworking.sendNear((ServerLevel) level(), position(), SEEN,
                    new LightningImagePayload(position(), striker == null ? LightningImagePayload.NOBODY : striker.getId(), stun));
        } else if (caster() != null && caster().level() == level()) {
            shadow.burst(caster(), this);
        }
        if (striker != null) {
            Stuns.stun(striker, stun);
        }
    }

    /** The caster sees through their own. */
    @Override
    public boolean isPickable() {
        return super.isPickable() && !(level().isClientSide && LikenessKeeper.isOwn(this));
    }
}
