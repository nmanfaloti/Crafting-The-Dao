package net.ctd.ctdmod.garden;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDGarden;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The hive of the game, but whatever bee sleeps in it comes out a {@link SpiritBee}. */
public class SpiritHiveEntity extends BeehiveBlockEntity {
    public SpiritHiveEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public BlockEntityType<?> getType() {
        return CTDBlockEntities.SPIRIT_HIVE.get();
    }

    @Override
    public void addOccupant(Entity bee) {
        if (bee.getType() != EntityType.BEE || isFull()) {
            super.addOccupant(bee);
            return;
        }
        SpiritBee awakened = CTDGarden.SPIRIT_BEE.get().create(bee.level());
        CompoundTag memory = bee.saveWithoutId(new CompoundTag());
        memory.remove(Entity.UUID_TAG);
        awakened.load(memory);
        super.addOccupant(awakened);
        bee.discard();
    }
}
