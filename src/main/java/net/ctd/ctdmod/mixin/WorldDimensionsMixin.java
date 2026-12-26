package net.ctd.ctdmod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Lifecycle;

import java.util.Map;

import net.ctd.ctdmod.formation.fusion.room.SecretRoom;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The secret rooms alone don't make a world "experimental"; the dimensions of other mods still do. */
@Mixin(WorldDimensions.class)
abstract class WorldDimensionsMixin {
    @Unique
    private static final ResourceKey<LevelStem> CTDMOD$ROOMS = Registries.levelToLevelStem(SecretRoom.DIMENSION);

    @Shadow
    @Final
    private Map<ResourceKey<LevelStem>, LevelStem> dimensions;

    @ModifyReturnValue(method = "checkStability", at = @At("RETURN"))
    private static Lifecycle ctdmod$trustRooms(Lifecycle lifecycle, @Local(argsOnly = true) ResourceKey<LevelStem> key) {
        return key == CTDMOD$ROOMS ? Lifecycle.stable() : lifecycle;
    }

    /** The game compares this count with its own three dimensions. */
    @ModifyExpressionValue(method = "bake", at = @At(value = "INVOKE", target = "Ljava/util/List;size()I"))
    private int ctdmod$countWithoutRooms(int count, @Local(argsOnly = true) Registry<LevelStem> fromPacks) {
        boolean hasRooms = fromPacks.containsKey(CTDMOD$ROOMS) || dimensions.containsKey(CTDMOD$ROOMS);
        return hasRooms ? count - 1 : count;
    }
}
