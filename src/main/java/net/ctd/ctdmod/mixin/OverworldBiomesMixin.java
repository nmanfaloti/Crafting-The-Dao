package net.ctd.ctdmod.mixin;

import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.ctd.ctdmod.worldgen.land.Lands;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The table of climates of the ordinary world is code: no data pack can add to it. */
@Mixin(OverworldBiomeBuilder.class)
abstract class OverworldBiomesMixin {
    @ModifyVariable(method = "addBiomes", at = @At("HEAD"), argsOnly = true)
    private Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> ctdmod$settleLands(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> table) {
        return Lands.settled(table);
    }
}
