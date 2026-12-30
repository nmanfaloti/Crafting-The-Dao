package net.ctd.ctdmod.season.seal;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The seal comes back to life with who carries it. */
@EventBusSubscriber(modid = CTDMod.MODID)
final class SealKeeping {
    private static final String TAG = "ctdmod_seals";

    private SealKeeping() {
    }

    /** What the game keeps of a player who dies. */
    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ListTag seals = kept(player).getList(TAG, Tag.TAG_COMPOUND);
        event.getDrops().removeIf(drop -> {
            ItemStack stack = drop.getItem();
            return stack.getItem() instanceof SeasonsSealItem && seals.add(stack.save(player.registryAccess()));
        });
        if (!seals.isEmpty()) {
            kept(player).put(TAG, seals);
        }
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        CompoundTag kept = kept(event.getEntity());
        ListTag seals = kept.getList(TAG, Tag.TAG_COMPOUND);
        kept.remove(TAG);
        for (Tag seal : seals) {
            ItemStack.parse(event.getEntity().registryAccess(), seal).ifPresent(stack -> {
                if (!event.getEntity().getInventory().add(stack)) {
                    ItemEntity left = event.getEntity().drop(stack, false);
                    if (left != null) {
                        left.setNoPickUpDelay();
                    }
                }
            });
        }
    }
}
