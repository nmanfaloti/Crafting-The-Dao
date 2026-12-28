package net.ctd.ctdmod.herb.guardian;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** The beasts that guard strong wild herbs. Which herb has which is in {@code worldgen/configured_feature/wild_<herb>.json}. */
public enum GuardianKind implements StringRepresentable {
    /** Leaps on its prey. */
    WHITE_TIGER(1.4f, 1.6f),
    /** Its bite poisons. */
    JADE_SERPENT(1.5f, 0.8f),
    /** Its bite chills. */
    FROST_WOLF(1.2f, 1.5f),
    /** Its horns stun. */
    THUNDER_QILIN(1.3f, 2f),
    /** Its bite sets on fire, and fire does nothing to it. */
    EMBER_LION(1.5f, 1.7f);

    public static final Codec<GuardianKind> CODEC = StringRepresentable.fromEnum(GuardianKind::values);

    private final float width;
    private final float height;

    GuardianKind(float width, float height) {
        this.width = width;
        this.height = height;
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
}
