package net.ctd.ctdmod.village.murim.furniture;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Things are kept in it, as in a chest.
 *
 * @param leaves what moves when it is opened
 */
public record Storing(SoundEvent open, SoundEvent close, List<Leaf> leaves) implements Role {
    /** Tells the clients whether someone looks into it. */
    static final int LOOKED = 1;

    public static Storing trunk() {
        return new Storing(SoundEvents.CHEST_OPEN, SoundEvents.CHEST_CLOSE, List.of(Leaf.turning("lid", 0, 9, 2, Direction.Axis.X, -65)));
    }

    public static Storing wardrobe() {
        return new Storing(SoundEvents.CHEST_OPEN, SoundEvents.CHEST_CLOSE,
                List.of(Leaf.turning("left", 0, 0, 15, Direction.Axis.Y, -95), Leaf.turning("right", 16, 0, 15, Direction.Axis.Y, 95)));
    }

    /** @param far how far its drawer comes out, in sixteenths of a block */
    public static Storing drawer(double far) {
        return new Storing(SoundEvents.BARREL_OPEN, SoundEvents.BARREL_CLOSE, List.of(Leaf.drawer(far)));
    }

    public static Storing jar() {
        return new Storing(SoundEvents.DECORATED_POT_INSERT, SoundEvents.DECORATED_POT_PLACE, List.of(new Leaf("lid", new Vec3(8, 13.5, 4), Direction.Axis.X, -40, new Vec3(0, 1, 0))));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StorageEntity storage) {
            if (storage.isForEach() && player instanceof ServerPlayer someone) {
                OwnLoot.INSTANCE.open(storage, someone);
            } else {
                player.openMenu(storage);
            }
            player.awardStat(Stats.OPEN_CHEST);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity entity(BlockPos pos, BlockState state) {
        return new StorageEntity(pos, state);
    }
}
