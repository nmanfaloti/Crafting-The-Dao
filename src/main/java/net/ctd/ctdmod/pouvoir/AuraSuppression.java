package net.ctd.ctdmod.pouvoir;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.FlameTargets;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.formation.guest.Invitations;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Dao Refinement : autour du joueur, ses ennemis sont ralentis et frappent moins fort, et la réserve de Qi de ses alliés
 * se remplit plus vite. Deux auras au même endroit ne s'ajoutent pas.
 * <p>
 * Les alliés sont les joueurs de son équipe et ses invités (ceux de ses formations). Un autre joueur n'est un ennemi
 * que pendant un combat avec lui : l'aura ne gêne pas les passants.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class AuraSuppression {

    /** En blocs, dans toutes les directions. */
    public static final double RAYON = 15;
    /** Part des dégâts que les ennemis font encore. */
    public static final float DEGATS_ENNEMIS = .7F;
    /** Vitesse de recharge ajoutée aux alliés, en parts de la vitesse au repos. */
    public static final float RECHARGE_ALLIES = 1;

    /** Ticks entre deux passages de l'aura. */
    private static final int BATTEMENT = 20;
    /** Le ralentissement tient jusqu'au passage suivant, et s'arrête vite en sortant. */
    private static final int LENTEUR_TICKS = 2 * BATTEMENT;
    /** Ticks pendant lesquels un joueur que l'on a frappé reste un ennemi. */
    private static final int RANCUNE = 200;

    private AuraSuppression() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % BATTEMENT == 0 && player.isAlive()) {
            battre(player);
        }
    }

    /** Ce que l'aura fait en un passage : le joueur ralentit ses ennemis, et reçoit l'aide d'un allié. */
    public static void battre(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (rayonne(player)) {
            level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RAYON), proche -> supprime(player, proche))
                .forEach(ennemi -> ennemi.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LENTEUR_TICKS, 0, true, true), player));
        }
        if (level.players().stream().anyMatch(autre -> rayonne(autre) && autre.closerThan(player, RAYON) && estAllie(autre, player))) {
            ReserveQi.aider(player, BATTEMENT * RECHARGE_ALLIES);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attaquant
            && attaquant.level() instanceof ServerLevel level
            && level.players().stream().anyMatch(player -> rayonne(player) && supprime(player, attaquant))) {
            event.setAmount(event.getAmount() * DEGATS_ENNEMIS);
        }
    }

    private static boolean rayonne(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && Pouvoirs.aAtteint(player, CultivationTier.DAO_REFINEMENT);
    }

    private static boolean supprime(ServerPlayer player, LivingEntity autre) {
        return autre.closerThan(player, RAYON) && FlameTargets.isFoe(player, autre)
            && (!(autre instanceof Player joueur) || !estAllie(player, joueur) && seBattent(player, joueur));
    }

    private static boolean estAllie(ServerPlayer player, Player autre) {
        return autre != player && (player.isAlliedTo(autre) || Invitations.isGuestOf(autre, player.getUUID()));
    }

    private static boolean seBattent(ServerPlayer player, Player autre) {
        return player.getLastHurtByMob() == autre
            || player.getLastHurtMob() == autre && player.tickCount - player.getLastHurtMobTimestamp() < RANCUNE;
    }
}
