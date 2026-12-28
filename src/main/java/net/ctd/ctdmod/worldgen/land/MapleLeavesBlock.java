package net.ctd.ctdmod.worldgen.land;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Red or golden leaves, that fall all year long. */
public class MapleLeavesBlock extends LeavesBlock {
    private static final int FALL = 14;

    public MapleLeavesBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<? extends LeavesBlock> codec() {
        return simpleCodec(MapleLeavesBlock::new);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        BlockPos under = pos.below();
        if (random.nextInt(FALL) == 0 && !isFaceFull(level.getBlockState(under).getCollisionShape(level, under), net.minecraft.core.Direction.UP)) {
            ParticleUtils.spawnParticleBelow(level, pos, random, CTDParticles.MAPLE_LEAF.get());
        }
    }
}
