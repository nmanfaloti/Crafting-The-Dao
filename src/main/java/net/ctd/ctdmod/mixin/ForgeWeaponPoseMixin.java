package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.client.forge.weapon.WeaponClient;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets the power of a forged weapon change the pose of its wielder, after the usual animation. */
@Mixin(PlayerModel.class)
abstract class ForgeWeaponPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ctdmod$poseForgeWeapon(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw,
                                        float headPitch, CallbackInfo ci) {
        WeaponClient.pose(entity, (PlayerModel<?>) (Object) this);
    }
}
