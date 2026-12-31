package net.ctd.ctdmod.tribulation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationEvent;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.network.FinTribulationPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * L'Épreuve du Tonnerre, côté serveur : dégâts des éclairs, réussite et échec.
 * <p>
 * Mourir pendant l'épreuve, quelle qu'en soit la cause, ramène le joueur au dernier palier du royaume précédent.
 * Se déconnecter n'y échappe pas : l'épreuve recommence à la connexion suivante.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class EpreuveTribulation {

    /** Dégâts de la foudre céleste : réduits par l'armure, mais pas par le délai d'invulnérabilité. */
    public static final ResourceKey<DamageType> DEGATS =
        ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "tribulation"));

    /** Dégâts totaux (avant armure) pour entrer dans le royaume 2, puis supplément par royaume. */
    private static final float DEGATS_BASE = 14;
    private static final float DEGATS_PAR_ROYAUME = 3;

    /** Part des dégâts totaux réservée au châtiment final ; le reste est réparti entre les éclairs. */
    private static final float PART_CHATIMENT = .4F;

    /** Répit après une connexion, le temps que le monde s'affiche. */
    private static final int REPIT_CONNEXION = 100;

    /** Ticks écoulés de chaque épreuve en cours (négatif pendant le répit). */
    private static final Map<UUID, Integer> EN_COURS = new HashMap<>();

    private EpreuveTribulation() {
    }

    /** Commence l'épreuve pour le royaume actuel du joueur ; sans effet si une épreuve est déjà en cours. */
    public static void commencer(ServerPlayer player) {
        commencer(player, CultivationTier.getTierIndexFromSublevel(player.getData(CTDAttachments.CULTIVATION).level()));
    }

    /**
     * Commence l'épreuve ; sans effet si une épreuve est déjà en cours.
     *
     * @param royaume royaume (1..14) dont le joueur force l'entrée, perdu en cas d'échec
     */
    public static void commencer(ServerPlayer player, int royaume) {
        if (EN_COURS.putIfAbsent(player.getUUID(), 0) == null) {
            player.setData(CTDAttachments.TRIBULATION, royaume);
        }
    }

    public static boolean estEnCours(ServerPlayer player) {
        return EN_COURS.containsKey(player.getUUID());
    }

    /** Interrompt l'épreuve sans réussite ni échec, et arrête l'effet visuel. */
    public static void annuler(ServerPlayer player) {
        player.removeData(CTDAttachments.TRIBULATION);
        TribulationBlessing.consume(player);
        if (EN_COURS.remove(player.getUUID()) != null) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new FinTribulationPayload(player.getId()));
        }
    }

    /** Dégâts totaux de l'épreuve avant armure : 14 au royaume 2, 50 au royaume 14. */
    public static float degatsTotaux(int royaume) {
        return DEGATS_BASE + DEGATS_PAR_ROYAUME * Math.max(0, royaume - 2);
    }

    /** Les mêmes, à la mesure d'un corps que la cultivation a renforcé : l'épreuve reste aussi dure qu'avec la vie d'un mortel. */
    public static float degatsPour(ServerPlayer player, int royaume) {
        return degatsTotaux(royaume) * player.getMaxHealth() / (float) player.getAttributeBaseValue(Attributes.MAX_HEALTH);
    }

    /** La Tribulation céleste garde l'entrée d'un seul royaume ; les autres n'ont que leur transition. */
    @SubscribeEvent
    public static void onRoyaumeAtteint(CultivationEvent.RoyaumeAtteint event) {
        if (event.getRoyaume() == CultivationSettings.TIER_TRIBULATION) {
            commencer(event.getJoueur(), event.getRoyaume());
        } else {
            Transition.jouer(event.getJoueur(), event.getRoyaume(), 0);
        }
    }

    @SubscribeEvent
    public static void onReinitialisee(CultivationEvent.Reinitialisee event) {
        annuler(event.getJoueur());
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Integer tick = EN_COURS.get(player.getUUID());
        if (tick == null || !player.isAlive()) {
            return;
        }
        EN_COURS.put(player.getUUID(), tick + 1);

        float total = degatsPour(player, player.getData(CTDAttachments.TRIBULATION));
        if (tick == 0) {
            Tribulation.declencher(player);
        } else if (tick == Tribulation.TICK_CHATIMENT) {
            frapper(player, total * PART_CHATIMENT);
            // Une mort a déjà mis fin à l'épreuve dans onDeath.
            if (EN_COURS.remove(player.getUUID()) != null) {
                int royaume = player.getData(CTDAttachments.TRIBULATION);
                // la commande la lance aussi sur un mortel, qui n'est entré dans aucun royaume
                if (royaume >= 2) {
                    Transition.jouer(player, royaume, Tribulation.DUREE_TICKS - tick);
                }
                player.removeData(CTDAttachments.TRIBULATION);
                TribulationBlessing.consume(player);
                player.displayClientMessage(Component.translatable("message.ctdmod.tribulation.success"), false);
            }
        } else {
            for (int eclair : Tribulation.ECLAIRS_FRAPPANTS) {
                if (Tribulation.TICKS_FOUDRE[eclair] == tick) {
                    frapper(player, total * (1 - PART_CHATIMENT) / Tribulation.ECLAIRS_FRAPPANTS.length);
                }
            }
        }
    }

    /** Les bénédictions des pilules (Protection Céleste, Percée) réduisent ou annulent le coup. */
    private static void frapper(ServerPlayer player, float degats) {
        float subis = TribulationBlessing.strike(player, degats);
        if (subis > 0) {
            player.hurt(player.damageSources().source(DEGATS), subis);
        }
    }

    /** En dernier, pour ne pas punir une mort annulée par un autre mod. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && estEnCours(player)) {
            int royaume = player.getData(CTDAttachments.TRIBULATION);
            annuler(player);
            CultivationUtil.setNiveau(player, Math.max(1, (royaume - 1) * CultivationSettings.PALIERS_PER_TIER));
            player.displayClientMessage(Component.translatable("message.ctdmod.tribulation.failure"), false);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(CTDAttachments.TRIBULATION)) {
            EN_COURS.put(player.getUUID(), -REPIT_CONNEXION);
            player.displayClientMessage(Component.translatable("message.ctdmod.tribulation.resume"), false);
        }
    }

    /** La donnée du joueur est conservée : elle relancera l'épreuve à la prochaine connexion. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && EN_COURS.remove(player.getUUID()) != null) {
            PacketDistributor.sendToPlayersTrackingEntity(player, new FinTribulationPayload(player.getId()));
        }
    }
}
