package net.ctd.ctdmod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.ctd.ctdmod.client.season.SeasonClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** In winter, the rain that is seen and heard on mild lands is snow. */
@Mixin(LevelRenderer.class)
abstract class WinterSkyMixin {
    @WrapOperation(method = {"renderSnowAndRain", "tickRain"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
    private Biome.Precipitation ctdmod$snowInWinter(Biome biome, BlockPos pos, Operation<Biome.Precipitation> usual) {
        return SeasonClient.falls(biome, usual.call(biome, pos));
    }
}
