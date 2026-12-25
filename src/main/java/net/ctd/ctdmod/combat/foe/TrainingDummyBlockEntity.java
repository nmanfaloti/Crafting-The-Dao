package net.ctd.ctdmod.combat.foe;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Keeps the settings of a training dummy, and makes its body again whenever it is missing: the world does not save it. */
public final class TrainingDummyBlockEntity extends BlockEntity {
    private static final String BLOWS = "blows";
    private static final String RHYTHM = "rhythm";

    private DummyBlows blows = DummyBlows.PLAIN;
    private DummyRhythm rhythm = DummyRhythm.STEADY;
    @Nullable
    private TrainingDummy dummy;

    public TrainingDummyBlockEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.TRAINING_DUMMY.get(), pos, state);
    }

    public DummyBlows blows() {
        return blows;
    }

    public DummyRhythm rhythm() {
        return rhythm;
    }

    public void set(DummyBlows newBlows, DummyRhythm newRhythm) {
        blows = newBlows;
        rhythm = newRhythm;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** It only strikes while redstone wakes it. */
    public boolean isAwake() {
        return level.hasNeighborSignal(worldPosition);
    }

    @Nullable
    public TrainingDummy dummy() {
        return dummy;
    }

    void tick() {
        if (dummy == null || dummy.isRemoved()) {
            dummy = TrainingDummy.on(level, worldPosition);
            level.addFreshEntity(dummy);
        }
    }

    void takeAway() {
        if (dummy != null) {
            dummy.discard();
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString(BLOWS, blows.name());
        tag.putString(RHYTHM, rhythm.name());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        blows = read(DummyBlows.values(), tag.getString(BLOWS), blows);
        rhythm = read(DummyRhythm.values(), tag.getString(RHYTHM), rhythm);
    }

    private static <E extends Enum<E>> E read(E[] all, String name, E usual) {
        for (E one : all) {
            if (one.name().equals(name)) {
                return one;
            }
        }
        return usual;
    }
}
