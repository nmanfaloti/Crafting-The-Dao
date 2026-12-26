package net.ctd.ctdmod.formation;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import net.ctd.ctdmod.formation.guest.GuestLists;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.formation.guest.Invitations;
import net.ctd.ctdmod.formation.rune.effect.HideCircleEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Team;

/**
 * Tells the friends of a formation from its enemies, on the server. Friends are its owner, the players of their team,
 * their guests (see {@link GuestLists}), and the pets of all of them. Enemies are the monsters, whatever is
 * attacking a friend, and the other players where players may fight. Anything else is left alone.
 */
public final class FormationFriends {
    private FormationFriends() {
    }

    public static boolean isFriend(ActiveFormation formation, LivingEntity entity) {
        if (entity instanceof Player player) {
            return formation.canBeUsedBy(player) || isTeammate(formation, player)
                    || Invitations.isGuestOf(player, formation.owner());
        }
        return isTeammate(formation, entity) || entity instanceof OwnableEntity pet && isPetOfFriend(formation, pet);
    }

    /** Whether a player may do something the owner chooses for each guest. Works on both sides. */
    public static boolean hasRight(ActiveFormation formation, Player player, GuestRight right) {
        return formation.canBeUsedBy(player) || Invitations.rightsFrom(player, formation.owner())
                .orElseGet(() -> isTeammate(formation, player) ? GuestRight.USUAL : Set.of()).contains(right);
    }

    /** The same for what belongs to someone, away from their formations. On the server. */
    public static boolean hasRight(UUID owner, ServerPlayer player, GuestRight right) {
        return owner.equals(player.getUUID()) || Invitations.rightsFrom(player, owner)
                .orElseGet(() -> isTeammate(owner, player) ? GuestRight.USUAL : Set.of()).contains(right);
    }

    private static boolean isTeammate(UUID owner, ServerPlayer player) {
        Team team = player.getTeam();
        return team != null && Optional.ofNullable(player.server.getProfileCache()).flatMap(cache -> cache.get(owner))
                .filter(profile -> team.getPlayers().contains(profile.getName())).isPresent();
    }

    /** The same, telling the player if they may not. */
    public static boolean checkRight(ActiveFormation formation, ServerPlayer player, GuestRight right) {
        boolean allowed = hasRight(formation, player, right);
        if (!allowed) {
            FormationRunner.tell(player, refusal(formation, player));
        }
        return allowed;
    }

    /** Why a player may not do something. */
    public static Component refusal(ActiveFormation formation, Player player) {
        return Component.translatable("message.ctdmod.formation."
                + (isFriend(formation, player) ? "no_right" : "not_owner"));
    }

    /** Whether it is a player the formation does not know, whom it may watch. */
    public static boolean isIntruder(ActiveFormation formation, Entity entity) {
        return entity instanceof Player player && player.isAlive() && isStranger(formation, player);
    }

    /** Whether it is a player the formation does not know, even dead. */
    public static boolean isStranger(ActiveFormation formation, Player player) {
        return !player.isCreative() && !player.isSpectator() && !isFriend(formation, player);
    }

    /** Whether a player may see what the formation draws, which runes can hide from strangers. Works on both sides. */
    public static boolean seesCircle(ActiveFormation formation, Player player) {
        boolean isHidden = formation.look().hidesCircle() || formation.isCircleHiddenByProtector()
                || formation.runes().effects(HideCircleEffect.class).findAny().isPresent();
        return !isHidden || !isStranger(formation, player);
    }

    /** Whether the formation may attack it. */
    public static boolean isEnemy(ActiveFormation formation, LivingEntity entity) {
        return entity.isAlive() && isEnemyEvenDead(formation, entity);
    }

    /** Whether the formation could attack it, before it died. */
    public static boolean isEnemyEvenDead(ActiveFormation formation, LivingEntity entity) {
        if (entity instanceof Player player) {
            return player.getServer().isPvpAllowed() && isStranger(formation, player);
        }
        return isHostile(formation, entity) && !isFriend(formation, entity);
    }

    /** Whether it is a monster, or attacks a friend now, like a wolf that was hit. */
    private static boolean isHostile(ActiveFormation formation, LivingEntity entity) {
        return entity instanceof Enemy
                || entity instanceof Mob mob && mob.getTarget() != null && isFriend(formation, mob.getTarget());
    }

    /** The enemies in the zone of a formation. */
    public static List<LivingEntity> enemiesIn(ActiveFormation formation) {
        return livingIn(formation, formation.shape(), entity -> isEnemy(formation, entity));
    }

    /** The enemies within a distance of someone, also out of the zone. */
    public static List<LivingEntity> enemiesAround(ActiveFormation formation, LivingEntity center, float blocks) {
        return center.level().getEntitiesOfClass(LivingEntity.class, center.getBoundingBox().inflate(blocks),
                entity -> entity.closerThan(center, blocks) && isEnemy(formation, entity));
    }

    /** The same, but only those in the zone. */
    public static List<LivingEntity> enemiesInAround(ActiveFormation formation, LivingEntity center, float blocks) {
        return enemiesAround(formation, center, blocks).stream()
                .filter(enemy -> formation.shape().contains(enemy.position())).toList();
    }

    /** The living entities of a zone, which may be larger than the one of the formation. */
    public static List<LivingEntity> livingIn(ActiveFormation formation, Zone zone, Predicate<LivingEntity> filter) {
        return zone.entities(formation.level(), LivingEntity.class, filter);
    }

    /** The friends among the players of the dimension. */
    public static List<ServerPlayer> friendlyPlayers(ActiveFormation formation) {
        return ((ServerLevel) formation.level()).getPlayers(player -> isFriend(formation, player));
    }

    /** The friends among the living players of the zone. */
    public static List<ServerPlayer> friendsIn(ActiveFormation formation) {
        return ((ServerLevel) formation.level()).getPlayers(player -> player.isAlive()
                && formation.shape().contains(player.position()) && isFriend(formation, player));
    }

    /** Also works while the owner is offline. */
    private static boolean isTeammate(ActiveFormation formation, LivingEntity entity) {
        Team team = entity.getTeam();
        return team != null && team == entity.level().getScoreboard().getPlayersTeam(formation.ownerName());
    }

    private static boolean isPetOfFriend(ActiveFormation formation, OwnableEntity pet) {
        UUID master = pet.getOwnerUUID();
        if (master == null) {
            return false;
        }
        if (master.equals(formation.owner())) {
            return true;
        }
        Player player = formation.level().getPlayerByUUID(master);
        return player != null && isFriend(formation, player);
    }
}
