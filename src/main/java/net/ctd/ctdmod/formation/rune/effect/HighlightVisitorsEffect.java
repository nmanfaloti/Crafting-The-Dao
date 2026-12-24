package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/** The friends of a formation that watches its zone see the outline of who enters it, even through the walls. */
public record HighlightVisitorsEffect(float seconds) implements RuneEffect {
    public static final MapCodec<HighlightVisitorsEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds")
            .xmap(HighlightVisitorsEffect::new, HighlightVisitorsEffect::seconds);

    @Override
    public MapCodec<HighlightVisitorsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("highlight_visitors", RuneEffect.number(seconds * strength));
    }
}
