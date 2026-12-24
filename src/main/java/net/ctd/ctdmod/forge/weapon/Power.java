package net.ctd.ctdmod.forge.weapon;

import org.joml.Vector3f;

/**
 * What a power does, in the frame of its caster: x to the left, z ahead, in blocks. Built with the methods below,
 * read by {@link WeaponPowers}; the client only uses the scale of the drawing.
 */
public final class Power {
    enum Shape { LINE, CONE, ZONE }

    /** What it does to arrows and other projectiles. */
    enum Shots { IGNORES, DESTROYS, RETURNS }

    public static final int STEP_TICKS = 3;

    final Shape shape;
    /** Line: length and half width. Cone: length and half angle in degrees. Zone: distance ahead and radius. */
    final float a;
    final float b;
    /** Total damage, in strikes of the weapon. */
    final float damage;

    int hits = 1;
    int interval = 5;
    boolean shadows;
    /** Ticks between the strike and the first hit; negative for the usual ones. */
    int delay = -1;
    float push;
    float lift;
    float pull;
    int stun;
    int slow;
    int fire;
    int poison;
    int blind;
    int levitate;
    int hide;
    float drain;
    float heal;
    float execute;
    boolean piercing;
    boolean guard;
    boolean behind;
    boolean dispel;
    boolean linked;
    Shots shots = Shots.IGNORES;
    /** Speed given to the caster, ahead and up. */
    float leap;
    float rise;
    /** Places where the caster appears one after the other: x, z, x, z... */
    float[] steps = {};
    private final Vector3f scale = new Vector3f(1, 1, 1);

    private Power(Shape shape, float a, float b, float damage) {
        this.shape = shape;
        this.a = a;
        this.b = b;
        this.damage = damage;
    }

    static Power line(float length, float halfWidth, float damage) {
        return new Power(Shape.LINE, length, halfWidth, damage);
    }

    static Power cone(float length, float halfAngle, float damage) {
        return new Power(Shape.CONE, length, halfAngle, damage);
    }

    static Power zone(float ahead, float radius, float damage) {
        return new Power(Shape.ZONE, ahead, radius, damage);
    }

    /** Size of the drawing, the same in every direction. */
    Power scale(float s) {
        scale.set(s);
        return this;
    }

    /** Only makes the drawing longer. */
    Power stretch(float s) {
        scale.set(1, 1, s);
        return this;
    }

    public Vector3f scale() {
        return scale;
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

    Power push(float v) {
        push = v;
        return this;
    }

    Power lift(float v) {
        lift = v;
        return this;
    }

    Power pull(float v) {
        pull = v;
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

    Power fire(int seconds) {
        fire = seconds;
        return this;
    }

    Power poison(int ticks) {
        poison = ticks;
        return this;
    }

    Power blind(int ticks) {
        blind = ticks;
        return this;
    }

    Power levitate(int ticks) {
        levitate = ticks;
        return this;
    }

    Power hide(int ticks) {
        hide = ticks;
        return this;
    }

    /** Part of the damage given back as health. */
    Power drain(float part) {
        drain = part;
        return this;
    }

    /** Health given to the caster and the players around. */
    Power heal(float v) {
        heal = v;
        return this;
    }

    /** Kills what has less than this part of its health left. */
    Power execute(float part) {
        execute = part;
        return this;
    }

    Power piercing() {
        piercing = true;
        return this;
    }

    /** What the caster should suffer while charging is stopped, and added to the strike. */
    Power guard() {
        guard = true;
        return this;
    }

    /** The caster appears behind the nearest target. */
    Power behind() {
        behind = true;
        return this;
    }

    Power dispel() {
        dispel = true;
        return this;
    }

    /** The more targets, the more each of them suffers. */
    Power linked() {
        linked = true;
        return this;
    }

    Power shots(Shots v) {
        shots = v;
        return this;
    }

    Power leap(float ahead, float up) {
        leap = ahead;
        rise = up;
        return this;
    }

    /** Places the caster goes through, one every {@link #STEP_TICKS}: x, z, x, z... */
    public float[] steps() {
        return steps;
    }

    /** Only shadows go through the places; the caster joins the last of them and looks back. */
    Power shadows() {
        shadows = true;
        return this;
    }

    Power steps(float... xz) {
        steps = xz;
        return this;
    }
}
