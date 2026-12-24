package net.ctd.ctdmod.formation;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** What a way of drawing runes asks for each rune. */
public interface RuneCost {
    /** Why the player cannot draw, or empty if they can. */
    Optional<Component> problem(ServerPlayer player);

    /** Takes the cost of one rune. */
    void pay(ServerPlayer player);
}
