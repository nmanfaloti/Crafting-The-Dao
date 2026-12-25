package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;

/** Burns the strangers near the arrival when a rift opens. */
public record BurnAtArrivalEffect(float seconds, float blocks) implements RiftOpeningEffect {
    public static final MapCodec<BurnAtArrivalEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(BurnAtArrivalEffect::seconds),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks").forGetter(BurnAtArrivalEffect::blocks)
    ).apply(instance, BurnAtArrivalEffect::new));

    @Override
    public MapCodec<BurnAtArrivalEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("burn_at_arrival", RuneEffect.number(blocks), RuneEffect.number(seconds * strength));
    }

    @Override
    public void onStranger(ServerPlayer stranger, float strength) {
        stranger.igniteForSeconds(seconds * strength);
    }
}
