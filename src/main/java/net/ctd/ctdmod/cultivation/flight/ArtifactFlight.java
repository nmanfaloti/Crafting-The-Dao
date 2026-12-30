package net.ctd.ctdmod.cultivation.flight;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.stream.IntStream;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.Grip;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.skill.Seal;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Flying on a {@link FlyingArtifact}: who may, what it costs and what ends it. {@link FlyingMount} is what moves. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class ArtifactFlight {
    /** Setting of the key, for the texts that name it. */
    public static final String KEY = "key.ctdmod.flying_artifact";
    private static final int SECOND = 20;
    /** Share of the reserve under which the rider is told. */
    private static final float LOW = 0.1f;

    private static final Map<ServerPlayer, Ride> RIDES = new WeakHashMap<>();

    private static final class Ride {
        private int age;
        private boolean isToldLow;
        /** No Qi left: it goes down. */
        private boolean isSpent;
    }

    private ArtifactFlight() {
    }

    public static boolean isRiding(Entity body) {
        return body.getVehicle() instanceof FlyingMount;
    }

    /** What they ride comes with them, where a skill has just put them. */
    public static void carry(ServerPlayer rider) {
        if (rider.getVehicle() instanceof FlyingMount mount) {
            mount.absMoveTo(rider.getX(), rider.getY() - FlyingMount.HEIGHT, rider.getZ(), rider.getYRot(), 0);
            rider.connection.send(new ClientboundMoveVehiclePacket(mount));
        }
    }

    // ------------------------------------------------------------------ the key

    /** Down and back in the inventory; or here, if it is somewhere else; or on the best one they own. */
    public static void toggle(ServerPlayer player) {
        if (isRiding(player)) {
            ArtifactKeeping.store(player);
        } else if (!player.isAlive() || player.isSpectator() || ArtifactKeeping.call(player)) {
            return;
        } else {
            best(player).ifPresentOrElse(stack -> placeAndRide(player, stack), () -> tell(player, Component.translatable("message.ctdmod.flight.none")));
        }
    }

    /** Straight back in the inventory. */
    public static void store(ServerPlayer player) {
        if (player.isAlive() && !ArtifactKeeping.store(player)) {
            tell(player, Component.translatable("message.ctdmod.flight.not_placed"));
        }
    }

    private static void placeAndRide(ServerPlayer player, ItemStack stack) {
        Optional<Component> refusal = refusal(player, artifact(player, stack).orElseThrow());
        if (refusal.isPresent()) {
            tell(player, refusal.get());
        } else {
            ride(player, ArtifactKeeping.place(player, stack, player.position()));
        }
    }

    /** The highest grade, and the fastest of these. */
    private static Optional<ItemStack> best(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        return IntStream.range(0, inventory.getContainerSize()).mapToObj(inventory::getItem).filter(stack -> artifact(player, stack).isPresent())
                .max(Comparator.<ItemStack>comparingInt(GradedItemStack::getGradeFromStack).thenComparing(stack -> artifact(player, stack).orElseThrow().speed(stack, player)));
    }

    private static Optional<FlyingArtifact> artifact(Player player, ItemStack stack) {
        return FlyingArtifact.of(player.registryAccess(), stack);
    }

    // ------------------------------------------------------------------ up and down

    /** Tells whether they are on it. */
    public static boolean ride(ServerPlayer player, FlyingMount mount) {
        FlyingArtifact artifact = artifact(player, mount.artifact()).orElse(null);
        if (artifact == null) {
            return false;
        }
        Optional<Component> refusal = refusal(player, artifact);
        if (refusal.isPresent()) {
            tell(player, refusal.get());
            return false;
        }
        player.stopUsingItem();
        return player.startRiding(mount);
    }

    /** The same for someone in the air: their client still sees it where it was, and is told at once where it takes them. */
    static void catchRider(ServerPlayer player, FlyingMount mount) {
        if (ride(player, mount)) {
            player.connection.send(new ClientboundSetPassengersPacket(mount));
            player.connection.send(new ClientboundMoveVehiclePacket(mount));
        }
    }

    private static Optional<Component> refusal(ServerPlayer player, FlyingArtifact artifact) {
        if (!player.hasInfiniteMaterials() && CultivationTier.getTierIndexFromSublevel(player.getData(CTDAttachments.CULTIVATION).level()) < artifact.realm()) {
            return Optional.of(Component.translatable("message.ctdmod.flight.realm", CultivationTier.getFromLevel(artifact.realm()).getName()));
        }
        if (FlightBan.holds(player) || isThrown(player) || player.isPassenger() || player.isSleeping() || player.isInWater()) {
            return Optional.of(Component.translatable("message.ctdmod.flight.busy"));
        }
        return player.hasInfiniteMaterials() || ReserveQi.valeur(player) >= artifact.qi() ? Optional.empty() : Optional.of(Component.translatable("message.ctdmod.flight.qi"));
    }

    private static boolean isThrown(ServerPlayer player) {
        return Grip.isStunned(player) || Seal.isSealed(player) || Fighter.of(player).isBroken();
    }

    private static void tell(ServerPlayer player, Component what) {
        player.displayClientMessage(what, true);
    }

    // ------------------------------------------------------------------ time

    /** Before the fight has its own: a rider does not fight, so it would forget that their posture is broken. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tick(player);
        }
    }

    public static void tick(ServerPlayer player) {
        if (!(player.getVehicle() instanceof FlyingMount mount)) {
            RIDES.remove(player);
            return;
        }
        FlyingArtifact artifact = artifact(player, mount.artifact()).orElse(null);
        Ride ride = RIDES.computeIfAbsent(player, any -> new Ride());
        if (isThrown(player)) {
            mount.throwRider();
        } else if (artifact == null || mount.isInWater()) {
            player.stopRiding();
        } else {
            if (++ride.age % SECOND == 0 && !ride.isSpent) {
                spend(player, artifact, ride);
            }
            boolean sinks = ride.isSpent || mount.isHeldDown() || FlightBan.holds(player);
            mount.sink(sinks);
            if (sinks && mount.isLow()) {
                player.stopRiding();
            }
        }
    }

    private static void spend(ServerPlayer player, FlyingArtifact artifact, Ride ride) {
        if (!ReserveQi.consommer(player, artifact.qi())) {
            ride.isSpent = true;
            tell(player, Component.translatable("message.ctdmod.flight.spent"));
        } else if (!ride.isToldLow && ReserveQi.valeur(player) <= LOW * ReserveQi.max(player) && !player.hasInfiniteMaterials()) {
            ride.isToldLow = true;
            tell(player, Component.translatable("message.ctdmod.flight.low"));
        }
    }

    // ------------------------------------------------------------------ no fight on it, but for skills

    @SubscribeEvent
    static void onAttack(AttackEntityEvent event) {
        if (isRiding(event.getEntity())) {
            event.setCanceled(true);
            refuseFight(event.getEntity());
        }
    }

    @SubscribeEvent
    static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (event.getItemStack().getItem() instanceof ProjectileWeaponItem && isRiding(event.getEntity())) {
            event.setCanceled(true);
            refuseFight(event.getEntity());
        }
    }

    /** Whether they ride, and are told that they cannot fight there. */
    public static boolean refusesFight(ServerPlayer player) {
        boolean isRiding = isRiding(player);
        if (isRiding) {
            refuseFight(player);
        }
        return isRiding;
    }

    private static void refuseFight(Player player) {
        player.displayClientMessage(Component.translatable("message.ctdmod.flight.no_fight"), true);
    }
}
