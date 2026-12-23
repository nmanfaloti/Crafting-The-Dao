package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.worldgen.SpiritVeinFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Éléments de génération du monde ; leur fréquence se règle dans {@code data/ctdmod/worldgen}. */
public final class CTDFeatures {

    public static final DeferredRegister<Feature<?>> DR = DeferredRegister.create(Registries.FEATURE, CTDMod.MODID);

    public static final DeferredHolder<Feature<?>, SpiritVeinFeature> SPIRIT_VEIN = DR.register("spirit_vein", SpiritVeinFeature::new);

    private CTDFeatures() {
    }
}
