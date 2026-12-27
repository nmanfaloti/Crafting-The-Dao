package net.ctd.ctdmod.skill.art.score;

import org.jetbrains.annotations.Nullable;

/**
 * One moment of an art, for whoever is there.
 *
 * @param at    ticks after it left
 * @param share of its strength, 0 if it does not hurt
 * @param group those of the same one touch someone once
 * @param again ticks after which they do again, 0 for never
 * @param bare  whether a wall between the middle of the zone and them protects them
 * @param scar  how deep the ground breaks, in blocks
 */
public record Beat(int at, Zone zone, float share, int group, int again, @Nullable Force force, boolean bare, float scar) {
}
