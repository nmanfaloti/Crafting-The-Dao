package net.ctd.ctdmod.skill;

import net.ctd.ctdmod.network.LockedSlotPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A place of an inventory whose item is away, but only to the eye: it stays there, cannot be moved, and the hand that would hold it is empty.
 * Every inventory is one. It is never saved.
 */
public interface LockedSlot {
    int NONE = -1;

    int ctdmod$lockedSlot();

    void ctdmod$lockSlot(int slot);

    static int of(Player player) {
        return ((LockedSlot) player.getInventory()).ctdmod$lockedSlot();
    }

    /** Whether the place in hand is the one. */
    static boolean isInHand(Player player) {
        return of(player) == player.getInventory().selected;
    }

    /** @param slot or {@link #NONE} */
    static void set(Player player, int slot) {
        SkillCaster.of(player).freeHands();
        ((LockedSlot) player.getInventory()).ctdmod$lockSlot(slot);
        if (player instanceof ServerPlayer receiver && receiver.connection != null && receiver.connection.hasChannel(LockedSlotPayload.TYPE)) {
            PacketDistributor.sendToPlayer(receiver, new LockedSlotPayload(slot));
        }
    }
}
