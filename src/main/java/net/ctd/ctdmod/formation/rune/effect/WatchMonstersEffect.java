package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;

/** A formation that watches its zone also tells about the bosses and the raiders, whatever its strength. */
public record WatchMonstersEffect() implements RuneEffect {
    public static final MapCodec<WatchMonstersEffect> CODEC = MapCodec.unit(new WatchMonstersEffect());

    @Override
    public MapCodec<WatchMonstersEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("watch_monsters");
    }
}
