package net.ctd.ctdmod.alchemy.flame;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.GainQi;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.network.SyncFlamesPayload;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The flame a player uses among their {@link PlayerFlames}: they can send it into a {@link FlameHearthBlock} or throw
 * it, and it burns their Qi.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class PlayerFlame {
    /** The one every cultivator gets. */
    public static final ResourceKey<AlchemyFlame> QI = ResourceKey.create(CTDRegistries.ALCHEMY_FLAME,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "qi"));

    private PlayerFlame() {
    }

    // WHICH ONE

    /** On the client, only the local player's are known. */
    public static PlayerFlames all(Player player) {
        return player.getData(CTDAttachments.FLAMES);
    }

    /** The tamed flames that exist, from the lowest rank to the highest; those of a same rank in the order they were tamed. */
    public static List<Holder.Reference<AlchemyFlame>> byRank(PlayerFlames flames, Registry<AlchemyFlame> registry) {
        return flames.tamed().stream().flatMap(id -> registry.getHolder(id).stream())
                .sorted(Comparator.comparingInt(flame -> rank(flame.value()))).toList();
    }

    /** 0 for a flame without a grade, such as the Qi Flame. */
    private static int rank(AlchemyFlame flame) {
        return flame.carried().flatMap(AlchemyFlame.Carried::grade).map(ItemGrade::level).orElse(0);
    }

    /** The active flame, whether or not the player is able to use it. If it no longer exists, the Qi Flame. */
    public static Optional<Holder.Reference<AlchemyFlame>> of(Player player) {
        Registry<AlchemyFlame> flames = player.registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME);
        return flames.getHolder(all(player).active()).or(() -> flames.getHolder(QI));
    }

    public static void set(ServerPlayer player, PlayerFlames flames) {
        if (!flames.equals(all(player))) {
            player.setData(CTDAttachments.FLAMES, flames);
            sync(player);
        }
    }

    // USING IT

    private static int neededRealm(AlchemyFlame flame) {
        return flame.carried().map(AlchemyFlame.Carried::minRealm).orElse(1);
    }

    public static boolean hasRealm(Player player, AlchemyFlame flame) {
        return CultivationTier.getTierIndexFromSublevel(player.getData(CTDAttachments.CULTIVATION).level()) >= neededRealm(flame);
    }

    /** Why this player cannot use the flame, or empty when they can. */
    public static Optional<Component> refusal(Player player, AlchemyFlame flame) {
        if (!hasRealm(player, flame)) {
            return Optional.of(Component.translatable("message.ctdmod.flame.realm", neededRealm(flame)));
        }
        return player.getData(CTDAttachments.CULTIVATION).qi() > 0 ? Optional.empty()
                : Optional.of(Component.translatable("message.ctdmod.flame.no_qi"));
    }

    /**
     * Takes the Qi the flame burns during a refining, according to the power it gives.
     *
     * @param rank rank of the recipe: the higher, the hungrier
     * @return whether the player had enough
     */
    public static boolean burn(ServerPlayer player, AlchemyFlame flame, int rank, int ticks) {
        float cost = flame.carried().map(AlchemyFlame.Carried::meditationCost).orElse(0f) * FlameMastery.of(player, flame);
        CultivationData cultivation = player.getData(CTDAttachments.CULTIVATION);
        float qi = GainQi.pourDuree(cultivation, (double) cost * rank * ticks);
        CultivationUtil.modifyQi(player, -qi);
        return cultivation.qi() >= qi;
    }

    // SYNC: the client's player is a new one each time, without the data

    private static void sync(Player player) {
        if (player instanceof ServerPlayer receiver && receiver.connection != null
                && receiver.connection.hasChannel(SyncFlamesPayload.TYPE)) {
            PacketDistributor.sendToPlayer(receiver, new SyncFlamesPayload(all(receiver)));
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event.getEntity());
    }
}
