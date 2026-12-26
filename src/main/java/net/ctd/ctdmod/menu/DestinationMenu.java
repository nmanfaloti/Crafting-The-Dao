package net.ctd.ctdmod.menu;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.TeleportationEffect;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.formation.teleportation.Destination;
import net.ctd.ctdmod.formation.teleportation.DestinationAction;
import net.ctd.ctdmod.formation.teleportation.SpatialLink;
import net.ctd.ctdmod.formation.teleportation.SpatialLinker;
import net.ctd.ctdmod.formation.teleportation.SpatialLinks;
import net.ctd.ctdmod.formation.teleportation.SpatialRifts;
import net.ctd.ctdmod.network.DestinationsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.neoforged.neoforge.network.PacketDistributor;

/** Menu of a running Teleportation, without any item: where it can lead. The server sends the list. */
public class DestinationMenu extends CTDMenu {
    /** Ticks between two looks at what changed. */
    private static final int REFRESH_INTERVAL = 20;

    private final Player player;
    private final BlockPos core;
    private final boolean isOwner;
    private final Optional<Integer> places;
    /** {@code null} on the client, as the next one. */
    @Nullable
    private final ActiveFormation formation;
    @Nullable
    private final TeleportationEffect effect;
    /** Empty until the server sent it. */
    private Optional<List<Destination>> destinations = Optional.empty();
    private long nextRefresh;

    /** On the client. */
    public DestinationMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory.player, buf.readBlockPos(), buf.readBoolean(),
                buf.readOptional(FriendlyByteBuf::readVarInt), null, null);
    }

    private DestinationMenu(int containerId, Player player, BlockPos core, boolean isOwner,
            Optional<Integer> places, @Nullable ActiveFormation formation, @Nullable TeleportationEffect effect) {
        super(CTDMenus.DESTINATIONS.get(), containerId,
                formation == null ? ContainerLevelAccess.NULL : ContainerLevelAccess.create(player.level(), core),
                formation == null ? null : player.level().getBlockState(core).getBlock());
        this.player = player;
        this.core = core;
        this.isOwner = isOwner;
        this.places = places;
        this.formation = formation;
        this.effect = effect;
    }

    public static void open(ActiveFormation formation, TeleportationEffect effect, ServerPlayer player) {
        BlockPos core = formation.shape().core();
        boolean isOwner = formation.canBeUsedBy(player);
        Optional<Integer> places = effect.powerOf(formation).destinations();
        player.openMenu(new SimpleMenuProvider((id, inventory, user) ->
                new DestinationMenu(id, user, core, isOwner, places, formation, effect), formation.displayName()),
                buf -> buf.writeBlockPos(core).writeBoolean(isOwner)
                        .writeOptional(places, FriendlyByteBuf::writeVarInt));
    }

    public BlockPos core() {
        return core;
    }

    /** Whether the player may change the list. */
    public boolean isOwner() {
        return isOwner;
    }

    /** How many destinations there can be, or empty for no limit. */
    public Optional<Integer> places() {
        return places;
    }

    public Optional<List<Destination>> destinations() {
        return destinations;
    }

    /** What the server sent. */
    public void update(List<Destination> sent) {
        destinations = Optional.of(sent);
    }

    // SERVER

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        long time = player.level().getGameTime();
        if (!(player instanceof ServerPlayer receiver) || time < nextRefresh || !formation.isActive()) {
            return;
        }
        nextRefresh = time + REFRESH_INTERVAL;
        List<Destination> now = SpatialLinks.of(formation).all().stream()
                .map(link -> Destination.of(formation, effect, link)).toList();
        if (destinations.isEmpty() || !destinations.get().equals(now)) {
            update(now);
            PacketDistributor.sendToPlayer(receiver, new DestinationsPayload(containerId, now));
        }
    }

    /**
     * Does what the client asks, if the player may.
     *
     * @param name the new one, when it is to rename
     */
    public void handle(DestinationAction action, UUID frequency, String name) {
        if (formation == null || player.isSpectator() || !stillValid(player)) {
            return;
        }
        Optional<SpatialLink> link = SpatialLinks.of(formation).all().stream()
                .filter(one -> one.frequency().equals(frequency)).findFirst();
        Optional<FormationRunner> runner = FormationCenter.runnerAt(player.level(), core);
        if (link.isEmpty() || runner.isEmpty()) {
            return;
        }
        if (action == DestinationAction.OPEN) {
            open(link.get(), (ServerPlayer) player);
        } else if (formation.canBeUsedBy(player)) {
            if (action == DestinationAction.REMOVE) {
                SpatialLinker.unlink(runner.get(), link.get());
            } else {
                SpatialLinker.rename(runner.get(), link.get(), StringUtil.filterText(name).strip());
            }
            nextRefresh = 0;
            broadcastChanges();
        }
    }

    private void open(SpatialLink link, ServerPlayer opener) {
        if (Destination.of(formation, effect, link).problem().isPresent()) {
            nextRefresh = 0; // Shows it
            return;
        }
        opener.closeContainer();
        SpatialRifts.open(formation, effect, link, opener);
    }

    @Override
    public boolean stillValid(Player user) {
        return super.stillValid(user) && (formation == null || formation.isActive()
                && FormationFriends.hasRight(formation, user, GuestRight.TELEPORTATION));
    }
}
