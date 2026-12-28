package net.ctd.ctdmod.herb;

import java.util.Locale;

import net.ctd.ctdmod.formation.rune.effect.LightPlantsEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.neoforged.neoforge.common.FarmlandWaterManager;

/** What an herb needs around it to grow, on top of its soil. Without it, it waits. */
public enum HerbNeed {
    LIGHT {
        @Override
        public boolean isMet(LevelReader level, BlockPos pos) {
            return LightPlantsEffect.feltLight(level, pos, level.getRawBrightness(pos, 0)) >= LIT;
        }
    },
    /** Water close by, or a formation that waters the ground. */
    WATER {
        @Override
        public boolean isMet(LevelReader level, BlockPos pos) {
            if (level instanceof ServerLevel && FarmlandWaterManager.hasBlockWaterTicket(level, pos.below())) {
                return true;
            }
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-WATER_REACH, -1, -WATER_REACH), pos.offset(WATER_REACH, 0, WATER_REACH))) {
                if (level.getFluidState(near).is(FluidTags.WATER)) {
                    return true;
                }
            }
            return false;
        }
    },
    DARK {
        @Override
        public boolean isMet(LevelReader level, BlockPos pos) {
            return level.getRawBrightness(pos, 0) <= DIM;
        }
    },
    /** The open sky. A storm makes it grow much faster. */
    SKY {
        @Override
        public boolean isMet(LevelReader level, BlockPos pos) {
            return level.canSeeSky(pos);
        }

        @Override
        public float speed(Level level, BlockPos pos) {
            return level.isThundering() ? STORM_SPEED : 1;
        }
    },
    NONE {
        @Override
        public boolean isMet(LevelReader level, BlockPos pos) {
            return true;
        }
    };

    private static final int LIT = 9;
    private static final int DIM = 7;
    public static final int WATER_REACH = 4;
    private static final float STORM_SPEED = 5;

    /** Clients do not know which formations water the ground. */
    public abstract boolean isMet(LevelReader level, BlockPos pos);

    /** How much faster than usual it grows there, once the need is met. */
    public float speed(Level level, BlockPos pos) {
        return 1;
    }

    public Component description() {
        return Component.translatable("herb.ctdmod.need." + name().toLowerCase(Locale.ROOT));
    }
}
