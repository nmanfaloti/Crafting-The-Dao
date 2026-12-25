package net.ctd.ctdmod.mixin;

import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.ctd.ctdmod.client.combat.LockOn;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/** The view over the shoulder, for a player whose eyes are kept on an enemy. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    public abstract Vec3 getPosition();

    @Shadow
    public abstract Vector3f getUpVector();

    @Shadow
    public abstract Vector3f getLeftVector();

    @Shadow
    protected abstract void setPosition(Vec3 pos);

    @Inject(method = "setup", at = @At("TAIL"))
    private void ctdmod$overShoulder(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        if (detached && !mirrored) {
            Vec3 shoulder = LockOn.overShoulder(getPosition(), new Vec3(getUpVector()), new Vec3(getLeftVector()), partialTick);
            if (shoulder != null) {
                setPosition(shoulder);
            }
        }
    }
}
