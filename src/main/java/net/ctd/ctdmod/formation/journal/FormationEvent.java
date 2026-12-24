package net.ctd.ctdmod.formation.journal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Something that happened to a formation.
 *
 * @param detail what its kind says of it, or an empty text
 * @param time   of the game
 */
public record FormationEvent(FormationEventKind kind, String detail, long time) {
    public static final Codec<FormationEvent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            FormationEventKind.CODEC.fieldOf("kind").forGetter(FormationEvent::kind),
            Codec.STRING.optionalFieldOf("detail", "").forGetter(FormationEvent::detail),
            Codec.LONG.fieldOf("time").forGetter(FormationEvent::time)
    ).apply(instance, FormationEvent::new));

    public static final StreamCodec<ByteBuf, FormationEvent> STREAM_CODEC =
            ByteBufCodecs.fromCodec(CODEC);

    public Component describe() {
        return kind.describe(detail);
    }

    boolean goesOnWith(FormationEvent next) {
        return kind.isLasting() && kind == next.kind && detail.equals(next.detail);
    }
}
