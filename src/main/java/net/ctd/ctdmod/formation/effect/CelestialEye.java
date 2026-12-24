package net.ctd.ctdmod.formation.effect;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.HighlightVisitorsEffect;
import net.ctd.ctdmod.formation.rune.effect.ShowHeldItemEffect;
import net.ctd.ctdmod.formation.rune.effect.WatchMonstersEffect;
import net.ctd.ctdmod.formation.teleportation.TeleportationInsight;
import net.ctd.ctdmod.network.SightPayload;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Who is in the zone of a running {@link CelestialEyeEffect}. */
final class CelestialEye implements FormationTicker {
    /** Ticks between two looks at the zone. */
    private static final int CHECK_INTERVAL = 10;
    /** An invisible enemy stays revealed this long after the last look. */
    private static final int REVEAL_TICKS = 2 * CHECK_INTERVAL;
    /** The friends farther than this from the centre cannot see the enemies of the zone. */
    private static final double SIGHT_DISTANCE = 160;
    private static final String KEY = "message.ctdmod.celestial_eye.";

    private final ActiveFormation formation;
    private final CelestialEyeEffect effect;
    private Set<LivingEntity> inside = Set.of();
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
        FormationShape zone = watchedZone();
        Set<LivingEntity> visitors = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (zone.contains(player.position()) && FormationFriends.isIntruder(formation, player)) {
                visitors.add(player);
            }
        }
        if (formation.runes().effects(WatchMonstersEffect.class).findAny().isPresent()) {
            visitors.addAll(FormationFriends.livingIn(formation, zone, CelestialEye::isDangerous));
        }
        for (LivingEntity visitor : visitors) {
            if (!inside.contains(visitor)) {
                onEnter(level, visitor);
            }
        }
        inside = visitors;
        List<LivingEntity> hidden = FormationFriends.livingIn(formation, zone, entity -> entity.isInvisible()
                && (FormationFriends.isIntruder(formation, entity) || FormationFriends.isEnemy(formation, entity)));
        for (LivingEntity enemy : hidden) {
            show(enemy, SightPayload.Sight.REVEALED, REVEAL_TICKS);
        }
    }

    /** The zone of the formation, larger with some runes. */
    private FormationShape watchedZone() {
        FormationShape shape = formation.shape();
        return new FormationShape(shape.core(),
                Math.round(shape.radius() * formation.runes().change(RuneValues.WATCH_RADIUS, 1, 1)));
    }

    private static boolean isDangerous(LivingEntity entity) {
        return entity instanceof Raider || GravityFieldEffect.isBoss(entity);
    }

    private void onEnter(ServerLevel level, LivingEntity visitor) {
        // The monsters of a kind are told about together
        String id = visitor instanceof Player ? visitor.getStringUUID()
                : EntityType.getKey(visitor.getType()).toString();
        long time = level.getGameTime();
        int kept = effect.visitsKept(formation);
        if (recentVisits.startAlert(id, time) && kept > 0) {
            new Visit(visitor.getName(), time).saveTo(formation, kept);
        }
        formation.onlineOwner()
                .filter(owner -> owner.getData(CTDAttachments.EYE_ALERTS).startAlert(id, time))
                .ifPresent(owner -> warn(owner, visitor));
        formation.runes().effects(HighlightVisitorsEffect.class).forEach(applied -> show(visitor,
                SightPayload.Sight.HIGHLIGHTED, Math.round(applied.effect().seconds() * applied.strength() * 20)));
    }

    private void warn(ServerPlayer owner, LivingEntity visitor) {
        MutableComponent message = Component.translatable(KEY + "entered", visitor.getName(),
                TeleportationInsight.placeName(GlobalPos.of(visitor.level().dimension(), visitor.blockPosition())));
        if (formation.runes().effects(ShowHeldItemEffect.class).findAny().isPresent()) {
            ItemStack held = visitor.getMainHandItem();
            message.append(" ").append(held.isEmpty() ? Component.translatable(KEY + "empty_hand")
                    : Component.translatable(KEY + "holds", held.getDisplayName()));
        }
        owner.sendSystemMessage(message);
        owner.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 1f);
        formation.onUsed();
    }

    /** Only the friends see it. */
    private void show(LivingEntity entity, SightPayload.Sight sight, int ticks) {
        SightPayload payload = new SightPayload(entity.getId(), sight, ticks);
        for (ServerPlayer friend : FormationFriends.friendlyPlayers(formation)) {
            if (friend.position().closerThan(formation.shape().core().getCenter(), SIGHT_DISTANCE)) {
                PacketDistributor.sendToPlayer(friend, payload);
            }
        }
    }
}
