package net.ctd.ctdmod.combat.mastery;

import java.util.Locale;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** How far someone has gone in a style. */
public enum MasteryLevel implements StringRepresentable {
    INITIATE,
    /** Their technique comes back sooner. */
    ADEPT,
    /** The secret technique is theirs. */
    MASTER,
    /** The secret technique is stronger. */
    UNITY;

    public static final EnumCodec<MasteryLevel> CODEC = StringRepresentable.fromEnum(MasteryLevel::values);

    public boolean reaches(MasteryLevel other) {
        return compareTo(other) >= 0;
    }

    /** The one after, or nothing at the end of the way. */
    @Nullable
    public MasteryLevel next() {
        return this == UNITY ? null : values()[ordinal() + 1];
    }

    public Component title() {
        return Component.translatable("mastery." + CTDMod.MODID + "." + getSerializedName());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
