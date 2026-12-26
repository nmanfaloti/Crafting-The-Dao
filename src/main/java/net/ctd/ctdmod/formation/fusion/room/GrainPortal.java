package net.ctd.ctdmod.formation.fusion.room;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.TeleportationEffect;
import net.ctd.ctdmod.formation.fusion.Fusion;
import net.ctd.ctdmod.formation.fusion.FusionTicker;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.formation.storage.StorageAnnex;
import net.ctd.ctdmod.formation.teleportation.RiftAudience;
import net.ctd.ctdmod.formation.teleportation.RiftCrossing;
import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.ctd.ctdmod.formation.teleportation.RiftStyle;
import net.ctd.ctdmod.formation.teleportation.RiftThreshold;
import net.ctd.ctdmod.formation.teleportation.RiftView;
import net.ctd.ctdmod.formation.teleportation.RiftWatch;
import net.ctd.ctdmod.menu.SecretRoomMenu;
import net.ctd.ctdmod.network.RiftPayload;
import net.ctd.ctdmod.tribulation.EpreuveTribulation;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** The gate of two merged formations, on the side of the world. Does nothing without a player around. */
public final class GrainPortal implements FusionTicker {
    /** It must be wide enough before one can go in. */
    private static final int WIDENING_TICKS = SharedConstants.TICKS_PER_SECOND;

    private final Fusion fusion;
    private final GrainOfSandPower power;
    private final ServerLevel level;
    @Nullable
    private final ServerLevel space;

    /** Null until there is a place for it. */
    @Nullable
    private RiftPlane gate;
    private RiftThreshold threshold;
    private RiftAudience audience;

    // The room it leads to now
    private SecretRooms.Key key;
    private SecretRoom room;
    /** Whether it is loaded and built. */
    private boolean isRoomReady;
    /** Shows it to those outside. */
    private RiftWatch roomWatch;

    private boolean toldBlocked;
    private boolean isStopped;
    private long openedAt;
    /** Those who are close enough to see the room. */
    private Set<ServerPlayer> close = Set.of();

    GrainPortal(Fusion fusion, GrainOfSandPower power) {
        this.fusion = fusion;
        this.power = power;
        level = fusion.level();
        space = level.getServer().getLevel(SecretRoom.DIMENSION);
        GrainPortals.add(this);
    }

    ServerLevel level() {
        return level;
    }

    RiftPlane gate() {
        return gate;
    }

    boolean isOpen() {
        return gate != null;
    }

    /** Whether the two formations are still merged. */
    public boolean isRunning() {
        return !isStopped;
    }

    /** Whether a player in a room came from here, and can go back this way. */
    boolean isGateOf(RoomVisit visit) {
        return gate != null && isFromHere(visit);
    }

    private boolean isFromHere(RoomVisit visit) {
        return level.dimension().equals(visit.core().dimension())
                && Stream.of(fusion.first(), fusion.second()).anyMatch(one -> one.core().equals(visit.core().pos()));
    }

    // EACH TICK

    @Override
    public void tick(ServerLevel ignored) {
        if (space == null) {
            return; // A server may have taken this dimension away
        }
        if (fusion.isLookTime(level.getGameTime())) {
            look();
        }
        if (gate == null || close.isEmpty() || !isRoomReady) {
            return;
        }
        if (age() > WIDENING_TICKS) {
            threshold.findEntering().forEach(this::letIn);
        }
        roomWatch.tick(close, (player, view) -> send(player, RiftPayload.Event.VIEW, Optional.of(view)));
    }

    private int age() {
        return (int) (level.getGameTime() - openedAt);
    }

    /** Once per second. */
    private void look() {
        countRooms();
        if (gate == null && !(isNeeded() && open())) {
            return;
        }
        SecretRooms.Key chosen = chosenRoom();
        if (!chosen.equals(key)) {
            leadTo(chosen);
        }
        close = audience.update(player -> send(player, RiftPayload.Event.OPEN, Optional.empty()));
        if (close.isEmpty()) {
            roomWatch.clear();
        } else {
            prepareRoom();
        }
    }

    /** The owner may have changed them from another formation. */
    private void countRooms() {
        int open = rooms().countOpen(owner());
        if (GrainOfSandPower.openRoomsIn(fusion.data()) != open) {
            fusion.setData(GrainOfSandPower.withOpenRooms(fusion.data(), open));
        }
    }

    private SecretRooms rooms() {
        return SecretRooms.of(level.getServer());
    }

    private UUID owner() {
        return fusion.first().owner();
    }

    /** Whether someone is close, or already in a room, as after a restart. */
    private boolean isNeeded() {
        Vec3 place = fusion.middle();
        return level.getNearestPlayer(place.x, place.y, place.z, RiftAudience.VIEW_DISTANCE, false) != null
                || space.players().stream()
                        .flatMap(player -> player.getExistingData(CTDAttachments.ROOM_VISIT).stream())
                        .anyMatch(this::isFromHere);
    }

    // OPENING

    private boolean open() {
        Optional<RiftPlane> place = GatePlace.find(level, fusion.zones());
        if (place.isEmpty()) {
            if (!toldBlocked) {
                toldBlocked = true;
                fusion.first().onlineOwner().ifPresent(owner -> FormationRunner.tell(owner, message("no_place")));
            }
            return false;
        }
        gate = place.get();
        threshold = new RiftThreshold(level, gate, 0, entity -> !RiftCrossing.playersOf(entity).isEmpty());
        audience = new RiftAudience(level, fusion.first().core(), gate.base());
        leadTo(chosenRoom());
        return true;
    }

    private SecretRooms.Key chosenRoom() {
        return rooms().openRoom(owner(), GrainOfSandPower.roomIn(fusion.data()));
    }

    /** Opens again to a room. Those who are in another one stay there, and can still come back through here. */
    private void leadTo(SecretRooms.Key chosen) {
        if (roomWatch != null) {
            roomWatch.clear();
        }
        key = chosen;
        room = rooms().get(key);
        isRoomReady = false;
        openedAt = level.getGameTime();
        roomWatch = new RiftWatch(space, room.entrance().center(), gate.center(), room.inside(wantedSize()),
                maxSeenCreatures());
        threshold.ignorePresent();
        audience.forEach(player -> send(player, RiftPayload.Event.OPEN, Optional.empty()));
        playSound(SoundEvents.END_PORTAL_FRAME_FILL);
    }

    private int maxSeenCreatures() {
        return Stream.of(fusion.first(), fusion.second()).map(FormationRunner::effect)
                .filter(TeleportationEffect.class::isInstance).map(TeleportationEffect.class::cast)
                .mapToInt(TeleportationEffect::maxSeenCreatures).max().orElse(0);
    }

    private RoomSize wantedSize() {
        return room.size().with(power.sizes().get(fusion.powerLevel()));
    }

    /** Loads the room, and builds what it lacks. */
    private void prepareRoom() {
        room = rooms().get(key); // Another gate to it may have made it larger
        RoomSize wanted = wantedSize();
        RoomTickets.keepRoom(space, room, wanted);
        if (!RoomTickets.isLoaded(space, room, wanted)) {
            isRoomReady = false;
            return;
        }
        boolean isWhole = isRoomReady || room.size().equals(RoomSize.NONE) || RoomBuilder.isBuilt(space, room);
        if (!isWhole || !room.size().equals(wanted)) {
            RoomBuilder.build(space, isWhole ? room : room.of(RoomSize.NONE), wanted);
            room = room.of(wanted);
            rooms().replace(key, room);
        }
        isRoomReady = true;
    }

    // THOSE WHO GO IN

    private void letIn(Entity traveler, Vec3 previous) {
        Optional<Component> refusal = refusal(traveler);
        if (refusal.isEmpty() && traveler instanceof ServerPlayer player && !enter(player, previous)) {
            refusal = Optional.of(message("blocked"));
        }
        refusal.ifPresent(reason -> RiftCrossing.pushBack(traveler, previous, gate, reason));
    }

    private Optional<Component> refusal(Entity traveler) {
        if (!(traveler instanceof ServerPlayer player) || player.isVehicle()) {
            return Optional.of(Component.translatable("message.ctdmod.teleportation.no_vehicles"));
        }
        if (!FormationFriends.hasRight(fusion.first(), player, GuestRight.TELEPORTATION)) {
            return Optional.of(FormationFriends.refusal(fusion.first(), player));
        }
        return RiftCrossing.hold(player).or(() -> EpreuveTribulation.estEnCours(player)
                ? Optional.of(Component.translatable("message.ctdmod.teleportation.tribulation")) : Optional.empty());
    }

    /** The gate leads in from both sides. */
    private boolean enter(ServerPlayer player, Vec3 previous) {
        RiftPlane side = gate.ahead(previous) > 0 ? gate : gate.turned();
        player.setData(CTDAttachments.ROOM_VISIT, // Before they leave: they must always have a way back
                new RoomVisit(GlobalPos.of(level.dimension(), fusion.first().core()), gate));
        if (RiftCrossing.move(player, player.position(), previous, side, space, room.entrance()).isEmpty()) {
            player.removeData(CTDAttachments.ROOM_VISIT);
            return false;
        }
        RoomExits.addArrival(space, room, player);
        fusion.first().onUsed();
        showCrossing();
        return true;
    }

    /** Someone just came out of it. */
    void welcome(ServerPlayer player) {
        threshold.addArrival(player);
        showCrossing();
    }

    private void showCrossing() {
        audience.forEach(watcher -> send(watcher, RiftPayload.Event.CROSSED, Optional.empty()));
        playSound(SoundEvents.ENDERMAN_TELEPORT);
    }

    // WHAT IS SEEN

    /** Shows the world to those in a room who came from here. */
    RiftWatch watchWorld(RiftPlane exit) {
        BlockPos back = gate.turned().center();
        return new RiftWatch(level, back, exit.center(), RiftView.box(back), maxSeenCreatures());
    }

    /** The message for those in a room about its gate, when it leads here. */
    RiftPayload payloadInRoom(RiftPlane exit, RiftPayload.Event event, Optional<RiftView> view) {
        return new RiftPayload(event, RiftStyle.gate(!isMirrored()), exit.center(), exit.facing(),
                gate.turned().facing(), WIDENING_TICKS, view);
    }

    private void send(ServerPlayer player, RiftPayload.Event event, Optional<RiftView> view) {
        PacketDistributor.sendToPlayer(player, new RiftPayload(event, RiftStyle.gate(isMirrored()), gate.center(),
                gate.facing(), room.entrance().facing(), age(), view));
    }

    /** Whether the first kind of formation of the fusion is on the right of the gate. */
    private boolean isMirrored() {
        FormationRunner left = fusion.kind().formations().getFirst().formation().equals(fusion.first().planKey())
                ? fusion.first() : fusion.second();
        return gate.aside(left.core().getBottomCenter()) > 0;
    }

    void onBlockChanged(ServerLevel where, BlockPos pos) {
        if (gate != null) {
            roomWatch.onBlockChanged(where, pos);
        }
    }

    private void playSound(SoundEvent sound) {
        Vec3 place = gate.base();
        level.playSound(null, place.x, place.y, place.z, sound, SoundSource.BLOCKS, 1, 1);
    }

    private static Component message(String name) {
        return Component.translatable("message.ctdmod.secret_room." + name);
    }

    // THE STORAGE

    @Override
    public List<StorageAnnex> annexes() {
        return space == null ? List.of() : rooms().of(owner()).stream()
                .filter(one -> one.isOpen() && one.isBuilt())
                .<StorageAnnex>map(one -> new RoomStorage(space, one.room())).toList();
    }

    // THE CHOICES OF THE OWNER

    @Override
    public void act(FormationRunner from, ServerPlayer player) {
        SecretRoomMenu.open(from, player, this, power.energyPerRoom());
    }

    /** The rooms as their owner sees them. */
    public RoomList list() {
        return new RoomList(chosenRoom().index(), rooms().of(owner()).stream().map(RoomList.Entry::of).toList());
    }

    /** @param room which one, from 0 */
    public void change(RoomAction action, int room, String name) {
        action.run(this, new SecretRooms.Key(owner(), room), name);
        look();
    }

    void choose(int room) {
        fusion.setData(GrainOfSandPower.withRoom(fusion.data(), room));
    }

    void createRoom() {
        rooms().create(owner(), level.getGameTime());
    }

    // CLOSING

    @Override
    public void stop() {
        isStopped = true;
        GrainPortals.remove(this);
        if (gate != null) {
            audience.forEach(player -> send(player, RiftPayload.Event.CLOSE, Optional.empty()));
            roomWatch.clear();
            playSound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value());
            gate = null;
        }
    }
}
