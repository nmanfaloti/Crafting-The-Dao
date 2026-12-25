package net.ctd.ctdmod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.ctd.ctdmod.formation.rune.effect.LightPlantsEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets plants grow with less light in some formations. */
@Mixin({CropBlock.class, StemBlock.class, SaplingBlock.class, SweetBerryBushBlock.class, BambooStalkBlock.class,
        BambooSaplingBlock.class})
abstract class PlantLightMixin {

    @ModifyExpressionValue(method = "randomTick", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;"
                    + "getRawBrightness(Lnet/minecraft/core/BlockPos;I)I"),
            @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;"
                    + "getMaxLocalRawBrightness(Lnet/minecraft/core/BlockPos;)I")})
    private int ctdmod$feelMoreLight(int light, @Local(argsOnly = true) ServerLevel level,
            @Local(argsOnly = true) BlockPos pos) {
        return LightPlantsEffect.feltLight(level, pos, light);
    }
}
