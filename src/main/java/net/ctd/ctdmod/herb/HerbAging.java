package net.ctd.ctdmod.herb;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

/** Herbs left in a chest lost their age meanwhile: they show it as soon as someone opens it. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class HerbAging {
    private HerbAging() {
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long today = HerbAge.today(player.level());
        for (Slot slot : event.getContainer().slots) {
            ItemStack stack = slot.getItem();
            if (stack.getItem() instanceof HerbItem) {
                HerbAge age = HerbAge.of(stack);
                HerbAge now = age.on(today);
                if (now != age) {
                    HerbAge.set(stack, now);
                    slot.setChanged();
                }
            }
        }
    }
}
