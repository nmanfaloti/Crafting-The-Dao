package net.ctd.ctdmod.formation;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.rune.effect.HideCircleEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Team;

/**
 * Tells the friends of a formation from its enemies, on the server. Friends are its owner, the players of their team,
 * those who carry their {@link GuestPass}, and the pets of all of them. Enemies are the monsters, and the other
 * players where players may fight. Anything else is left alone.
 */
public final class FormationFriends {
    private FormationFriends() {
    }

    public static boolean isFriend(ActiveFormation formation, LivingEntity entity) {
        if (entity instanceof Player player) {
            return formation.canBeUsedBy(player) || isTeammate(formation, player) || isGuest(formation, player);
        }
        return isTeammate(formation, entity) || entity instanceof OwnableEntity pet && isPetOfFriend(formation, pet);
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
        boolean isHidden = formation.isCircleHiddenByProtector()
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
        return entity instanceof Enemy && !isFriend(formation, entity);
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

    /** The living entities of a zone, which may be larger than the one of the formation. */
    public static List<LivingEntity> livingIn(ActiveFormation formation, FormationShape zone,
            Predicate<LivingEntity> filter) {
        return formation.level().getEntitiesOfClass(LivingEntity.class, zone.bounds(),
                entity -> zone.contains(entity.position()) && filter.test(entity));
    }

    /** The friends among the players of the dimension. */
    public static List<ServerPlayer> friendlyPlayers(ActiveFormation formation) {
        return ((ServerLevel) formation.level()).getPlayers(player -> isFriend(formation, player));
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

    // GUESTS

    /** Whether the player carries the pass of the owner, or did a moment ago. */
    private static boolean isGuest(ActiveFormation formation, Player player) {
        UUID owner = formation.owner();
        long time = player.level().getGameTime();
        if (carriesPass(player, owner)) {
            player.getData(CTDAttachments.GUEST_MEMORY).see(owner, time);
            return true;
        }
        if (!player.hasData(CTDAttachments.GUEST_MEMORY)) {
            return false;
        }
        GuestMemory memory = player.getData(CTDAttachments.GUEST_MEMORY);
        if (!memory.remembers(owner, time)) {
            return false;
        }
        if (player instanceof ServerPlayer lost && formation.shape().contains(player.position())
                && memory.startWarning(owner, time)) {
            FormationRunner.tell(lost, Component.translatable("message.ctdmod.formation.jade_lost",
                    formation.ownerName(), GuestMemory.graceSeconds()));
        }
        return true;
    }

    private static boolean carriesPass(Player player, UUID owner) {
        return player.getInventory().contains(stack -> {
            GuestPass pass = stack.get(CTDDataComponents.GUEST_PASS.get());
            return pass != null && pass.owner().equals(owner);
        });
    }
}
