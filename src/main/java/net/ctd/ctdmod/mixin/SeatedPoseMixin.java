package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.ctd.ctdmod.village.murim.furniture.Seat;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;

/** On a seat one has the hands on the knees: the game holds them out, as on a horse. */
@Mixin(value = PlayerModel.class, priority = 1200)
abstract class SeatedPoseMixin {
    @Unique
    private static final float FORWARD = -0.75f;
    @Unique
    private static final float INWARD = 0.12f;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ctdmod$sit(LivingEntity one, float swing, float swingAmount, float age, float yaw, float pitch, CallbackInfo done) {
        PlayerModel<?> model = (PlayerModel<?>) (Object) this;
        if (one.getVehicle() instanceof Seat && model.attackTime <= 0) {
            model.rightArm.setRotation(FORWARD, -INWARD, 0);
            model.leftArm.setRotation(FORWARD, INWARD, 0);
            model.rightSleeve.copyFrom(model.rightArm);
            model.leftSleeve.copyFrom(model.leftArm);
        }
    }
}
