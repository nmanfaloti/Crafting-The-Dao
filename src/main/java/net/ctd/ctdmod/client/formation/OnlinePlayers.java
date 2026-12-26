package net.ctd.ctdmod.client.formation;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

/** The players who are online, as the client knows them. */
public final class OnlinePlayers {
    private OnlinePlayers() {
    }

    public static boolean isOnline(UUID player) {
        return Minecraft.getInstance().getConnection().getPlayerInfo(player) != null;
    }

    /** The others who can still be invited and whose name contains what is written, by name. */
    public static List<GameProfile> toInvite(Set<UUID> guests, String written) {
        Minecraft minecraft = Minecraft.getInstance();
        String searched = written.strip().toLowerCase(Locale.ROOT);
        return minecraft.getConnection().getOnlinePlayers().stream().map(PlayerInfo::getProfile)
                .filter(player -> !player.getId().equals(minecraft.player.getUUID())
                        && !guests.contains(player.getId())
                        && player.getName().toLowerCase(Locale.ROOT).contains(searched))
                .sorted(Comparator.comparing(GameProfile::getName, String.CASE_INSENSITIVE_ORDER)).toList();
    }
}
