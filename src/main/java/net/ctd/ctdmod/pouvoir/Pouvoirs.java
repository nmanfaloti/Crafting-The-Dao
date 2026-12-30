package net.ctd.ctdmod.pouvoir;

import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationEvent;
import net.ctd.ctdmod.data.CultivationTier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Pouvoirs passifs des royaumes ; un pouvoir acquis reste actif dans les royaumes suivants.
 * <p>
 * La Sagesse Terrestre (Golden Core) est un affichage : voir {@code client.SagesseTerrestre}. La survie à la mort
 * (Nascent Soul) est dans {@link AmeNaissante}. Ceux qui ont une touche : {@link InventaireAme} (Soul Formation) et
 * {@link PasEspace} (Grand Ascension). Puis {@link FoudreDivine} (Tribulation Transcendence) et {@link AuraSuppression}
 * (Dao Refinement).
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Pouvoirs {

    /** Body Refining : part des dégâts physiques encore subie. */
    private static final float DEGATS_SUBIS = .8F;

    /** Foundation Establishment : vitesses du saut boosté (saut normal : 0.42), en blocs par tick. */
    private static final double SAUT_HAUTEUR = .85;
    private static final double SAUT_ELAN = .5;

    /** Foundation Establishment : blocs de chute ignorés, pour retomber d'un saut boosté sans dégâts. */
    private static final float CHUTE_IGNOREE = 5;

    private Pouvoirs() {
    }

    /** Vrai si le joueur a atteint ce royaume. Valable des deux côtés, pour le joueur local côté client. */
    public static boolean aAtteint(Player player, CultivationTier royaume) {
        int niveau = player.getData(CTDAttachments.CULTIVATION).level();
        return CultivationTier.getTierIndexFromSublevel(niveau) >= royaume.getLevel();
    }

    /** Dégâts « physiques » : ceux que l'armure peut arrêter. */
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player
            && !event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)
            && aAtteint(player, CultivationTier.BODY_REFINING)) {
            event.setAmount(event.getAmount() * DEGATS_SUBIS);
        }
    }

    /** Accroupi + saut : bond haut, et vers l'avant si le joueur avance. Un saut simple reste normal. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player
            && player.isShiftKeyDown()
            && aAtteint(player, CultivationTier.FOUNDATION_ESTABLISHMENT)) {
            Vec3 v = player.getDeltaMovement();
            double elan = player.zza > 0 ? SAUT_ELAN : 0;
            float lacet = player.getYRot() * Mth.DEG_TO_RAD;
            player.setDeltaMovement(v.x - Mth.sin(lacet) * elan, Math.max(v.y, SAUT_HAUTEUR), v.z + Mth.cos(lacet) * elan);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && aAtteint(player, CultivationTier.FOUNDATION_ESTABLISHMENT)) {
            event.setDistance(Math.max(0, event.getDistance() - CHUTE_IGNOREE));
        }
    }

    /** Mahayana : aucun effet nuisible ne prend sur le joueur. */
    @SubscribeEvent
    public static void onEffet(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof Player player
            && estNuisible(event.getEffectInstance())
            && aAtteint(player, CultivationTier.MAHAYANA)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    /** Mahayana : les effets nuisibles déjà présents disparaissent en y entrant. */
    @SubscribeEvent
    public static void onRoyaumeAtteint(CultivationEvent.RoyaumeAtteint event) {
        ServerPlayer player = event.getJoueur();
        if (aAtteint(player, CultivationTier.MAHAYANA)) {
            List.copyOf(player.getActiveEffects()).stream()
                .filter(Pouvoirs::estNuisible)
                .forEach(effet -> player.removeEffect(effet.getEffect()));
        }
    }

    private static boolean estNuisible(MobEffectInstance effet) {
        return effet.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
    }
}
