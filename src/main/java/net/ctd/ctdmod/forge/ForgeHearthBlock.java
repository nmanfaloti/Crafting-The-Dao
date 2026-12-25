package net.ctd.ctdmod.forge;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Where the metals melt over a flame. Near an anvil, it also makes the zones to strike wider. */
public class ForgeHearthBlock extends ForgeStationBlock {
    public static final MapCodec<ForgeHearthBlock> CODEC = simpleCodec(ForgeHearthBlock::new);

    public ForgeHearthBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ForgeHearthEntity(pos, state);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.3 + 0.4 * random.nextDouble();
        double z = pos.getZ() + 0.3 + 0.4 * random.nextDouble();
        level.addParticle(ParticleTypes.SMALL_FLAME, x, pos.getY() + 1.3, z, 0, 0.03, 0);
        if (random.nextInt(8) == 0) {
            level.addParticle(ParticleTypes.LAVA, x, pos.getY() + 1.2, z, 0, 0, 0);
            level.playLocalSound(x, pos.getY(), z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6f, 0.9f, false);
        }
    }
}
