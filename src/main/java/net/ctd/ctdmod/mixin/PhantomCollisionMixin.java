package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.client.render.formation.phantom.PhantomWorld;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Players and arrows go through the phantom blocks on the client too, which has them in its world. */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class PhantomCollisionMixin {
    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("HEAD"), cancellable = true)
    private void ctdmod$moveThrough(BlockGetter level, BlockPos pos, CollisionContext context,
            CallbackInfoReturnable<VoxelShape> result) {
        if (level instanceof ClientLevel && PhantomWorld.isPhantom(pos)) {
            result.setReturnValue(Shapes.empty());
        }
    }

    /** An arrow asks it that way to know whether it is stuck in a block. */
    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)"
            + "Lnet/minecraft/world/phys/shapes/VoxelShape;", at = @At("HEAD"), cancellable = true)
    private void ctdmod$flyThrough(BlockGetter level, BlockPos pos, CallbackInfoReturnable<VoxelShape> result) {
        if (level instanceof ClientLevel && PhantomWorld.isPhantom(pos)) {
            result.setReturnValue(Shapes.empty());
        }
    }
}
