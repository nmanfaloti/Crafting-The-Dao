package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.effect.FormationStun;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;

/** Holds the strangers near the arrival when a rift opens, see {@link FormationStun}. */
public record StunAtArrivalEffect(float seconds, float blocks) implements RiftOpeningEffect {
    public static final MapCodec<StunAtArrivalEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(StunAtArrivalEffect::seconds),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks").forGetter(StunAtArrivalEffect::blocks)
    ).apply(instance, StunAtArrivalEffect::new));

    @Override
    public MapCodec<StunAtArrivalEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("stun_at_arrival", RuneEffect.number(seconds * strength), RuneEffect.number(blocks));
    }

    @Override
    public void onStranger(ServerPlayer stranger, float strength) {
        FormationStun.hold(stranger, seconds * strength);
    }
}
