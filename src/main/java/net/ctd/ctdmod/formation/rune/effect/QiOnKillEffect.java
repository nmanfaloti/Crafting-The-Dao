package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Component;

/** Gives some Qi to the owner of a Blood Sacrifice for each enemy killed. */
public record QiOnKillEffect(float share) implements RuneEffect {
    public static final MapCodec<QiOnKillEffect> CODEC = Codec.floatRange(0, 1).fieldOf("share")
            .xmap(QiOnKillEffect::new, QiOnKillEffect::share);

    @Override
    public MapCodec<QiOnKillEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("qi_on_kill", RuneEffect.number(share * strength * 100));
    }
}
