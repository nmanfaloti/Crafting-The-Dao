package net.ctd.ctdmod.pouvoir;

import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.ExecutionAction;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.formation.effect.FormationBolt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Tribulation Transcendence : un coup critique qui blesse peut attirer un éclair sur sa cible. Une exécution compte
 * comme un coup critique.
 * <p>
 * L'éclair tombe à la fin du tick : il ne se mêle pas au coup qui l'attire. Il n'allume pas de feu.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class FoudreDivine {

    /** Chance qu'un coup critique attire la foudre. */
    public static final float CHANCE = .3F;
    /** Avant l'armure et les protections contre la foudre. */
    public static final float DEGATS = 8;
    /** Entre joueurs, une exécution laisse un demi-cœur : l'éclair aussi. */
    private static final float VIE_LAISSEE = 1;

    private record Eclair(LivingEntity cible, boolean epargne) {
    }

    /** Le dernier coup critique porté, jusqu'à ce qu'il blesse. Un autre coup l'efface. */
    private static Entity frappeur;
    private static Entity cible;

    private static final List<Eclair> A_TOMBER = new ArrayList<>();

    private FoudreDivine() {
    }

    /** Lancé à chaque coup d'un joueur, critique ou non. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCoup(CriticalHitEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            boolean critique = event.isCriticalHit() || execute(player);
            frappeur = critique ? player : null;
            cible = critique ? event.getTarget() : null;
        }
    }

    @SubscribeEvent
    public static void onBlessure(LivingDamageEvent.Post event) {
        if (cible == null || event.getEntity() != cible || event.getSource().getDirectEntity() != frappeur
            || event.getNewDamage() <= 0) {
            return;
        }
        ServerPlayer player = (ServerPlayer) frappeur;
        frappeur = null;
        cible = null;
        if (Pouvoirs.aAtteint(player, CultivationTier.TRIBULATION_TRANSCENDENCE) && player.getRandom().nextFloat() < CHANCE) {
            A_TOMBER.add(new Eclair(event.getEntity(), execute(player) && event.getEntity() instanceof Player));
        }
    }

    private static boolean execute(ServerPlayer player) {
        Fighter fighter = Fighter.of(player);
        return fighter.landing() != null && fighter.action() instanceof ExecutionAction;
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        frappeur = null;
        cible = null;
        if (!A_TOMBER.isEmpty()) {
            List<Eclair> eclairs = List.copyOf(A_TOMBER);
            A_TOMBER.clear();
            eclairs.forEach(FoudreDivine::tomber);
        }
    }

    @SubscribeEvent
    public static void onArret(ServerStoppedEvent event) {
        frappeur = null;
        cible = null;
        A_TOMBER.clear();
    }

    private static void tomber(Eclair eclair) {
        LivingEntity cible = eclair.cible();
        if (!(cible.level() instanceof ServerLevel level)) {
            return;
        }
        FormationBolt.show(level, cible.position());
        float degats = eclair.epargne() ? Math.min(DEGATS, cible.getHealth() - VIE_LAISSEE) : DEGATS;
        if (cible.isAlive() && degats > 0) {
            // Le coup vient de blesser : sans cela, le jeu épargnerait la cible.
            cible.invulnerableTime = 0;
            cible.hurt(level.damageSources().source(DamageTypes.LIGHTNING_BOLT), degats);
        }
    }
}
