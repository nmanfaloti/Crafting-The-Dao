package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.ctd.ctdmod.client.vfx.PerceeClient;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Laisse la méditation, puis une transition de royaume, modifier la pose du joueur, après l'animation habituelle. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ctdmod$poser(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw,
                              float headPitch, CallbackInfo ci) {
        MeditationClient.poser(entity, (PlayerModel<?>) (Object) this, age);
        PerceeClient.poser(entity, (PlayerModel<?>) (Object) this);
    }
}
