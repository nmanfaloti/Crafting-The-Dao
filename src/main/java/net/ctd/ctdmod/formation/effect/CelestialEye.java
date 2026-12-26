package net.ctd.ctdmod.formation.effect;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.rune.effect.HighlightVisitorsEffect;
import net.ctd.ctdmod.formation.rune.effect.ShowHeldItemEffect;
import net.ctd.ctdmod.formation.rune.effect.TellStayEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Who is in the zone of a running {@link CelestialEyeEffect}. */
final class CelestialEye implements FormationTicker {
    /** Ticks between two looks at the zone. */
    private static final int CHECK_INTERVAL = 10;
    /** An invisible enemy stays revealed this long after the last look. */
    private static final int REVEAL_TICKS = 2 * CHECK_INTERVAL;
    private static final int TICKS_PER_SECOND = 20;
    private static final int SECONDS_PER_MINUTE = 60;
    private static final String KEY = "message.ctdmod.celestial_eye.";

    private final ActiveFormation formation;
    private final CelestialEyeEffect effect;
    private Set<LivingEntity> inside = Set.of();
    /** When the players who were noticed entered. */
    private final Map<Player, Long> stays = new HashMap<>();
    private final AlertMemory recentVisits = new AlertMemory();

    CelestialEye(ActiveFormation formation, CelestialEyeEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        if (level.getGameTime() % CHECK_INTERVAL != 0) {
            return;
        }
        List<LivingEntity> living = CelestialEyeEffect.livingIn(formation);
        Set<LivingEntity> visitors = new HashSet<>(CelestialEyeEffect.targetsAmong(formation, living));
        for (LivingEntity visitor : visitors) {
            if (!inside.contains(visitor)) {
                onEnter(level, visitor);
            }
        }
        inside = visitors;
        followStays(level);
        for (LivingEntity enemy : CelestialEyeEffect.hiddenAmong(formation, living)) {
            FormationSight.reveal(formation, enemy, REVEAL_TICKS);
        }
    }

    /** Tells how long those who left stayed, if the runes do it. */
    private void followStays(ServerLevel level) {
        stays.entrySet().removeIf(stay -> {
            boolean left = !inside.contains(stay.getKey());
            if (left && formation.runes().effects(TellStayEffect.class).findAny().isPresent()) {
                long seconds = (level.getGameTime() - stay.getValue()) / TICKS_PER_SECOND;
                Component message = Component.translatable(KEY + "left", stay.getKey().getName(),
                        seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE);
                OwnerAlert.listenersOf(formation).forEach(listener -> listener.sendSystemMessage(message));
            }
            return left;
        });
    }

    private void onEnter(ServerLevel level, LivingEntity visitor) {
        // The monsters of a kind are told about together
        String id = visitor instanceof Player ? visitor.getStringUUID()
                : EntityType.getKey(visitor.getType()).toString();
        long time = level.getGameTime();
        int kept = effect.visitsKept(formation);
        if (recentVisits.startAlert(id, time)) {
            if (kept > 0) {
                new Visit(visitor.getName(), time).saveTo(formation, kept);
            }
            if (visitor instanceof Player player) {
                stays.put(player, time);
            }
        }
        OwnerAlert.listenersOf(formation).stream()
                .filter(listener -> listener.getData(CTDAttachments.EYE_ALERTS).startAlert(id, time))
                .forEach(listener -> warn(listener, visitor));
        formation.runes().effects(HighlightVisitorsEffect.class).forEach(applied -> FormationSight.highlight(formation,
                visitor, Math.round(applied.effect().seconds() * applied.strength() * 20)));
    }

    private void warn(ServerPlayer listener, LivingEntity visitor) {
        MutableComponent message = Component.translatable(KEY + "entered", visitor.getName(),
                OwnerAlert.placeOf(visitor));
        if (formation.runes().effects(ShowHeldItemEffect.class).findAny().isPresent()) {
            ItemStack held = visitor.getMainHandItem();
            message.append(" ").append(held.isEmpty() ? Component.translatable(KEY + "empty_hand")
                    : Component.translatable(KEY + "holds", held.getDisplayName()));
        }
        OwnerAlert.send(listener, message);
        formation.onUsed();
    }
}
