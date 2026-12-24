package net.ctd.ctdmod.client.flame;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.Rooted;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

/** A player held by roots cannot move by themselves; they still look around and fight. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class RootedInput {
    private RootedInput() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onMove(MovementInputUpdateEvent event) {
        if (Rooted.isHeld(event.getEntity())) {
            var input = event.getInput();
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
        }
    }
}
