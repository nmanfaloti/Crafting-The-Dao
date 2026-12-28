package net.ctd.ctdmod.insect;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** The insects that can be raised, each with its {@link Venom}. */
public enum InsectKind implements StringRepresentable {
    /** Its venom locks the limbs for a moment. */
    AZURE_CENTIPEDE(0x2380DC, true),
    /** Its venom eats at the body. */
    BLACK_SCORPION(0x93DC2F, true),
    /** A peaceful worm; its venom is cold itself. */
    ICE_SILKWORM(0xB9ECFF, false);

    public static final Codec<InsectKind> CODEC = StringRepresentable.fromEnum(InsectKind::values);
    public static final StreamCodec<ByteBuf, InsectKind> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], InsectKind::ordinal);

    private final int color;
    private final boolean fierce;

    InsectKind(int color, boolean fierce) {
        this.color = color;
        this.fierce = fierce;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Of its venom. */
    public int color() {
        return color;
    }

    /** Whether it attacks whoever comes close. */
    public boolean isFierce() {
        return fierce;
    }

    public Component displayName() {
        return Component.translatable("entity.ctdmod." + getSerializedName());
    }
}
