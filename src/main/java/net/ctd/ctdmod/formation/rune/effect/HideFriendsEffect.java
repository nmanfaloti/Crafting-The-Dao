package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/** The friends of a formation are invisible for some time after they leave its zone. */
public record HideFriendsEffect(float seconds) implements RuneEffect {
    public static final MapCodec<HideFriendsEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds")
            .xmap(HideFriendsEffect::new, HideFriendsEffect::seconds);

    @Override
    public MapCodec<HideFriendsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hide_friends", RuneEffect.number(seconds * strength));
    }
}
