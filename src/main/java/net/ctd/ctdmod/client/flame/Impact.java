package net.ctd.ctdmod.client.flame;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What lands from the sky throws up of the ground: its own dust, and a ring of light. */
final class Impact {
    private static final int DUST = 26;

    private Impact() {
    }

    static void dust(Vec3 at, float size) {
        Level level = Minecraft.getInstance().level;
        BlockPos below = BlockPos.containing(at.x, at.y - 0.3, at.z);
        BlockState ground = level.getBlockState(below);
        if (ground.isAir()) {
            return;
        }
        RandomSource random = level.random;
        for (int i = 0; i < DUST * size; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double far = random.nextDouble() * size;
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x + Math.cos(angle) * far, at.y + 0.2, at.z + Math.sin(angle) * far,
                    Math.cos(angle) * 0.25, 0.25 + 0.35 * random.nextDouble(), Math.sin(angle) * 0.25);
        }
        level.addParticle(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.4, at.z, 0, 0.08, 0);
    }
}
