package net.ctd.ctdmod.block.misc;

import net.ctd.ctdmod.core.definition.CTDParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Roche parcourue par une Veine Spirituelle : méditer à proximité multiplie le gain de Qi
 * ({@link net.ctd.ctdmod.data.VeinesSpirituelles}). Ni piston ni Toucher de soie ne permettent de la déplacer.
 */
public class SpiritVein extends Block {

    /** Niveau de lumière émis par le bloc. */
    public static final int LUMIERE = 6;

    public SpiritVein(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** Grains de Qi sur une face libre, et un tintement rare qui trahit la veine à travers la roche. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(400) == 0) {
            level.playLocalSound(pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.5F + random.nextFloat() * 0.5F, false);
        }
        Direction face = Direction.getRandom(random);
        if (random.nextInt(6) != 0 || level.getBlockState(pos.relative(face)).isSolidRender(level, pos.relative(face))) {
            return;
        }
        double x = face.getStepX() == 0 ? random.nextDouble() : 0.5 + face.getStepX() * 0.6;
        double y = face.getStepY() == 0 ? random.nextDouble() : 0.5 + face.getStepY() * 0.6;
        double z = face.getStepZ() == 0 ? random.nextDouble() : 0.5 + face.getStepZ() * 0.6;
        level.addParticle(CTDParticles.QI_MOTE.get(), pos.getX() + x, pos.getY() + y, pos.getZ() + z, 0, 0, 0);
    }
}
