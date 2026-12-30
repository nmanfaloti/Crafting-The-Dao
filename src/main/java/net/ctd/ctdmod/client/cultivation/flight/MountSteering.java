package net.ctd.ctdmod.client.cultivation.flight;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.cultivation.flight.FlyingMount;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** The keys to walk steer a flying artifact, the one to jump makes it go up and the one to sprint down: crouching is to leave it. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class MountSteering {
    private MountSteering() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player != null && player.getVehicle() instanceof FlyingMount mount) {
            int up = (player.input.jumping ? 1 : 0) - (minecraft.options.keySprint.isDown() ? 1 : 0);
            mount.steer(player.input.forwardImpulse, player.input.leftImpulse, up);
        }
    }
}
