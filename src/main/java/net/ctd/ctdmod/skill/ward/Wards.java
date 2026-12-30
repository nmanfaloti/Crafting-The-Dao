package net.ctd.ctdmod.skill.ward;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Posture;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The {@link Ward}s of each player. They work around the fight, that knows nothing of them: before it judges a blow, then after. On the
 * server only.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Wards {
    /** What no ward holds back: the void, hunger, what is already inside a body. */
    public static final TagKey<DamageType> PASSES = TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "passes_wards"));

    /** Above this, the game would not let whoever was just hurt be hurt again. */
    private static final int SPARED = 10;
    /** The posture someone is given while a blow is judged: enough not to be broken by it, with room for what a deflection gives back. */
    private static final float LENT = Posture.MAX - 10;
    /** So little posture that any loss breaks. */
    private static final float NOTHING = 0.01f;

    private static final Map<ServerPlayer, List<Ward>> WARDS = new WeakHashMap<>();
    /** The true posture of those a blow is on its way to. */
    private static final Map<ServerPlayer, Float> JUDGED = new HashMap<>();

    private Wards() {
    }

    public static void raise(ServerPlayer body, Ward ward) {
        List<Ward> others = WARDS.getOrDefault(body, List.of());
        WARDS.put(body, java.util.stream.Stream.concat(others.stream(), java.util.stream.Stream.of(ward)).toList());
    }

    public static void drop(ServerPlayer body, Ward ward) {
        List<Ward> left = WARDS.getOrDefault(body, List.of()).stream().filter(other -> other != ward).toList();
        if (left.isEmpty()) {
            WARDS.remove(body);
        } else {
            WARDS.put(body, left);
        }
    }

    private static List<Ward> of(LivingEntity body) {
        return WARDS.isEmpty() || !(body instanceof ServerPlayer) ? List.of() : WARDS.getOrDefault(body, List.of());
    }

    // ------------------------------------------------------------------ for the skills that touch without a blow of the game

    /** Whether a blow about to be given touches nothing. */
    public static boolean avoids(LivingEntity body, DamageSource source) {
        return of(body).stream().anyMatch(ward -> ward.avoids((ServerPlayer) body, source));
    }

    /** What someone loses of their posture, of this. */
    public static float yields(LivingEntity body, float posture) {
        return posture * share(of(body));
    }

    /** Whether a hand that touches someone leaves nothing in their body. */
    public static boolean keepsOut(LivingEntity body) {
        return of(body).stream().anyMatch(Ward::keepsOut);
    }

    private static float share(List<Ward> wards) {
        return (float) wards.stream().mapToDouble(Ward::yields).reduce(1, (a, b) -> a * b);
    }

    // ------------------------------------------------------------------ the blows

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onBlow(LivingIncomingDamageEvent event) {
        if (event.getAmount() > 0 && avoids(event.getEntity(), event.getSource())) {
            event.setCanceled(true);
        }
    }

    /** The fight is about to take from their posture: it is given another one meanwhile. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void beforeJudged(LivingIncomingDamageEvent event) {
        List<Ward> wards = of(event.getEntity());
        Fighter fighter = wards.isEmpty() || share(wards) >= 1 ? null : Fighter.of(event.getEntity());
        if (fighter != null && !fighter.isBroken() && JUDGED.putIfAbsent((ServerPlayer) event.getEntity(), fighter.posture().value()) == null) {
            fighter.posture().set(LENT);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    static void afterJudged(LivingIncomingDamageEvent event) {
        List<Ward> wards = of(event.getEntity());
        if (wards.isEmpty() || !(event.getEntity() instanceof ServerPlayer body)) {
            return;
        }
        Float before = JUDGED.remove(body);
        if (before != null) {
            settle(Fighter.of(body), before, share(wards));
        }
        if (event.isCanceled() || event.getSource().is(PASSES)) {
            return;
        }
        boolean counts = body.invulnerableTime <= SPARED || event.getSource().is(DamageTypeTags.BYPASSES_COOLDOWN);
        for (Ward ward : wards) {
            event.setAmount(ward.suffers(body, event.getSource(), event.getAmount(), counts));
        }
    }

    /** Their own posture again, less the share of the loss that is still theirs. */
    private static void settle(Fighter fighter, float before, float share) {
        float change = fighter.posture().value() - LENT;
        float now = before + (change < 0 ? change * share : change);
        fighter.posture().set(Math.max(now, NOTHING));
        if (now <= 0) {
            fighter.losePosture(1);
        }
    }
}
