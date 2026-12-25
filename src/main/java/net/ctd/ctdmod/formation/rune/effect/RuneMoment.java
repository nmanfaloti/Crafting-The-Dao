package net.ctd.ctdmod.formation.rune.effect;

import java.util.Locale;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;

/** When some runes act. The hours are those of the overworld; a dimension without days has none. */
public enum RuneMoment implements StringRepresentable {
    THUNDER,
    DAY,
    NIGHT,
    /** Around the rise and the fall of the sun. */
    TWILIGHT;

    public static final Codec<RuneMoment> CODEC = StringRepresentable.fromEnum(RuneMoment::values);

    private static final int DAY_TICKS = 24000;
    // From the fall of the sun to its rise
    private static final int NIGHT_START = 13000;
    private static final int NIGHT_END = 23000;
    /** The twilights start one minute before these hours, and end one minute after them. */
    private static final int[] TWILIGHTS = {0, 13000};
    private static final int TWILIGHT_TICKS = 1200;

    /** Also works on the client. */
    public boolean isNow(Level level) {
        if (this == THUNDER) {
            return level.isThundering();
        }
        if (level.dimensionType().hasFixedTime()) {
            return false;
        }
        int hour = (int) Math.floorMod(level.getDayTime(), (long) DAY_TICKS);
        boolean night = hour >= NIGHT_START && hour < NIGHT_END;
        return switch (this) {
            case NIGHT -> night;
            case DAY -> !night;
            default -> isTwilight(hour);
        };
    }

    private static boolean isTwilight(int hour) {
        for (int middle : TWILIGHTS) {
            int away = Math.floorMod(hour - middle, DAY_TICKS);
            if (Math.min(away, DAY_TICKS - away) <= TWILIGHT_TICKS) {
                return true;
            }
        }
        return false;
    }

    Component displayName() {
        return Component.translatable("rune_moment.ctdmod." + getSerializedName());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
