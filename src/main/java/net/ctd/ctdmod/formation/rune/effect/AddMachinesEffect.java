package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/**
 * Lets the River of Time reach more machines.
 *
 * @param machines how many more
 */
public record AddMachinesEffect(int machines) implements RuneEffect {
    public static final MapCodec<AddMachinesEffect> CODEC = ExtraCodecs.POSITIVE_INT.fieldOf("machines")
            .xmap(AddMachinesEffect::new, AddMachinesEffect::machines);

    @Override
    public MapCodec<AddMachinesEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("add_machines", Math.round(machines * strength));
    }
}
