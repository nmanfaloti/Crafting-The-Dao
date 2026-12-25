package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.ctd.ctdmod.formation.FormationGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Makes the blocks of a formation slow to break. The event for it does not count for blocks that break at once. */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockBreakingMixin {
    @Inject(method = "getDestroyProgress", at = @At("RETURN"), cancellable = true)
    private void ctdmod$slowDown(Player player, BlockGetter level, BlockPos pos,
            CallbackInfoReturnable<Float> result) {
        float normal = result.getReturnValueF();
        float slowed = FormationGuard.slowDown(level, pos, player, normal);
        if (slowed != normal) {
            result.setReturnValue(slowed);
        }
    }
}
