package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.client.render.formation.phantom.PhantomWorld;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The phantom blocks stay when the server tells that there is nothing at their place. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @Inject(method = "setServerVerifiedBlockState", at = @At("HEAD"), cancellable = true)
    private void ctdmod$keepPhantom(BlockPos pos, BlockState state, int flags, CallbackInfo ci) {
        if (PhantomWorld.keepsAfter(pos, state)) {
            ci.cancel();
        }
    }
}
