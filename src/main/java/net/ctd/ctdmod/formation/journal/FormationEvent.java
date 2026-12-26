package net.ctd.ctdmod.formation.journal;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.SharedConstants;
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

    /** Both as only one event, if the next one is the same thing that goes on. */
    Optional<FormationEvent> with(FormationEvent next) {
        if (kind != next.kind) {
            return Optional.empty();
        }
        if (kind == FormationEventKind.TAKEN) {
            return next.time - time > SharedConstants.TICKS_PER_MINUTE ? Optional.empty()
                    : Taking.parse(detail).plus(Taking.parse(next.detail))
                            .map(taking -> new FormationEvent(kind, taking.toDetail(), next.time));
        }
        return kind.isLasting() && detail.equals(next.detail) ? Optional.of(next) : Optional.empty();
    }
}
