package net.ctd.ctdmod.village.murim.post;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.minecraft.server.level.ServerLevel;

/**
 * Someone at their post.
 *
 * @param number among all those of their village: two people never have the same
 * @param time   of the day
 */
public record Station(ServerLevel level, Village village, WanderingCultivator one, int number, int time) {
}
