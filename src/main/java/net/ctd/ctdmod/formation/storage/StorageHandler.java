package net.ctd.ctdmod.formation.storage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationGuard;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.LogTakingsEffect;
import net.ctd.ctdmod.formation.rune.effect.StrikeThievesEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** What the runes of a Storage do to those who open or break its chests by hand. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class StorageHandler {
    private static final Map<UUID, ChestVisit> VISITS = new HashMap<>();

    private StorageHandler() {
    }

    /** On both sides, as the client also counts how much of the block is left. */
    @SubscribeEvent
    public static void onBreaking(PlayerEvent.BreakSpeed event) {
        BlockPos pos = event.getPosition().orElse(null);
        if (pos == null || !event.getState().is(StorageNetwork.CONTAINERS)) {
            return;
        }
        float longest = 1;
        for (ActiveFormation formation : FormationGuard.in(event.getEntity().level())) {
            float time = formation.runes().change(RuneValues.CHEST_BREAK_TIME, 1, 1);
            if (time > longest && StorageNetwork.zoneOf(formation).contains(pos.getCenter())
                    && FormationFriends.isStranger(formation, event.getEntity())) {
                longest = time;
            }
        }
        event.setNewSpeed(event.getNewSpeed() / longest);
    }

    @SubscribeEvent
    public static void onOpened(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        List<ActiveFormation> watching = FormationManager.in(player.level()).stream()
                .filter(formation -> !formation.canBeUsedBy(player) && isWatching(formation)
                        && StorageNetwork.isShownBy(event.getContainer(), formation)).toList();
        if (watching.isEmpty()) {
            return;
        }
        VISITS.put(player.getUUID(), new ChestVisit(watching, player, event.getContainer()));
        watching.forEach(formation -> formation.runes().effects(StrikeThievesEffect.class)
                .forEach(applied -> applied.effect().onOpened(formation, player, applied.strength())));
    }

    private static boolean isWatching(ActiveFormation formation) {
        return formation.runes().effects(StrikeThievesEffect.class).findAny().isPresent()
                || formation.runes().effects(LogTakingsEffect.class).findAny().isPresent();
    }

    @SubscribeEvent
    public static void onThrown(ItemTossEvent event) {
        ChestVisit visit = VISITS.get(event.getPlayer().getUUID());
        if (visit != null) {
            visit.onThrown(event.getEntity().getItem());
        }
    }

    @SubscribeEvent
    public static void onClosed(PlayerContainerEvent.Close event) {
        Player player = event.getEntity();
        ChestVisit visit = VISITS.get(player.getUUID());
        if (visit != null && visit.isOf(event.getContainer())) {
            VISITS.remove(player.getUUID());
            visit.end(player);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        VISITS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        VISITS.clear();
    }
}
