package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Component;

/** Strangers do not see the circles of the formations linked to a Great Protection. */
public record HideLinkedCirclesEffect() implements RuneEffect {
    public static final MapCodec<HideLinkedCirclesEffect> CODEC = MapCodec.unit(new HideLinkedCirclesEffect());

    @Override
    public MapCodec<HideLinkedCirclesEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hide_linked_circles");
    }
}
