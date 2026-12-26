package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.fusion.FusionLink;
import net.ctd.ctdmod.tribulation.EpreuveTribulation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Applies {@link CelestialShieldEffect} to lightning. Overlapping shields do not add up: the strongest one counts. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class CelestialShieldHandler {
    private CelestialShieldHandler() {
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getSource().is(DamageTypeTags.IS_LIGHTNING)) {
            return;
        }
        ActiveFormation best = null;
        float bestAbsorption = 0;
        for (ActiveFormation formation : Lingering.formationsOver(player)) {
            if (formation.formation().effect() instanceof CelestialShieldEffect effect
                    && effect.absorptionOf(formation) > bestAbsorption) {
                best = formation;
                bestAbsorption = effect.absorptionOf(formation);
            }
        }
        if (best != null) {
            float absorbed = event.getAmount() * bestAbsorption;
            event.setAmount(event.getAmount() - absorbed);
            onAbsorbed(best, player, absorbed, event.getSource().is(EpreuveTribulation.DEGATS));
        }
    }

    /** Only with a rune for it. The strongest shield counts, as for lightning. */
    @SubscribeEvent
    public static void onExplosion(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            return;
        }
        float factor = 1;
        for (ActiveFormation formation : Lingering.formationsOver(player)) {
            if (formation.formation().effect() instanceof CelestialShieldEffect effect) {
                factor = Math.min(factor, effect.explosionFactorOf(formation));
            }
        }
        event.setAmount(event.getAmount() * factor);
    }

    private static void onAbsorbed(ActiveFormation formation, ServerPlayer player, float absorbed,
            boolean isTribulation) {
        CelestialShieldEffect effect = (CelestialShieldEffect) formation.formation().effect();
        CelestialShieldEffect.Power power = effect.powerOf(formation);
        formation.showHit();
        FusionLink.tell(formation, (fusion, level) ->
                fusion.onAbsorbed(level, player.position().add(0, player.getBbHeight(), 0)));
        // Storms give nothing: anyone can call lightning again and again
        if (isTribulation) {
            formation.teachOwner(effect.xpPerHit());
            float fullQi = player.getData(CTDAttachments.CULTIVATION).maxQi();
            CultivationUtil.modifyQi(player, absorbed * power.qiPerDamage() * fullQi);
        }
        if (player.getRandom().nextFloat() < effect.breakChanceOf(formation)) {
            formation.shatter();
            player.displayClientMessage(Component.translatable("message.ctdmod.formation.shield_broken"), true);
        }
    }
}
