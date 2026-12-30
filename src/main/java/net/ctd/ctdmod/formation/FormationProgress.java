package net.ctd.ctdmod.formation;

import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Reads and raises a player's mastery of formations. */
public final class FormationProgress {
    private FormationProgress() {
    }

    public static FormationLevel levelOf(Player player) {
        return player.getData(CTDAttachments.FORMATION).level();
    }

    /** Gives XP, and tells the player when it raises their level. */
    public static void addXp(ServerPlayer player, int amount) {
        if (amount == 0) {
            return;
        }
        FormationData before = player.getData(CTDAttachments.FORMATION);
        FormationData after = new FormationData(before.xp() + amount);
        player.setData(CTDAttachments.FORMATION, after);
        if (after.level() != before.level()) {
            player.displayClientMessage(
                    Component.translatable("message.ctdmod.formation.level_up", after.level().displayName()), false);
        }
    }

    /** Sets the player at the very start of a level. */
    public static void setLevel(ServerPlayer player, FormationLevel level) {
        player.setData(CTDAttachments.FORMATION, new FormationData(level.requiredXp()));
    }
}
