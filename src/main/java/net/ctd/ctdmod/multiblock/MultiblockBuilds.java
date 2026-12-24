package net.ctd.ctdmod.multiblock;

import java.util.HashMap;
import java.util.Map;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The structures being built automatically ({@link MultiblockBuilder}), at most one per
 * structure. Started or cancelled by sneak + right-click on the controller.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class MultiblockBuilds {
    private static final Map<GlobalPos, MultiblockBuilder> BUILDS = new HashMap<>();

    private MultiblockBuilds() {
    }

    /**
     * Starts building the structure of the controller at {@code pos} for the player, or cancels
     * their build in progress. Another player's build is left alone.
     */
    public static void toggle(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        GlobalPos key = GlobalPos.of(level.dimension(), pos.immutable());
        MultiblockBuilder current = BUILDS.get(key);
        if (current != null && !current.isFinished()) {
            if (current.player() == player) {
                current.cancel();
                BUILDS.remove(key);
            } else {
                player.displayClientMessage(Component.translatable("multiblock.ctdmod.build.busy"), true);
            }
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof MultiblockController controller) || controller.structure() == null) {
            return;
        }
        MultiblockState structure = controller.structure();
        structure.pattern(level).ifPresent(pattern ->
                BUILDS.put(key, new MultiblockBuilder(player, level, key.pos(), pattern, structure)));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        BUILDS.values().forEach(MultiblockBuilder::tick);
        BUILDS.values().removeIf(MultiblockBuilder::isFinished);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BUILDS.values().removeIf(build -> build.player() == event.getEntity());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        BUILDS.clear();
    }
}
