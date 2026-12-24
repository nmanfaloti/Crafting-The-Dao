package net.ctd.ctdmod.alchemy.flame;

import java.util.Locale;

import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

/** The shape that shows in a flame. To add one: a value here, and how it is drawn in {@code FlamePainter}. */
public enum FlameForm implements StringRepresentable {
    /** Just fire. */
    PLAIN,
    /** Heavy coals thrown up and falling back. */
    EMBERS,
    /** The face of a beast, never the same for long. */
    BEAST,
    /** A butterfly of poison. */
    BUTTERFLY;

    public static final Codec<FlameForm> CODEC = StringRepresentable.fromEnum(FlameForm::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
