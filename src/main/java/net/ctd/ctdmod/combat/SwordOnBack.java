package net.ctd.ctdmod.combat;

import java.util.Map;
import java.util.WeakHashMap;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.mixin.ChunkMapAccessor;
import net.ctd.ctdmod.mixin.TrackedEntityAccessor;
import net.ctd.ctdmod.network.SwordOnBackPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** A sword that is carried without being held hangs on the back. The others cannot see an inventory: the server tells them. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class SwordOnBack {
    /** What is held as a sword, and worn as one. */
    public static final TagKey<Item> SWORDS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "swords"));

    private static final Map<ServerPlayer, ItemStack> TOLD = new WeakHashMap<>();

    private SwordOnBack() {
    }

    /** The first sword of the inventory, the bar at the bottom first; none while a sword is in hand. */
    public static ItemStack of(Player player) {
        if (player.isSpectator() || player.getMainHandItem().is(SWORDS) || player.getOffhandItem().is(SWORDS)) {
            return ItemStack.EMPTY;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(SWORDS)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ItemStack worn = of(player);
            if (!ItemStack.isSameItemSameComponents(worn, TOLD.getOrDefault(player, ItemStack.EMPTY))) {
                TOLD.put(player, worn.copy());
                Object tracker = ((ChunkMapAccessor) player.serverLevel().getChunkSource().chunkMap).ctdmod$trackers().get(player.getId());
                if (tracker instanceof TrackedEntityAccessor tracked) {
                    tracked.ctdmod$listeners().forEach(watcher -> tell(watcher.getPlayer(), player, worn));
                }
            }
        }
    }

    @SubscribeEvent
    static void onSeen(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer watcher) {
            tell(watcher, seen, of(seen));
        }
    }

    private static void tell(ServerPlayer watcher, ServerPlayer seen, ItemStack worn) {
        if (watcher.connection != null && watcher.connection.hasChannel(SwordOnBackPayload.TYPE)) {
            PacketDistributor.sendToPlayer(watcher, new SwordOnBackPayload(seen.getId(), worn.copy()));
        }
    }
}
