package net.ctd.ctdmod.herb;

import java.util.Locale;

import com.mojang.serialization.Codec;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** What the body of a player becomes, for ever, once they have eaten a rare herb of 1000 years. See {@link Constitutions}. */
public enum Constitution implements StringRepresentable {
    /** No lightning hurts but that of the Heavens; blows may stun. */
    LIGHTNING(0xB48CFF),
    /** Physical damage is lower. */
    INDESTRUCTIBLE(0xE0503C),
    /** Neither poison nor weakness; pills are half as toxic. */
    PURE_HEART(0x9FE4FF);

    public static final Codec<Constitution> CODEC = StringRepresentable.fromEnum(Constitution::values);

    private final int color;

    Constitution(int color) {
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int color() {
        return color;
    }

    public Component displayName() {
        return Component.translatable("constitution.ctdmod." + getSerializedName());
    }

    public Component description() {
        return Component.translatable("constitution.ctdmod." + getSerializedName() + ".text");
    }
}
