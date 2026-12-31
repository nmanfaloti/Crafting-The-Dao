package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.ctd.ctdmod.client.village.Salutes;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Hands joined before the chest, and the head a little low. */
@Mixin(value = PlayerModel.class, priority = 1300)
abstract class SalutePoseMixin {
    @Unique
    private static final float RAISED = -1.15f;
    @Unique
    private static final float TOGETHER = 0.62f;
    @Unique
    private static final float BOW = 0.3f;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ctdmod$salute(LivingEntity one, float swing, float swingAmount, float age, float yaw, float pitch, CallbackInfo done) {
        float share = Salutes.of(one, age - (int) age);
        if (share > 0) {
            PlayerModel<?> model = (PlayerModel<?>) (Object) this;
            ctdmod$turn(model.rightArm, -TOGETHER, share);
            ctdmod$turn(model.leftArm, TOGETHER, share);
            model.head.xRot += BOW * share;
            model.hat.copyFrom(model.head);
            model.rightSleeve.copyFrom(model.rightArm);
            model.leftSleeve.copyFrom(model.leftArm);
        }
    }

    @Unique
    private static void ctdmod$turn(ModelPart arm, float inward, float share) {
        arm.setRotation(Mth.lerp(share, arm.xRot, RAISED), Mth.lerp(share, arm.yRot, inward), Mth.lerp(share, arm.zRot, 0));
    }
}
