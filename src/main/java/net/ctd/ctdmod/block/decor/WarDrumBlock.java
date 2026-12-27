package net.ctd.ctdmod.block.decor;

import org.joml.Vector3f;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A drum heard from one end of the fortress to the other: a click strikes it, lower when the player sneaks. */
public class WarDrumBlock extends DecorBlock {
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(.75F, .12F, .14F), 1);

    public WarDrumBlock(Properties properties) {
        super(properties, Ambience.NONE, new double[] {0, 0, 1, 16, 22, 15});
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            server.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.BLOCKS, 4, player.isShiftKeyDown() ? .5F : .7F);
            var face = pos.getCenter().add(0, .3, 0).relative(state.getValue(FACING), .6);
            server.sendParticles(DUST, face.x, face.y, face.z, 14, .35, .35, .35, 0);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
