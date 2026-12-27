package net.ctd.ctdmod.block.decor;

import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A cushion to sit on: a click seats the player cross-legged in its middle, turned as it is, and moving gets them up. */
public class CushionBlock extends DecorBlock {
    private static final double HEIGHT = 4 / 16.;

    private final double height;

    public CushionBlock(Properties properties, Ambience ambience) {
        this(properties, ambience, HEIGHT);
    }

    /** `height`: of the seat, less than a block. */
    public CushionBlock(Properties properties, Ambience ambience, double height) {
        super(properties, ambience, new double[] {1, 0, 1, 15, 16 * height, 15});
        this.height = height;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sitter && !MeditationServerHandler.estEnMeditation(sitter)) {
            sit(state, level, pos, sitter);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private void sit(BlockState state, Level level, BlockPos pos, ServerPlayer player) {
        Vec3 seat = Vec3.atBottomCenterOf(pos).add(0, height, 0);
        boolean taken = !level.getEntitiesOfClass(Player.class, new AABB(pos),
                other -> other != player && MeditationServerHandler.estEnMeditation(other)).isEmpty();
        if (taken || player.isPassenger() || !level.noCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(seat))) {
            return;
        }
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        player.connection.teleport(seat.x, seat.y, seat.z, state.getValue(FACING).toYRot(), 0);
        player.setOnGround(true);
        MeditationServerHandler.setMeditating(player, true);
    }

    /** Where the body of someone sitting here is turned, or {@code otherwise} if they are not on a cushion. */
    public static float turn(Player player, float otherwise) {
        BlockState state = player.level().getBlockState(player.blockPosition());
        return state.getBlock() instanceof CushionBlock ? state.getValue(FACING).toYRot() : otherwise;
    }
}
