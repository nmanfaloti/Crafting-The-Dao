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
    BUTTERFLY,
    /** A lotus of fire with eight petals. */
    LOTUS,
    /** A wave that rises and breaks. */
    SEA,
    /** A serpent coiled in a fire that can hardly be seen. */
    SERPENT,
    /** A white fire that smokes with cold, over spikes of ice. */
    FROST,
    /** A fire of silver and violet, with a dragon of lightning in it. */
    STORM,
    /** A fire through which the night sky is seen. */
    STARRY,
    /** A tender fire where sprouts grow and petals fall. */
    LIFE,
    /** A white lotus with a pink heart. */
    PURITY,
    /** A black fire that drinks the light around it. */
    VOID;

    public static final Codec<FlameForm> CODEC = StringRepresentable.fromEnum(FlameForm::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
