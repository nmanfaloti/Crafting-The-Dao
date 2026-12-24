package net.ctd.ctdmod.pouvoir;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.tribulation.EpreuveTribulation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Nascent Soul : à la mort, l'âme naissante ramène le joueur dans son corps, puis se repose un cycle.
 * <p>
 * Elle ne peut rien contre le vide, {@code /kill} et la Tribulation. Un Totem d'immortalité en main sert avant elle.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class AmeNaissante {

    /** Repos de l'âme, en ticks : un cycle jour-nuit (20 min). Dormir ne l'abrège pas. */
    public static final int REPOS = 24000;

    /** Part de la vie maximale rendue au joueur. */
    private static final float VIE_RENDUE = .5F;

    /** Répit pour s'éloigner du danger, en ticks. */
    private static final int INVULNERABILITE = 60;
    private static final int RESISTANCE_FEU = 200;

    /** Intervalle entre deux vérifications du repos, en ticks. */
    private static final int VERIFICATION = 20;

    private AmeNaissante() {
    }

    public static boolean estPrete(ServerPlayer player) {
        return Pouvoirs.aAtteint(player, CultivationTier.NASCENT_SOUL) && !player.hasData(CTDAttachments.REPOS_AME);
    }

    /** En premier : une mort évitée ne doit ni punir le joueur ni lui retirer quoi que ce soit. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMort(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
            && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            && !EpreuveTribulation.estEnCours(player)
            && estPrete(player)) {
            event.setCanceled(true);
            revenir(player);
        }
    }

    private static void revenir(ServerPlayer player) {
        player.setData(CTDAttachments.REPOS_AME, maintenant(player) + REPOS);
        player.setHealth(player.getMaxHealth() * VIE_RENDUE);
        player.clearFire();
        player.removeEffectsCuredBy(EffectCures.PROTECTED_BY_TOTEM);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, INVULNERABILITE, 4, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, RESISTANCE_FEU, 0, false, false, true));

        // L'âme jaillit du corps, puis y revient.
        ServerLevel level = player.serverLevel();
        double y = player.getY() + player.getBbHeight() * .55;
        level.sendParticles(CTDParticles.QI_GLINT.get(), player.getX(), y, player.getZ(), 50, .4, .6, .4, .12);
        level.sendParticles(CTDParticles.QI_ABSORB.get(), player.getX(), y, player.getZ(), 90, .05, .1, .05, 1.8);
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, .7F, 1.3F);
        player.displayClientMessage(Component.translatable("message.ctdmod.ame.sauve"), false);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player
            && player.tickCount % VERIFICATION == 0
            && player.hasData(CTDAttachments.REPOS_AME)
            && maintenant(player) >= player.getData(CTDAttachments.REPOS_AME)) {
            player.removeData(CTDAttachments.REPOS_AME);
            if (estPrete(player)) {
                player.displayClientMessage(Component.translatable("message.ctdmod.ame.prete"), true);
            }
        }
    }

    private static long maintenant(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }
}
