package net.ctd.ctdmod.season.beast;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.EventHooks;

/**
 * The White Tiger, the beast of autumn. It comes down from the sky but goes on the ground, where pumpkins and berries ripen. Blows
 * hardly go through its armour, which only its own blades can break: see {@link TigerFight}.
 */
public class WhiteTiger extends DivineBeast {
    /** What its body does, besides walking. */
    public enum Act {
        NONE, CROUCHES, LEAPS, STRIKES, LIES, ROARS
    }

    private static final EntityDataAccessor<Boolean> ARMOURED = SynchedEntityData.defineId(WhiteTiger.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(WhiteTiger.class, EntityDataSerializers.INT);
    private static final Block[] FLOWERS = {Blocks.WHITE_TULIP, Blocks.OXEYE_DAISY, Blocks.DANDELION, Blocks.ORANGE_TULIP};
    private static final int GOLD = 0xFFD98A;
    private static final int FIELD = 5;
    /** Along its body, from its middle: its head, its shoulders and its hips. */
    private static final double[] PARTS = {5.4, 2.6, -2.8};
    private static final int TALLEST_TREE = 40;

    private final BeastPart[] parts = new BeastPart[PARTS.length];

    public WhiteTiger(EntityType<? extends WhiteTiger> type, Level level) {
        super(type, level);
        for (int i = 0; i < PARTS.length; i++) {
            parts[i] = new BeastPart(this, 2.8f, i == 0 ? 2.6f : 5);
        }
        setId(ENTITY_COUNTER.getAndAdd(PARTS.length + 1) + 1);           // its parts have the numbers that follow, on both sides
    }

    @Override
    public DivineKind kind() {
        return DivineKind.WHITE_TIGER;
    }

    @Override
    protected BeastFight newFight() {
        return new TigerFight(this);
    }

    @Override
    protected void bless(ServerPlayer giver) {
        giver.addEffect(new MobEffectInstance(CTDMobEffects.WHITE_BLESSING, BeastSettings.BLESSING_TICKS, 0, false, false, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ARMOURED, true);
        builder.define(ACT, Act.NONE.ordinal());
    }

    public boolean isArmoured() {
        return entityData.get(ARMOURED);
    }

    void arm(boolean isArmoured) {
        entityData.set(ARMOURED, isArmoured);
    }

    public Act act() {
        return Act.values()[Math.floorMod(entityData.get(ACT), Act.values().length)];
    }

    void act(Act act) {
        entityData.set(ACT, act.ordinal());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean isStopped = isArmoured() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        boolean hurt = super.hurt(source, isStopped ? amount * TigerSettings.THROUGH : amount);
        if (hurt && isStopped && level() instanceof ServerLevel) {
            playSound(SoundEvents.ANVIL_LAND, 0.5f, 1.7f);
        }
        return hurt;
    }

    // IT WALKS

    @Override
    protected boolean walks() {
        return mode() != Mode.LEAVES;
    }

    /** The ground itself, under the trees. */
    @Override
    double ground(double x, double z) {
        double top = super.ground(x, z);
        BlockPos.MutableBlockPos at = BlockPos.containing(x, top - 1, z).mutable();
        if (!level().hasChunkAt(at)) {
            return top;
        }
        for (int i = 0; i < TALLEST_TREE; i++, at.move(0, -1, 0)) {
            BlockState state = level().getBlockState(at);
            if (!state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS) && !state.getCollisionShape(level(), at).isEmpty() || !state.getFluidState().isEmpty()) {
                return at.getY() + 1;
            }
        }
        return top;
    }

    /** Through the air, for a leap. */
    void leap(Vec3 to) {
        setPos(to);
    }

    // ITS BODY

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
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        for (int i = 0; i < parts.length; i++) {
            parts[i].place(position().add(ahead.scale(PARTS[i])).add(0, i == 0 ? 4.4 : 2.7, 0));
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
            if (state.is(Blocks.SWEET_BERRY_BUSH)) {
                level().setBlockAndUpdate(at, state.setValue(SweetBerryBushBlock.AGE, SweetBerryBushBlock.MAX_AGE));
            } else if (state.getBlock() instanceof StemBlock) {
                level().setBlock(at, state.setValue(StemBlock.AGE, StemBlock.MAX_AGE), Block.UPDATE_CLIENTS);
                for (int i = 0; i < 20 && level().getBlockState(at).getBlock() instanceof StemBlock; i++) {          // until it bears its fruit
                    level().getBlockState(at).randomTick((ServerLevel) level(), at, random);
                }
            }
        }
        sow(FLOWERS, GOLD);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(8);
    }

    @Override
    protected double bowsAt() {
        return TigerSettings.BOWS_AT;
    }

    @Override
    protected SoundEvent cry() {
        return SoundEvents.RAVAGER_ROAR;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isArmoured() ? SoundEvents.IRON_GOLEM_HURT : SoundEvents.RAVAGER_HURT;
    }

    @Override
    public float getVoicePitch() {
        return Mth.lerp(random.nextFloat(), 0.6f, 0.7f);
    }
}
