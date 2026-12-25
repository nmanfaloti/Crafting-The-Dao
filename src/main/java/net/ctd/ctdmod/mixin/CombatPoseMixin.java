package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.anim.CombatBodyLayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;

/** The movements of the fight, after every other pose: they blend with it. */
@Mixin(value = PlayerModel.class, priority = 1100)
abstract class CombatPoseMixin {
    @Unique
    private boolean ctdmod$moved;

    /** The model serves every player, and the game never puts the chest back in its place. */
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void ctdmod$putBack(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (ctdmod$moved) {
            CombatBodyLayer.reset((PlayerModel<?>) (Object) this);
            ctdmod$moved = false;
        }
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ctdmod$poseFight(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, CallbackInfo ci) {
        ctdmod$moved = CombatAnimator.pose(entity, (PlayerModel<?>) (Object) this, limbSwingAmount, headYaw, headPitch);
    }
}
