package net.ctd.ctdmod.client.combat.anim;

import net.ctd.ctdmod.combat.Fighter;

/** How fast the time of a movement goes: it may stop for an instant, then catches up, or be slowed as that of the fighter is. */
final class Pace {
    /** What it gains on each tick to catch up with what it lost. */
    private static final float HURRY = 0.5f;

    private int stopped;
    private int slowed;
    private float lost;
    private float step = 1;

    /** Ticks of the movement that go by until the next one of the game. */
    float step() {
        return step;
    }

    void stop(int ticks) {
        stopped = Math.max(stopped, ticks);
    }

    void slow(int ticks) {
        slowed = ticks;
    }

    /** Another movement starts, on time. */
    void renew() {
        stopped = 0;
        lost = 0;
        step = usual();
    }

    void tick() {
        slowed = Math.max(0, slowed - 1);
        if (stopped > 0) {
            stopped--;
            lost += usual();
            step = 0;
        } else if (lost > 0) {
            float more = Math.min(HURRY, lost);
            lost -= more;
            step = usual() + more;
        } else {
            step = usual();
        }
    }

    private float usual() {
        return slowed > 0 ? 1f / Fighter.SLOWNESS : 1;
    }
}
