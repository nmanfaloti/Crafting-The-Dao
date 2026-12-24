package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.ctd.ctdmod.formation.concealment.Concealments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Players never hear about the entities a concealment hides from them. */
@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
abstract class TrackedEntityMixin {
    @WrapOperation(method = "updatePlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;broadcastToPlayer"
                    + "(Lnet/minecraft/server/level/ServerPlayer;)Z"))
    private boolean ctdmod$hide(Entity entity, ServerPlayer player, Operation<Boolean> original) {
        return original.call(entity, player) && !Concealments.hides(player, entity);
    }
}
