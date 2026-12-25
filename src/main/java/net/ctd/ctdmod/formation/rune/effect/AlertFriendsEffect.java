package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Component;

/** The alerts of a formation also go to all the friends who are online, whatever its strength. */
public record AlertFriendsEffect() implements RuneEffect {
    public static final MapCodec<AlertFriendsEffect> CODEC = MapCodec.unit(new AlertFriendsEffect());

    @Override
    public MapCodec<AlertFriendsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("alert_friends");
    }
}
