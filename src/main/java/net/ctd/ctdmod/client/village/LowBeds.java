package net.ctd.ctdmod.client.village;

import net.ctd.ctdmod.village.murim.furniture.MurimBedBlock;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/** Lays whoever sleeps in a low bed on it: the game holds them all at the height of its own. */
final class LowBeds {
    private LowBeds() {
    }

    static void register(IEventBus bus) {
        // Last, when nothing can cancel the drawing any more, and first after it
        bus.addListener(EventPriority.LOWEST, (RenderLivingEvent.Pre<?, ?> event) -> {
            event.getPoseStack().pushPose();
            event.getPoseStack().translate(0, -drop(event.getEntity()), 0);
        });
        bus.addListener(EventPriority.HIGHEST, (RenderLivingEvent.Post<?, ?> event) -> event.getPoseStack().popPose());
    }

    private static double drop(LivingEntity entity) {
        return entity.getSleepingPos().map(pos -> entity.level().getBlockState(pos).getBlock() instanceof MurimBedBlock bed ? bed.drop() : 0.0).orElse(0.0);
    }
}
