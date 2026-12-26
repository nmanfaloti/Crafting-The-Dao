package net.ctd.ctdmod.menu;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.datafixers.util.Either;

import net.ctd.ctdmod.formation.FormationAction;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.guest.Guest;
import net.ctd.ctdmod.formation.guest.GuestActions;
import net.ctd.ctdmod.formation.guest.GuestLists;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.network.FormationStatusPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Menu of the centre of a formation, without any item: the client asks for a {@link FormationAction} or changes the
 * guests, and the server sends the {@link FormationStatus}. The client knows the rest from the block entity.
 */
public class FormationMenu extends CTDMenu {
    /** Ticks between two looks at what changed. */
    private static final int REFRESH_INTERVAL = 20;

    private final Player player;
    private final BlockPos core;
    /** {@code null} on the client. */
    @Nullable
    private final FormationRunner formation;
    private FormationStatus status = FormationStatus.UNKNOWN;

    // Server only
    private long nextRefresh;
    private Component notice = Component.empty();

    /** On the client. */
    public FormationMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory.player, buf.readBlockPos(), null);
    }

    private FormationMenu(int containerId, Player player, BlockPos core, @Nullable FormationRunner formation) {
        super(CTDMenus.FORMATION.get(), containerId,
                formation == null ? ContainerLevelAccess.NULL : ContainerLevelAccess.create(player.level(), core),
                formation == null ? null : player.level().getBlockState(core).getBlock());
        this.player = player;
        this.core = core;
        this.formation = formation;
    }

    /** Opens it for the owner and their friends. A formation without an owner goes to the player. */
    public static void open(FormationRunner formation, ServerPlayer player) {
        if (formation.owner() == null) {
            formation.setOwner(player);
        }
        if (!FormationFriends.isFriend(formation, player)) {
            FormationRunner.tell(player, Component.translatable("message.ctdmod.formation.not_owner"));
            return;
        }
        BlockPos core = formation.core();
        player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new FormationMenu(id, user, core, formation),
                formation.titleFor(player)), buf -> buf.writeBlockPos(core));
    }

    public BlockPos core() {
        return core;
    }

    /** The formation, on both sides. Empty once its centre is broken. */
    public Optional<FormationRunner> formation() {
        return formation != null ? Optional.of(formation) : FormationCenter.runnerAt(player.level(), core);
    }

    public FormationStatus status() {
        return status;
    }

    /** What the server sent. */
    public void update(FormationStatus sent) {
        status = sent;
    }

    // SERVER

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        long time = player.level().getGameTime();
        if (!(player instanceof ServerPlayer receiver) || time < nextRefresh) {
            return;
        }
        nextRefresh = time + REFRESH_INTERVAL;
        FormationStatus now = look(receiver);
        if (!now.equals(status)) {
            status = now;
            PacketDistributor.sendToPlayer(receiver, new FormationStatusPayload(containerId, now));
        }
    }

    private FormationStatus look(ServerPlayer viewer) {
        Map<UUID, Guest> guests = formation.canBeUsedBy(viewer)
                ? GuestLists.of(viewer.server).guestsOf(viewer.getUUID()) : Map.of();
        return new FormationStatus(formation.isPaused(), formation.journal().hasAlerts(),
                formation.isActive() || formation.isBreached() ? Optional.empty() : formation.problem(), guests,
                formation.journal().events(), notice);
    }

    /** Shows the player a message in the screen, which hides the usual place. */
    public void tell(Component message) {
        notice = message;
        nextRefresh = 0;
    }

    /** Does what the client asks, if the player may. */
    public void handle(FormationAction action) {
        if (canAct()) {
            tell(Component.empty());
            action.run(formation, (ServerPlayer) player).ifPresent(this::tell);
            broadcastChanges();
        }
    }

    /** @param guest the name of a new guest, or the one to take away */
    public void changeGuests(Either<String, UUID> guest) {
        if (canAct() && formation.canBeUsedBy(player)) {
            ServerPlayer owner = (ServerPlayer) player;
            tell(guest.map(name -> GuestActions.add(owner, name), id -> GuestActions.remove(owner, id)));
            broadcastChanges();
        }
    }

    /** Gives a right to a guest, or takes it back. */
    public void toggleRight(UUID guest, GuestRight right) {
        if (canAct() && formation.canBeUsedBy(player)) {
            tell(GuestActions.toggle((ServerPlayer) player, guest, right));
            broadcastChanges();
        }
    }

    private boolean canAct() {
        return formation != null && !player.isSpectator() && stillValid(player);
    }

    /** It also closes for a guest who is not invited any more. */
    @Override
    public boolean stillValid(Player user) {
        return super.stillValid(user) && (formation == null || FormationFriends.isFriend(formation, user));
    }
}
