package net.ctd.ctdmod.tribulation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.network.PerceePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Transition vers un nouveau royaume, côté serveur : ses durées, son annonce aux clients et la protection du joueur.
 * <p>
 * Tant que l'animation tient sa caméra, le joueur ne peut pas se défendre : rien ne le blesse. Il perd cette protection
 * s'il blesse lui-même une créature, pour qu'elle ne serve pas d'arme.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Transition {

    /** Durée de chaque transition en secondes, aura comprise, du royaume 2 au royaume 14. Le client s'y réfère aussi. */
    private static final float[] DUREES = {8.5F, 8.7F, 12.5F, 12.8F, 14.5F, 14.9F, 14.5F, 14.5F, 15.3F, 14.9F, 12.4F, 14.1F, 24.4F};

    /** Marge pour le trajet des paquets, en ticks. */
    private static final int MARGE = 20;

    /** Tick du serveur auquel finit la protection de chaque joueur. */
    private static final Map<UUID, Integer> PROTEGES = new HashMap<>();

    private Transition() {
    }

    /** @param royaume royaume atteint (2..14) */
    public static float duree(int royaume) {
        return DUREES[royaume - 2];
    }

    /**
     * Joue la transition chez le joueur et ceux qui le voient, et le protège jusqu'à la fin.
     *
     * @param attente ticks avant que l'animation ne commence : elle attend la fin de la Tribulation à l'écran
     */
    public static void jouer(ServerPlayer player, int royaume, int attente) {
        PROTEGES.put(player.getUUID(), player.server.getTickCount() + attente + Math.round(20 * duree(royaume)) + MARGE);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
            new PerceePayload(player.getId(), royaume, player.getRandom().nextLong()));
    }

    public static boolean protege(ServerPlayer player) {
        Integer fin = PROTEGES.get(player.getUUID());
        return fin != null && player.server.getTickCount() < fin;
    }

    /** Le vide, {@code /kill} et une nouvelle Tribulation passent outre. */
    @SubscribeEvent
    public static void onDegats(EntityInvulnerabilityCheckEvent event) {
        DamageSource source = event.getSource();
        if (event.getEntity() instanceof ServerPlayer player && protege(player)
            && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(EpreuveTribulation.DEGATS)) {
            event.setInvulnerable(true);
        }
    }

    @SubscribeEvent
    public static void onAttaque(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != event.getEntity()) {
            PROTEGES.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onMort(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PROTEGES.remove(player.getUUID());
        }
    }

    /** L'animation s'arrête elle aussi au changement de dimension. */
    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        PROTEGES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDeconnexion(PlayerEvent.PlayerLoggedOutEvent event) {
        PROTEGES.remove(event.getEntity().getUUID());
    }
}
