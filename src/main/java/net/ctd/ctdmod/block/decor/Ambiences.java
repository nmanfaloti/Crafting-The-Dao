package net.ctd.ctdmod.block.decor;

import org.joml.Vector3f;

import net.ctd.ctdmod.core.definition.CTDParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/** Effects of the decorations. A block near the player is called about once every two seconds, so each call lays a whole breath. */
public final class Ambiences {
    /** Qi drawn to the one who meditates, along the outer ring. */
    public static final DecorBlock.Ambience MEDITATION = (level, pos, random) -> {
        for (int i = 0; i < 3; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double reach = .55 + random.nextDouble() * .35;
            level.addParticle(CTDParticles.QI_MOTE.get(), pos.getX() + .5 + reach * Mth.cos(angle), pos.getY() + .1, pos.getZ() + .5 + reach * Mth.sin(angle), 0, 0, 0);
        }
    };

    /** The formation gathers Qi in its crystal. */
    public static final DecorBlock.Ambience FORMATION = (level, pos, random) -> {
        for (int i = 0; i < 3; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            level.addParticle(CTDParticles.QI_ABSORB.get(), pos.getX() + .5, pos.getY() + .8, pos.getZ() + .5, .45 * Mth.cos(angle), -.1, .45 * Mth.sin(angle));
        }
        level.addParticle(CTDParticles.QI_GLINT.get(), pos.getX() + .5, pos.getY() + .85, pos.getZ() + .5, 0, 0, 0);
    };

    /** A thread of smoke; the fourth number of each puff is its delay, so that one call feeds the thread until the next. */
    public static final DecorBlock.Ambience INCENSE = (level, pos, random) -> {
        for (int i = 0; i < 4; i++) {
            level.addParticle(CTDParticles.INCENSE.get(), pos.getX() + .5, pos.getY() + .95, pos.getZ() + .5, i * 12, 0, 0);
        }
    };

    /** What rises from the spout of the teapot. */
    public static final DecorBlock.Ambience STEAM = (level, pos, random) -> {
        level.addParticle(CTDParticles.INCENSE.get(), pos.getX() + .5, pos.getY() + .7, pos.getZ() + .5, random.nextInt(20), 0, 0);
    };

    /** Golden dust in the light that falls from the lantern. */
    public static final DecorBlock.Ambience LANTERN = (level, pos, random) -> {
        for (int i = 0; i < 5; i++) {
            level.addParticle(CTDParticles.DRIFT_MOTE.get(), pos.getX() + .5 + (random.nextDouble() - .5) * 7, pos.getY() - random.nextDouble() * 4.5,
                    pos.getZ() + .5 + (random.nextDouble() - .5) * 7, 1, .74, .34);
        }
    };

    /** Mist on the ground and fireflies of Qi above it. */
    public static final DecorBlock.Ambience QI_GEODE = (level, pos, random) -> {
        level.addParticle(CTDParticles.GROUND_MIST.get(), pos.getX() + .5 + (random.nextDouble() - .5) * 5, pos.getY() + .25,
                pos.getZ() + .5 + (random.nextDouble() - .5) * 5, 0, 0, 0);
        for (int i = 0; i < 2; i++) {
            level.addParticle(CTDParticles.DRIFT_MOTE.get(), pos.getX() + .5 + (random.nextDouble() - .5) * 6, pos.getY() + .3 + random.nextDouble() * 3,
                    pos.getZ() + .5 + (random.nextDouble() - .5) * 6, .45, 1, .8);
        }
    };

    /** Now and then the gilding catches the light. */
    public static final DecorBlock.Ambience GILDED = (level, pos, random) -> {
        if (random.nextInt(4) == 0) {
            level.addParticle(CTDParticles.QI_GLINT.get(), pos.getX() + .2 + random.nextDouble() * .6, pos.getY() + .5 + random.nextDouble() * .9,
                    pos.getZ() + .2 + random.nextDouble() * .6, 0, 0, 0);
        }
    };

    /** Sparks and smoke above red coals. */
    public static final DecorBlock.Ambience BLOOD_BRAZIER = (level, pos, random) -> {
        rise(level, pos, random, ParticleTypes.SMALL_FLAME, 2, 1.1, .03);
        rise(level, pos, random, ParticleTypes.SMOKE, 1, 1.7, .03);
        if (random.nextInt(8) == 0) {
            rise(level, pos, random, ParticleTypes.LAVA, 1, 1, 0);
        }
    };

    /** The fire that feeds on souls: one of them gets away now and then. */
    public static final DecorBlock.Ambience SOUL_BRAZIER = (level, pos, random) -> {
        rise(level, pos, random, ParticleTypes.SOUL_FIRE_FLAME, 1, 1.2, .03);
        if (random.nextInt(4) == 0) {
            rise(level, pos, random, ParticleTypes.SOUL, 1, 1.5, .05);
        }
    };

    public static final DecorBlock.Ambience CANDLES = (level, pos, random) -> rise(level, pos, random, ParticleTypes.SMOKE, 1, .9, 0);

    /** Red dust in the light that falls from the skull. */
    public static final DecorBlock.Ambience SKULL_LANTERN = (level, pos, random) -> drift(level, pos, random, 4, -4, 1, .22, .16);

    /** Drops that rise instead of falling. */
    public static final DecorBlock.Ambience BLOOD = (level, pos, random) -> {
        drift(level, pos, random, 2, 2.5, 1, .1, .14);
        rise(level, pos, random, new DustParticleOptions(new Vector3f(.7F, .03F, .08F), .7F), 2, .9, 0);
    };

    public static final DecorBlock.Ambience SOULS = (level, pos, random) -> {
        drift(level, pos, random, 1, 2.5, .35, .8, 1);
        if (random.nextInt(5) == 0) {
            rise(level, pos, random, ParticleTypes.SCULK_SOUL, 1, 1, .04);
        }
    };

    /** The words leave the walls for the book. */
    public static final DecorBlock.Ambience WHISPERS = (level, pos, random) -> {
        for (int i = 0; i < 3; i++) {
            level.addParticle(ParticleTypes.ENCHANT, pos.getX() + .5, pos.getY() + 1.6, pos.getZ() + .5,
                    (random.nextDouble() - .5) * 4, random.nextDouble() - .8, (random.nextDouble() - .5) * 4);
        }
    };

    /** Bubbles that burst, and vapours around the cauldron. */
    public static final DecorBlock.Ambience VENOM = (level, pos, random) -> {
        drift(level, pos, random, 2, 2, .5, 1, .25);
        rise(level, pos, random, new DustParticleOptions(new Vector3f(.45F, .9F, .2F), .8F), 3, .85, 0);
    };

    private Ambiences() {
    }

    private static void rise(Level level, BlockPos pos, RandomSource random, ParticleOptions particle, int count, double height, double speed) {
        for (int i = 0; i < count; i++) {
            level.addParticle(particle, pos.getX() + .3 + random.nextDouble() * .4, pos.getY() + height + random.nextDouble() * .2,
                    pos.getZ() + .3 + random.nextDouble() * .4, 0, speed, 0);
        }
    }

    /** Slow motes in the air around, from the block to `height` above (or below) it. */
    private static void drift(Level level, BlockPos pos, RandomSource random, int count, double height, double red, double green, double blue) {
        for (int i = 0; i < count; i++) {
            level.addParticle(CTDParticles.DRIFT_MOTE.get(), pos.getX() + .5 + (random.nextDouble() - .5) * 5, pos.getY() + .3 + random.nextDouble() * height,
                    pos.getZ() + .5 + (random.nextDouble() - .5) * 5, red, green, blue);
        }
    }

    /** Sparks of the colour of the crystal. */
    public static DecorBlock.Ambience sparks(int colour) {
        var dust = new DustParticleOptions(new Vector3f((colour >> 16 & 255) / 255F, (colour >> 8 & 255) / 255F, (colour & 255) / 255F), .4F);
        return (level, pos, random) -> level.addParticle(dust, pos.getX() + .2 + random.nextDouble() * .6, pos.getY() + .2 + random.nextDouble() * .5,
                pos.getZ() + .2 + random.nextDouble() * .6, 0, .02, 0);
    }
}
