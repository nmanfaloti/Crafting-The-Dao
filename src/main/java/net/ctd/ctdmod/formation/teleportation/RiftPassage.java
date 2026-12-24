package net.ctd.ctdmod.formation.teleportation;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.formation.effect.TeleportationEffect;
import net.ctd.ctdmod.formation.extermination.ExterminationHandler;
import net.ctd.ctdmod.formation.trap.Confinement;
import net.ctd.ctdmod.tribulation.EpreuveTribulation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Who can go through a rift, what it costs them, and the travel itself. */
record RiftPassage(TeleportationEffect.Power power, float backlashDamage) {
    /** Animals on a leash follow their holder from this far. */
    private static final double LEASH_DISTANCE = 10;
    /** A faster traveller is slowed down on arrival, in blocks per tick. */
    private static final double MAX_SPEED = 1;

    /** Whether a rift does something to an entity: lets it through, or pushes it back. Others just walk by. */
    static boolean isConcerned(Entity entity) {
        return isAnimal(entity) || !playersOf(entity).isEmpty();
    }

    /** The players among an entity and its riders. */
    static List<ServerPlayer> playersOf(Entity entity) {
        return entity.getSelfAndPassengers()
                .filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast)
                .filter(player -> !player.isSpectator()).toList();
    }

    private static boolean isAnimal(Entity entity) {
        return entity instanceof Animal && !(entity instanceof Enemy);
    }

    /** Why the rift stops a traveller, if it does. */
    Optional<Component> refusal(Entity traveler) {
        if (Confinement.around(traveler).isPresent()) {
            return Optional.of(Component.translatable("message.ctdmod.formation.prison.held"));
        }
        if (ExterminationHandler.isTrapped(traveler)) {
            return Optional.of(ExterminationHandler.refusal());
        }
        if (!(traveler instanceof ServerPlayer)) {
            if (!power.animals()) {
                return Optional.of(SpatialLinker.message("no_animals"));
            }
            if (!traveler.getSelfAndPassengers().allMatch(one -> one instanceof ServerPlayer || isAnimal(one))) {
                return Optional.of(SpatialLinker.message("no_vehicles"));
            }
        }
        for (ServerPlayer player : playersOf(traveler)) {
            if (EpreuveTribulation.estEnCours(player)) {
                return Optional.of(SpatialLinker.message("tribulation"));
            }
            if (!player.hasInfiniteMaterials()
                    && player.getData(CTDAttachments.CULTIVATION).qi() < costFor(player)) {
                return Optional.of(SpatialLinker.message("no_qi", (int) Math.ceil(costFor(player))));
            }
        }
        return Optional.empty();
    }

    private float costFor(ServerPlayer player) {
        return power.qiCost() * player.getData(CTDAttachments.CULTIVATION).maxQi();
    }

    /**
     * Takes a traveller to the other side, and makes them pay for it. Returns whether they went: if there is no room
     * for them, nothing happens.
     */
    boolean travel(Entity traveler, Vec3 previous, RiftSide from, RiftSide to) {
        List<ServerPlayer> players = playersOf(traveler);
        List<Animal> leashed = power.animals() ? leashedTo(players, traveler, from) : List.of();
        // Positions change when leaving
        Vec3 position = traveler.position();
        if (!move(traveler, position, previous, from, to)) {
            return false;
        }
        leashed.forEach(animal -> move(animal, position, previous, from, to));
        players.forEach(this::pay);
        return true;
    }

    private static List<Animal> leashedTo(List<ServerPlayer> players, Entity traveler, RiftSide from) {
        return from.level().getEntitiesOfClass(Animal.class, traveler.getBoundingBox().inflate(LEASH_DISTANCE),
                animal -> isAnimal(animal) && !animal.isPassenger()
                        && animal.getLeashHolder() instanceof ServerPlayer holder && players.contains(holder));
    }

    /** @param position where the traveller entered the rift, coming from {@code previous} */
    private static boolean move(Entity entity, Vec3 position, Vec3 previous, RiftSide from, RiftSide to) {
        RiftPlane entrance = from.plane();
        // Who comes from the front leaves from the back
        int side = entrance.ahead(previous) > 0 ? -1 : 1;
        Optional<Vec3> spot = RiftArrival.find(to.level(), to.plane(), entity.getDimensions(entity.getPose()), side,
                entrance.aside(position), position.y - entrance.base().y);
        if (spot.isEmpty()) {
            return false;
        }
        Vec3 movement = position.subtract(previous);
        Vec3 speed = movement.length() > MAX_SPEED ? movement.normalize().scale(MAX_SPEED) : movement;
        DimensionTransition transition = new DimensionTransition(to.level(), spot.get(),
                entrance.turnTo(to.plane(), speed), entity.getYRot() + entrance.turnTo(to.plane()), entity.getXRot(),
                DimensionTransition.DO_NOTHING);
        Entity arrived = entity.changeDimension(transition);
        if (arrived == null) {
            return false;
        }
        arrived.setDeltaMovement(transition.speed());
        arrived.hurtMarked = true; // Tells the client its speed
        to.addArrival(arrived);
        return true;
    }

    private void pay(ServerPlayer player) {
        if (player.hasInfiniteMaterials()) {
            return;
        }
        CultivationUtil.modifyQi(player, -costFor(player));
        if (player.getRandom().nextFloat() < power.backlashChance()) {
            // Not a usual damage: armour cannot stop it, and it never kills
            player.setHealth(Math.max(Math.min(player.getHealth(), 1), player.getHealth() - backlashDamage));
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS);
            player.displayClientMessage(SpatialLinker.message("backlash"), true);
        }
    }
}
