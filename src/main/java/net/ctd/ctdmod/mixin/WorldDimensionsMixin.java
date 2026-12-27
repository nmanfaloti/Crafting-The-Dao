package net.ctd.ctdmod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Lifecycle;

import java.util.Map;
import java.util.stream.Stream;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The dimensions of this mod alone don't make a world "experimental"; the dimensions of other mods still do. */
@Mixin(WorldDimensions.class)
abstract class WorldDimensionsMixin {
    @Shadow
    @Final
    private Map<ResourceKey<LevelStem>, LevelStem> dimensions;

    @ModifyReturnValue(method = "checkStability", at = @At("RETURN"))
    private static Lifecycle ctdmod$trustOurs(Lifecycle lifecycle, @Local(argsOnly = true) ResourceKey<LevelStem> key) {
        return ctdmod$isOurs(key) ? Lifecycle.stable() : lifecycle;
    }

    /** The game compares this count with its own three dimensions. */
    @ModifyExpressionValue(method = "bake", at = @At(value = "INVOKE", target = "Ljava/util/List;size()I"))
    private int ctdmod$countWithoutOurs(int count, @Local(argsOnly = true) Registry<LevelStem> fromPacks) {
        return count - (int) Stream.concat(fromPacks.registryKeySet().stream(), dimensions.keySet().stream()).distinct().filter(WorldDimensionsMixin::ctdmod$isOurs).count();
    }

    @Unique
    private static boolean ctdmod$isOurs(ResourceKey<LevelStem> key) {
        return key.location().getNamespace().equals(CTDMod.MODID);
    }
}
