package net.ctd.ctdmod.skill.art.score;

import net.minecraft.world.phys.Vec3;

/**
 * Something of an art that is seen at a place.
 *
 * @param step  which part of the art it belongs to
 * @param index which one it is in this part
 * @param from  ticks after it left from which it is announced
 * @param at    when it strikes
 * @param until when it is over
 * @param way   level, of length 1
 * @param size  its radius, or half of its width
 */
public record Mark(int step, int index, int from, int at, int until, Vec3 place, Vec3 way, float size, float length) {
}
