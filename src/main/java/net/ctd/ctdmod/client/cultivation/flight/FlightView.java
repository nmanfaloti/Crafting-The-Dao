package net.ctd.ctdmod.client.cultivation.flight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.cultivation.flight.FlyingMount;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** The view of a rider widens with their speed and leans in the turns, as far as the settings of the game allow. Their body leans with what carries them. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class FlightView {
    /** At this speed, in blocks per second, the view is the widest: by this share. */
    private static final float FULL = 28;
    private static final float WIDER = 0.22f;
    /** How much of the lean of the artifact is seen by its rider. */
    private static final float HORIZON = 0.16f;
    private static final float FOLLOW = 0.2f;
    /** How much of it the body of the rider takes: they keep their balance. */
    private static final float BODY_ROLL = 0.85f;
    private static final float BODY_PITCH = 0.6f;

    private static float wide;
    private static float wideBefore;
    private static float roll;
    private static float rollBefore;

    private FlightView() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        FlyingMount mount = player != null && player.getVehicle() instanceof FlyingMount ridden ? ridden : null;
        wideBefore = wide;
        rollBefore = roll;
        wide = Mth.lerp(FOLLOW, wide, mount == null ? 0 : Math.min(1, Riders.speed(player, 1) / FULL));
        // what it shows is already smooth
        roll = mount == null ? Mth.lerp(FOLLOW, roll, 0) : mount.leaning().roll(1);
    }

    /** How much the settings of the game allow, and nothing through the eyes of someone else. */
    private static float allowed() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == null || minecraft.getCameraEntity() != minecraft.player ? 0 : minecraft.options.fovEffectScale().get().floatValue();
    }

    @SubscribeEvent
    static void onFov(ViewportEvent.ComputeFov event) {
        if (event.usedConfiguredFov()) {
            event.setFOV(event.getFOV() * (1 + WIDER * allowed() * Mth.lerp(event.getPartialTick(), wideBefore, wide)));
        }
    }

    @SubscribeEvent
    static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        event.setRoll(event.getRoll() + HORIZON * allowed() * (float) Mth.lerp(event.getPartialTick(), rollBefore, roll));
    }

    /** Last, so that nobody stops the drawing after it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void beforeRider(RenderPlayerEvent.Pre event) {
        if (event.getEntity().getVehicle() instanceof FlyingMount mount) {
            float partialTick = event.getPartialTick();
            float yaw = 180 - mount.getViewYRot(partialTick);
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.mulPose(Axis.XP.rotationDegrees(-BODY_PITCH * mount.leaning().pitch(partialTick)));
            pose.mulPose(Axis.ZP.rotationDegrees(-BODY_ROLL * mount.leaning().roll(partialTick)));
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void afterRider(RenderPlayerEvent.Post event) {
        if (event.getEntity().getVehicle() instanceof FlyingMount) {
            event.getPoseStack().popPose();
        }
    }
}
