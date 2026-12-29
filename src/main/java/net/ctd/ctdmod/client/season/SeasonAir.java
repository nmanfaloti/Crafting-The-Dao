package net.ctd.ctdmod.client.season;

import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.season.Season;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.CherryParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** What is in the air: petals in spring, fireflies on summer nights, leaves in autumn, flakes in winter. */
public final class SeasonAir {
    private static final int LOOKED_AT = 90;
    private static final int AROUND = 24;
    private static final int OVER = 14;
    private static final int UNDER = 8;
    /** Of the places that could, one out of this many lets something go. */
    private static final int LEAVES = 3;
    private static final int FIREFLIES = 5;
    private static final int FLAKES = 25;
    private static final int GUST_TICKS = 60;
    private static final int GUST = 5;
    private static final int DUSK = 13_000;
    private static final int DAWN = 23_000;
    private static final long DAY = 24_000;

    private static int gust;

    private SeasonAir() {
    }

    /** A season comes. */
    static void gust() {
        gust = GUST_TICKS;
    }

    static void tick(ClientLevel level, Vec3 eyes, SeasonColors.Look now) {
        RandomSource random = level.random;
        BlockPos middle = BlockPos.containing(eyes);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < LOOKED_AT; i++) {
            at.set(middle.getX() + random.nextInt(2 * AROUND + 1) - AROUND, middle.getY() + random.nextInt(OVER + UNDER + 1) - UNDER, middle.getZ() + random.nextInt(2 * AROUND + 1) - AROUND);
            look(level, at, random, random.nextFloat() < now.turning() ? now.season().next() : now.season());
        }
        if (gust > 0) {
            gust--;
            for (int i = 0; i < GUST; i++) {
                Vec3 from = eyes.add((random.nextDouble() * 2 - 1) * 14, 3 + random.nextDouble() * 6, (random.nextDouble() * 2 - 1) * 14);
                if (level.getBlockState(BlockPos.containing(from)).isAir()) {
                    level.addParticle(of(level, now.season(), BlockPos.containing(from)), from.x, from.y, from.z, 0, -0.04, 0);
                }
            }
        }
    }

    private static ParticleOptions of(ClientLevel level, Season season, BlockPos pos) {
        return switch (season) {
            case SPRING -> ParticleTypes.CHERRY_LEAVES;
            case SUMMER -> CTDParticles.HERB_MOTE.get();
            case AUTUMN -> ColorParticleOption.create(CTDParticles.LEAF.get(), FastColor.ARGB32.opaque(SeasonColors.leaves(level, pos)));
            case WINTER -> ParticleTypes.SNOWFLAKE;
        };
    }

    private static void look(ClientLevel level, BlockPos.MutableBlockPos at, RandomSource random, Season season) {
        BlockState state = level.getBlockState(at);
        double x = at.getX() + random.nextDouble();
        double y = at.getY();
        double z = at.getZ() + random.nextDouble();
        switch (season) {
            case SPRING, AUTUMN -> {
                if (sheds(state) && random.nextInt(LEAVES) == 0 && SeasonColors.isMild(level.getBiome(at).value()) && level.getBlockState(at.below()).isAir()) {
                    ParticleOptions falls = season == Season.AUTUMN && state.is(Blocks.BIRCH_LEAVES)
                            ? ColorParticleOption.create(CTDParticles.LEAF.get(), FastColor.ARGB32.opaque(SeasonColors.birch(level, at))) : of(level, season, at);
                    level.addParticle(falls, x, y - 0.05, z, 0, 0, 0);
                }
            }
            case SUMMER -> {
                long hour = level.getDayTime() % DAY;
                if (hour > DUSK && hour < DAWN && state.is(Blocks.GRASS_BLOCK) && random.nextInt(FIREFLIES) == 0 && !level.isRaining() && !level.getBlockState(at.above()).isSolid()) {
                    level.addParticle(CTDParticles.HERB_MOTE.get(), x, y + 1.2 + random.nextDouble() * 1.4, z, 0, 0.005, 0);
                }
            }
            case WINTER -> {
                if (state.isAir() && random.nextInt(FLAKES) == 0 && SeasonColors.isMild(level.getBiome(at).value()) && level.canSeeSky(at)) {
                    level.addParticle(ParticleTypes.SNOWFLAKE, x, y + random.nextDouble(), z, (random.nextDouble() - 0.5) * 0.03, -0.04, (random.nextDouble() - 0.5) * 0.03);
                }
            }
        }
    }

    /** Whether its leaves fall. */
    private static boolean sheds(BlockState state) {
        return state.is(Blocks.OAK_LEAVES) || state.is(Blocks.DARK_OAK_LEAVES) || state.is(Blocks.BIRCH_LEAVES);
    }

    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(CTDParticles.LEAF.get(), images -> (color, level, x, y, z, vx, vy, vz) -> {
            CherryParticle leaf = new CherryParticle(level, x, y, z, images) {
            };
            leaf.setColor(color.getRed(), color.getGreen(), color.getBlue());
            return leaf;
        });
    }
}
