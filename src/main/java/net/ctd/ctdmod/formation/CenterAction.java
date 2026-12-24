package net.ctd.ctdmod.formation;

import net.minecraft.network.chat.Component;

/**
 * Something the owner can ask the effect of a running formation, from its screen.
 *
 * @param name        short enough for a button
 * @param description what it does now, and its cost
 */
public record CenterAction(Component name, Component description) {
}
