package net.ctd.ctdmod.village.murim.duel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.notable.Notable;
import net.ctd.ctdmod.village.murim.post.Posts;
import net.ctd.ctdmod.village.murim.talk.Acquaintances;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The friendly duels that go on: one at a time in each dojo. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Duels {
    /** How far from the walls of the dojo one is still there. */
    private static final int NEAR = 3;
    private static final int MINUTE = 1200;
    private static final List<Duel> NOW = new ArrayList<>();

    private Duels() {
    }

    /** Why this one does not accept now. */
    public static Optional<Component> refusal(ServerLevel level, Village village, WanderingCultivator rival, ServerPlayer player) {
        DuelRules rules = VillageLife.of(level.registryAccess()).duel();
        long rested = Acquaintances.of(rival).rested() - level.getGameTime();
        if (Posts.dojo(village).filter(dojo -> dojo.distance(rival.blockPosition()) <= NEAR).isEmpty() || Duel.court(level, village).isEmpty()) {
            return Optional.of(Component.translatable("duel.ctdmod.not_there"));
        }
        if (!rules.isTime(Notable.time(level))) {
            return Optional.of(Component.translatable("duel.ctdmod.not_now"));
        }
        if (rested > 0) {
            return Optional.of(Component.translatable("duel.ctdmod.rests", (rested + MINUTE - 1) / MINUTE));
        }
        if (NOW.stream().anyMatch(duel -> duel.village() == village || duel.has(player)) || !village.watch().foes().isEmpty()) {
            return Optional.of(Component.translatable("duel.ctdmod.busy"));
        }
        return player.getHealth() <= rules.left() ? Optional.of(Component.translatable("duel.ctdmod.hurt")) : Optional.empty();
    }

    /** Unless something changed since they were asked. */
    public static boolean begin(ServerLevel level, Village village, WanderingCultivator rival, ServerPlayer player) {
        Optional<List<BlockPos>> court = Duel.court(level, village);
        if (court.isEmpty() || refusal(level, village, rival, player).isPresent()) {
            return false;
        }
        NOW.add(new Duel(level, village, rival, player, VillageLife.of(level.registryAccess()).duel(), court.get()));
        return true;
    }

    private static Optional<Duel> of(@Nullable Entity one) {
        return one instanceof LivingEntity body ? NOW.stream().filter(duel -> duel.has(body)).findFirst() : Optional.empty();
    }

    /** Nobody of the village stays between them. @return where to look on, if this place is in a court where two fight */
    public static Optional<BlockPos> aside(Village village, BlockPos place) {
        return NOW.stream().filter(duel -> duel.village() == village && duel.isIn(place)).findFirst().map(duel -> duel.aside(place));
    }

    /** They have no other duty then, and what they do is no danger for the village. */
    public static boolean isBusy(LivingEntity one) {
        return of(one).isPresent();
    }

    /** Whoever struck: a beast or a weapon is that of its master. */
    @Nullable
    private static LivingEntity whose(@Nullable Entity one) {
        if (one instanceof OwnableEntity owned && owned.getOwner() != null) {
            return owned.getOwner();
        }
        return one instanceof LivingEntity body ? body : null;
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        NOW.removeIf(duel -> !duel.tick());
    }

    /** They hurt each other only while they fight; anyone else ends it. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onAttack(LivingIncomingDamageEvent event) {
        LivingEntity striker = whose(event.getSource().getEntity());
        // A blow that goes astray hurts none of those who look on
        if (of(striker).filter(duel -> duel.isFight() && !duel.has(event.getEntity())).isPresent() && Villages.enrolled(event.getEntity()).isPresent()) {
            event.setCanceled(true);
            return;
        }
        of(event.getEntity()).ifPresent(duel -> {
            if (duel.isBetween(event.getEntity(), striker)) {
                if (!duel.isFight()) {
                    event.setCanceled(true);
                }
            } else if (striker != null && striker != event.getEntity()) {
                duel.interrupt();
            }
        });
    }

    /** The blow too many is held back. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity one = event.getEntity();
        of(one).filter(Duel::isFight).filter(duel -> !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)).ifPresent(duel -> {
            float most = one.getHealth() - duel.left();
            if (event.getNewDamage() >= most) {
                event.setNewDamage(Math.max(0, most));
                duel.lose(one);
            }
        });
    }

    /** Something may take life without a blow. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onDeath(LivingDeathEvent event) {
        LivingEntity one = event.getEntity();
        of(one).filter(Duel::isFight).filter(duel -> !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)).ifPresent(duel -> {
            event.setCanceled(true);
            one.setHealth(duel.left());
            duel.lose(one);
        });
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        NOW.clear();
    }
}
