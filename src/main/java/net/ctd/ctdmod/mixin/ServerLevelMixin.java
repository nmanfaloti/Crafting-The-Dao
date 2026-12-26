package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.ctd.ctdmod.formation.concealment.Concealments;
import net.ctd.ctdmod.formation.fusion.room.GrainPortals;
import net.ctd.ctdmod.formation.teleportation.SpatialRifts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Tells the open rifts and the concealments about each block that changes, as no event does it for all of them. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void ctdmod$tellFormations(BlockPos pos, BlockState old, BlockState latest, int flags, CallbackInfo info) {
        SpatialRifts.onBlockChanged((ServerLevel) (Object) this, pos);
        GrainPortals.onBlockChanged((ServerLevel) (Object) this, pos);
        Concealments.onBlockChanged((ServerLevel) (Object) this, pos);
    }
}
