package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.RuneInvisibility;
import net.ctd.ctdmod.formation.effect.Serenity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;

/**
 * Those who meditate for long enough in a Serene Heart are invisible until they stop.
 *
 * @param after seconds of meditation without moving
 */
public record HideCalmEffect(int after) implements RuneEffect {
    /** A little more than the time between two ticks of a rune. */
    private static final int DURATION = 25;

    public static final MapCodec<HideCalmEffect> CODEC = ExtraCodecs.POSITIVE_INT.fieldOf("after")
            .xmap(HideCalmEffect::new, HideCalmEffect::after);

    @Override
    public MapCodec<HideCalmEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hide_calm", after);
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        Serenity.calmFor(formation, level, after).forEach(player -> RuneInvisibility.hide(player, DURATION));
    }
}
