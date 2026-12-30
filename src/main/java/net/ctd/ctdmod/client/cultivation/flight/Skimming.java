package net.ctd.ctdmod.client.cultivation.flight;

import net.ctd.ctdmod.cultivation.flight.FlyingMount;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What a flying artifact raises as it flies fast just above the ground or the water. */
final class Skimming {
    private static final double HIGHEST = 3.5;
    private static final int GRAINS = 5;
    private static final double SPREAD = 0.8;
    /** Thrown up and aside, in blocks per tick. */
    private static final double UP = 0.18;
    private static final double ASIDE = 0.12;
    /** The mist is slower than what is thrown. */
    private static final double MIST = 0.4;

    private Skimming() {
    }

    static void tick(FlyingMount mount) {
        Level level = mount.level();
        Vec3 from = mount.position();
        BlockHitResult under = level.clip(new ClipContext(from, from.add(0, -HIGHEST, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, mount));
        if (under.getType() == HitResult.Type.MISS) {
            return;
        }
        BlockPos at = under.getBlockPos();
        boolean isWater = level.getFluidState(at).is(FluidTags.WATER);
        ParticleOptions grain = isWater ? ParticleTypes.SPLASH : new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(at));
        Vec3 ground = under.getLocation();
        RandomSource random = level.random;
        // the drops of the game are tiny: a mist goes with them
        ParticleOptions mist = isWater ? ParticleTypes.CLOUD : ParticleTypes.POOF;
        level.addParticle(mist, ground.x, ground.y + 0.1, ground.z, ASIDE * MIST * random.nextGaussian(), UP * MIST, ASIDE * MIST * random.nextGaussian());
        for (int i = 0; i < GRAINS; i++) {
            level.addParticle(grain, ground.x + SPREAD * (random.nextDouble() - 0.5), ground.y + 0.05, ground.z + SPREAD * (random.nextDouble() - 0.5),
                    ASIDE * random.nextGaussian(), UP * (0.5 + random.nextDouble()), ASIDE * random.nextGaussian());
        }
    }
}
