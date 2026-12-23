package net.ctd.ctdmod.block.misc;

import net.ctd.ctdmod.core.definition.CTDParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * SpiritStones is a rare gem findable in caves under the level 0
 * Can be consumed for a cultivation XP boost.
**/

public class SpiritStones extends Block
{
  /** Niveau de lumière émis par le bloc. */
  public static final int LUMIERE = 7;

  // Constructor
  public SpiritStones(BlockBehaviour.Properties properties)
  {
    super(properties);
  }

  /** Au repos : grains de Qi qui s'élèvent autour des cristaux, et parfois un éclat. */
  @Override
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random)
  {
    float angle = random.nextFloat() * Mth.TWO_PI;
    double rayon = 0.22 + random.nextDouble() * 0.2;
    double x = pos.getX() + 0.5 + rayon * Mth.cos(angle);
    double z = pos.getZ() + 0.5 + rayon * Mth.sin(angle);
    if (random.nextInt(4) == 0) {
      level.addParticle(CTDParticles.QI_GLINT.get(), x, pos.getY() + 0.35 + random.nextDouble() * 0.5, z, 0, 0, 0);
    } else {
      level.addParticle(CTDParticles.QI_MOTE.get(), x, pos.getY() + 0.2 + random.nextDouble() * 0.3, z, 0, 0, 0);
    }
  }

  /** À la casse : gerbe d'éclats en plus des débris habituels. */
  @Override
  protected void spawnDestroyParticles(Level level, Player player, BlockPos pos, BlockState state)
  {
    super.spawnDestroyParticles(level, player, pos, state);
    RandomSource random = level.getRandom();
    for (int i = 0; i < 18; i++) {
      double dx = random.nextGaussian(), dy = random.nextGaussian(), dz = random.nextGaussian();
      level.addParticle(CTDParticles.QI_GLINT.get(),
          pos.getX() + 0.5 + dx * 0.15, pos.getY() + 0.5 + dy * 0.15, pos.getZ() + 0.5 + dz * 0.15,
          dx * 0.09, dy * 0.09 + 0.03, dz * 0.09);
    }
  }
}
