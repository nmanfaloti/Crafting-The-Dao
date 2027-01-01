package net.ctd.ctdmod.village.murim.furniture;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.village.murim.block.MovingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers the last blow, on the client. */
public class StruckEntity extends MovingEntity {
    private long struckAt;
    private Direction push = Direction.NORTH;

    public StruckEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.STRUCK.get(), pos, state);
    }

    @Override
    public boolean triggerEvent(int event, int data) {
        if (event != Struck.BLOW) {
            return super.triggerEvent(event, data);
        }
        if (level.isClientSide) {
            struckAt = level.getGameTime();
            push = Direction.from2DDataValue(data);
            if (!swinging()) {
                swing(true);
            }
        }
        return true;
    }

    public long struckAt() {
        return struckAt;
    }

    public Direction push() {
        return push;
    }
}
