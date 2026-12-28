package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The smoke of a campfire stops at the pot over it: it would hide what cooks. */
@Mixin(CampfireBlockEntity.class)
public abstract class CampfireBlockEntityMixin {
    @Inject(method = "particleTick", at = @At("HEAD"), cancellable = true)
    private static void ctdmod$stopAtThePot(Level level, BlockPos pos, BlockState state, CampfireBlockEntity fire, CallbackInfo info) {
        if (level.getBlockState(pos.above()).is(CTDBlocks.COOKING_POT.block())) {
            info.cancel();
        }
    }
}
