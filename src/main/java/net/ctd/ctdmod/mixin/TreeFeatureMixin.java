package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.ctd.ctdmod.village.murim.MurimVillageStructure;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;

/** While the world is made, no tree grows against the houses of a village nor over its streets. */
@Mixin(TreeFeature.class)
abstract class TreeFeatureMixin {
    private static final int CLEARING = 4;

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void ctdmod$leaveVillages(FeaturePlaceContext<TreeConfiguration> context, CallbackInfoReturnable<Boolean> result) {
        if (MurimVillageStructure.isBuilt(context.level(), context.origin(), CLEARING)) {
            result.setReturnValue(false);
        }
    }
}
