package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.network.chat.Component;

/** At some moments, the furnaces of a River of Time use no fuel: their fire does not go out. */
public record FreeFuelEffect(RuneMoment moment) implements RuneEffect {
    public static final MapCodec<FreeFuelEffect> CODEC = RuneMoment.CODEC.fieldOf("moment")
            .xmap(FreeFuelEffect::new, FreeFuelEffect::moment);

    @Override
    public MapCodec<FreeFuelEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("free_fuel", moment.displayName());
    }

    public static boolean isFree(ActiveFormation formation) {
        return formation.runes().effects(FreeFuelEffect.class)
                .anyMatch(applied -> applied.effect().moment().isNow(formation.level()));
    }
}
