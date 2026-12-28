package net.ctd.ctdmod.herb.guardian;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** The beasts that guard strong wild herbs. Which herb has which is in {@code worldgen/configured_feature/wild_<herb>.json}. */
public enum GuardianKind implements StringRepresentable {
    /** Leaps on its prey. */
    WHITE_TIGER(1.4f, 1.6f, 12, 16),
    /** Its bite poisons. */
    JADE_SERPENT(1.5f, 0.8f, 8, 24),
    /** Its bite chills. */
    FROST_WOLF(1.2f, 1.5f, 7, 14),
    /** Its horns stun. */
    THUNDER_QILIN(1.3f, 2f, 14, 26),
    /** Its bite sets on fire, and fire does nothing to it. */
    EMBER_LION(1.5f, 1.7f, 10, 14);

    public static final Codec<GuardianKind> CODEC = StringRepresentable.fromEnum(GuardianKind::values);

    private final float width;
    private final float height;
    private final double farthest;
    private final int lasts;

    /** @param lasts ticks of its great blow, once it has gathered its strength */
    GuardianKind(float width, float height, double farthest, int lasts) {
        this.width = width;
        this.height = height;
        this.farthest = farthest;
        this.lasts = lasts;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    /** From how far it gives its great blow, see {@link GuardianPower}. */
    double farthest() {
        return farthest;
    }

    public int lasts() {
        return lasts;
    }
}
