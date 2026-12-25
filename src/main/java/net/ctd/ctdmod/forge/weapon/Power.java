package net.ctd.ctdmod.forge.weapon;

/**
 * What a power does, in the frame of its caster: x to the left, z ahead, in blocks. Built with the methods below,
 * read by {@link WeaponPowers}.
 */
public final class Power {
    enum Shape { LINE, ZONE }

    final Shape shape;
    /** Line: length and half width. Zone: distance ahead and radius. */
    final float a;
    final float b;
    /** Total damage, in strikes of the weapon. */
    final float damage;

    int hits = 1;
    int interval = 5;
    /** Ticks between the strike and the first hit; negative for the usual ones. */
    int delay = -1;
    int stun;
    int slow;
    boolean piercing;
    /** Speed given to the caster, ahead and up. */
    float leap;
    float rise;
    /** What it costs, as a share of all the Qi of its caster. */
    float qi = 0.05f;

    private Power(Shape shape, float a, float b, float damage) {
        this.shape = shape;
        this.a = a;
        this.b = b;
        this.damage = damage;
    }

    public static Power line(float length, float halfWidth, float damage) {
        return new Power(Shape.LINE, length, halfWidth, damage);
    }

    static Power zone(float ahead, float radius, float damage) {
        return new Power(Shape.ZONE, ahead, radius, damage);
    }

    Power hits(int count, int everyTicks) {
        hits = count;
        interval = everyTicks;
        return this;
    }

    Power delay(int ticks) {
        delay = ticks;
        return this;
    }

    Power stun(int ticks) {
        stun = ticks;
        return this;
    }

    Power slow(int ticks) {
        slow = ticks;
        return this;
    }

    Power piercing() {
        piercing = true;
        return this;
    }

    Power qi(float share) {
        qi = share;
        return this;
    }

    Power leap(float ahead, float up) {
        leap = ahead;
        rise = up;
        return this;
    }
}
