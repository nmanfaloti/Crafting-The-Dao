package net.ctd.ctdmod.menu;

import java.util.Optional;
import javax.annotation.Nullable;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.fusion.FusionPower;
import net.ctd.ctdmod.formation.fusion.room.GrainPortal;
import net.ctd.ctdmod.formation.fusion.room.RoomAction;
import net.ctd.ctdmod.formation.fusion.room.RoomList;
import net.ctd.ctdmod.network.SecretRoomsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.neoforged.neoforge.network.PacketDistributor;

/** Menu of the secret rooms of a player, without any item. The server sends the list. */
public class SecretRoomMenu extends CTDMenu {
    /** Ticks between two looks at what changed. */
    private static final int REFRESH_INTERVAL = 20;

    private final Player player;
    private final float energyPerRoom;
    /** {@code null} on the client, as the next one. */
    @Nullable
    private final FormationRunner formation;
    @Nullable
    private final GrainPortal portal;
    /** Empty until the server sent it. */
    private Optional<RoomList> list = Optional.empty();
    private long nextRefresh;

    /** On the client. */
    public SecretRoomMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory.player, buf.readBlockPos(), buf.readFloat(), null, null);
    }

    private SecretRoomMenu(int containerId, Player player, BlockPos core, float energyPerRoom,
            @Nullable FormationRunner formation, @Nullable GrainPortal portal) {
        super(CTDMenus.SECRET_ROOMS.get(), containerId,
                formation == null ? ContainerLevelAccess.NULL : ContainerLevelAccess.create(player.level(), core),
                formation == null ? null : player.level().getBlockState(core).getBlock());
        this.player = player;
        this.energyPerRoom = energyPerRoom;
        this.formation = formation;
        this.portal = portal;
    }

    /** @param formation the one of the two whose screen was used */
    public static void open(FormationRunner formation, ServerPlayer player, GrainPortal portal, float energyPerRoom) {
        BlockPos core = formation.core();
        player.openMenu(new SimpleMenuProvider((id, inventory, user) ->
                new SecretRoomMenu(id, user, core, energyPerRoom, formation, portal),
                FusionPower.line("grain_of_sand.open")), buf -> buf.writeBlockPos(core).writeFloat(energyPerRoom));
    }

    public Optional<RoomList> list() {
        return list;
    }

    /** Part of the usual energy use that each open room adds, after the first one. */
    public float energyPerRoom() {
        return energyPerRoom;
    }

    /** What the server sent. */
    public void update(RoomList sent) {
        list = Optional.of(sent);
    }

    // SERVER

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        long time = player.level().getGameTime();
        if (!(player instanceof ServerPlayer receiver) || time < nextRefresh || !portal.isRunning()) {
            return;
        }
        nextRefresh = time + REFRESH_INTERVAL;
        RoomList now = portal.list();
        if (list.isEmpty() || !list.get().equals(now)) {
            update(now);
            PacketDistributor.sendToPlayer(receiver, new SecretRoomsPayload(containerId, now));
        }
    }

    /**
     * Does what the client asks, if the player may.
     *
     * @param room which one, from 0
     * @param name the new one, when it is to rename
     */
    public void handle(RoomAction action, int room, String name) {
        if (portal != null && !player.isSpectator() && stillValid(player)) {
            portal.change(action, room, name);
            nextRefresh = 0;
            broadcastChanges();
        }
    }

    /** Only for the owner, while the two formations are merged. */
    @Override
    public boolean stillValid(Player user) {
        return super.stillValid(user) && (formation == null || portal.isRunning() && formation.canBeUsedBy(user));
    }
}
