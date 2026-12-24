package net.ctd.ctdmod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.ctd.ctdmod.formation.rune.effect.LightPlantsEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.CropBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets crops stay in place with less light in some formations. */
@Mixin(CropBlock.class)
abstract class CropBlockMixin {

    @ModifyExpressionValue(method = "hasSufficientLight", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/LevelReader;getRawBrightness(Lnet/minecraft/core/BlockPos;I)I"))
    private static int ctdmod$feelMoreLight(int light, @Local(argsOnly = true) LevelReader level,
            @Local(argsOnly = true) BlockPos pos) {
        return LightPlantsEffect.feltLight(level, pos, light);
    }
}
