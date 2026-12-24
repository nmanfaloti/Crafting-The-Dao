package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Component;

/** What a player harvests in the zone goes straight to their inventory. */
public record HarvestToInventoryEffect() implements RuneEffect {
    public static final MapCodec<HarvestToInventoryEffect> CODEC = MapCodec.unit(new HarvestToInventoryEffect());

    @Override
    public MapCodec<HarvestToInventoryEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("harvest_to_inventory");
    }
}
