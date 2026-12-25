package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.ctd.ctdmod.formation.FormationGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;

/** Water and lava go around the blocks of a formation. */
@Mixin(FlowingFluid.class)
abstract class FlowingFluidMixin {
    @Inject(method = "canHoldFluid", at = @At("HEAD"), cancellable = true)
    private void ctdmod$goAround(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid,
            CallbackInfoReturnable<Boolean> result) {
        if (!state.isAir() && FormationGuard.isProtected(level, pos)) {
            result.setReturnValue(false);
        }
    }
}
