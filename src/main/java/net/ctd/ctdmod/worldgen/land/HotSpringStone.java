package net.ctd.ctdmod.worldgen.land;

import net.ctd.ctdmod.core.definition.CTDParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Stone that keeps the water over it hot: it steams, and heals who bathes there. */
public class HotSpringStone extends Block {
    private static final int DEEP = 3;
    private static final int STEAM = 0x66F4FAFF;
    private static final int HEALS = 100;

    public HotSpringStone(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && entity instanceof Player player && player.isInWater() && !player.hasEffect(MobEffects.REGENERATION)) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, HEALS, 0, true, false, true));
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0) {
            return;
        }
        BlockPos.MutableBlockPos over = pos.mutable().move(0, 1, 0);
        int water = 0;
        while (water <= DEEP && level.getBlockState(over).is(Blocks.WATER)) {
            over.move(0, 1, 0);
            water++;
        }
        if (water > 0 && level.isEmptyBlock(over)) {
            level.addParticle(ColorParticleOption.create(CTDParticles.MIST.get(), STEAM), over.getX() + random.nextDouble(), over.getY() + 0.1, over.getZ() + random.nextDouble(), 0, 0.03, 0);
        }
    }
}
