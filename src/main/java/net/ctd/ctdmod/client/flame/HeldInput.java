package net.ctd.ctdmod.client.flame;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.Grip;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

/** A player who is held cannot move by themselves; one who is stunned cannot use their hands either. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class HeldInput {
    private HeldInput() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onMove(MovementInputUpdateEvent event) {
        if (Grip.isHeld(event.getEntity())) {
            var input = event.getInput();
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
        }
    }

    @SubscribeEvent
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        var player = Minecraft.getInstance().player;
        if (player != null && Grip.isStunned(player)) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }
}
