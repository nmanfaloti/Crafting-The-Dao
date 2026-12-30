package net.ctd.ctdmod.season.beast;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.EventHooks;

/**
 * The Vermilion Bird, the beast of summer. Red flowers grow under it, fields ripen and dead fires burn again. Beaten once, it falls as
 * an egg, and is born again if nobody breaks it: see {@link BirdFight}.
 */
public class VermilionBird extends DivineBeast {
    private static final EntityDataAccessor<Boolean> EGG = SynchedEntityData.defineId(VermilionBird.class, EntityDataSerializers.BOOLEAN);
    private static final Block[] FLOWERS = {Blocks.POPPY, Blocks.RED_TULIP, Blocks.ORANGE_TULIP, Blocks.TORCHFLOWER, Blocks.DANDELION};
    private static final int ORANGE = 0xFF9A3C;
    private static final int FIELD = 5;
    /** Along its wings, from its middle. */
    private static final double[] PARTS = {-9, -4.5, 4.5, 9};

    private final BeastPart[] parts = new BeastPart[PARTS.length];

    public VermilionBird(EntityType<? extends VermilionBird> type, Level level) {
        super(type, level);
        for (int i = 0; i < PARTS.length; i++) {
            parts[i] = new BeastPart(this, 4, 1.8f);
        }
        setId(ENTITY_COUNTER.getAndAdd(PARTS.length + 1) + 1);           // its parts have the numbers that follow, on both sides
    }

    @Override
    public DivineKind kind() {
        return DivineKind.VERMILION_BIRD;
    }

    @Override
    protected BeastFight newFight() {
        return new BirdFight(this);
    }

    @Override
    protected void bless(ServerPlayer giver) {
        giver.addEffect(new MobEffectInstance(CTDMobEffects.VERMILION_BLESSING, BeastSettings.BLESSING_TICKS, 0, false, false, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(EGG, false);
    }

    public boolean isEgg() {
        return entityData.get(EGG);
    }

    void egg(boolean isEgg) {
        entityData.set(EGG, isEgg);
    }

    /** Straight down to the ground. */
    void fall() {
        double ground = ground(getX(), getZ());
        setPos(getX(), Math.max(ground, getY() - 0.9), getZ());
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; parts != null && i < parts.length; i++) {
            if (parts[i] != null) {
                parts[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 aside = Vec3.directionFromRotation(0, getYRot() + 90);
        for (int i = 0; i < parts.length; i++) {
            parts[i].place(head().add(aside.scale(isEgg() ? 0 : PARTS[i])));
        }
    }

    @Override
    public void passes() {
        if (!EventHooks.canEntityGrief(level(), this)) {
            return;
        }
        for (BlockPos column : BlockPos.betweenClosed(blockPosition().offset(-FIELD, 0, -FIELD), blockPosition().offset(FIELD, 0, FIELD))) {
            BlockPos at = level().hasChunkAt(column) ? level().getHeightmapPos(Heightmap.Types.WORLD_SURFACE, column).below() : column;
            BlockState state = level().getBlockState(at);
            if (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state) && random.nextInt(3) == 0) {
                level().setBlock(at, crop.getStateForAge(crop.getMaxAge()), Block.UPDATE_CLIENTS);
            } else if (CampfireBlock.canLight(state)) {
                level().setBlockAndUpdate(at, state.setValue(CampfireBlock.LIT, true));
            }
        }
        sow(FLOWERS, ORANGE);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(14);
    }

    @Override
    protected double bowsAt() {
        return BirdSettings.BOWS_AT;
    }

    @Override
    protected SoundEvent cry() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isEgg() ? SoundEvents.DEEPSLATE_HIT : SoundEvents.PHANTOM_HURT;
    }

    @Override
    public float getVoicePitch() {
        return 0.45f + 0.1f * random.nextFloat();
    }
}
