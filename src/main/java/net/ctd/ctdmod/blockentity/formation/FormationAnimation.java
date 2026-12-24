package net.ctd.ctdmod.blockentity.formation;

import net.ctd.ctdmod.blockentity.component.Transition;
import net.ctd.ctdmod.formation.FormationLook;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.util.Mth;

/**
 * Opening and closing of the great circle and the dome of a formation, and the hits the dome takes. Ticked on the
 * client by the centre of the formation, whatever it is built with.
 */
public final class FormationAnimation {
    private static final int CIRCLE_TICKS = 40;
    private static final int DOME_TICKS = 20;
    private static final int HIT_TICKS = 12;
    private static final int SHATTER_TICKS = 24;

    private final Transition circle = new Transition(CIRCLE_TICKS);
    private final Transition dome = new Transition(DOME_TICKS);
    private final Transition ready = new Transition(CIRCLE_TICKS);
    private final RuneSetAnimation runes = new RuneSetAnimation();
    private final SwordAnimation swords = new SwordAnimation();
    private final WarningAnimation warnings = new WarningAnimation();
    private int hitAge = HIT_TICKS;
    private int shatterAge = SHATTER_TICKS;
    // Of the last formation that ran, still needed while it closes
    private int radius;
    private FormationLook look = FormationLook.DEFAULT;
    private boolean hidden;

    void tick(FormationRunner runner) {
        boolean active = runner.isActive();
        if (active) {
            radius = runner.shape().radius();
            look = runner.look();
        }
        hitAge = Math.min(hitAge + 1, HIT_TICKS);
        shatterAge = Math.min(shatterAge + 1, SHATTER_TICKS);
        // The dome rises after the circle, and goes away before it
        circle.tick(active || !dome.isOff() || shatterAge < SHATTER_TICKS);
        dome.tick(active && look.dome() && circle.isOn());
        ready.tick(runner.isReady());
        runes.tick(runner.runes(), active && circle.isOn());
        swords.tick(runner);
        warnings.tick();
    }

    /** Handles a block event of the centre. Returns whether it was for the animation. */
    boolean handleEvent(int event) {
        switch (event) {
            case FormationRunner.EVENT_HIT -> hitAge = 0;
            case FormationRunner.EVENT_SHATTER -> {
                shatterAge = 0;
                dome.restart();
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Distance from the centre to the corners along each axis. */
    public int radius() {
        return radius;
    }

    public FormationLook look() {
        return look;
    }

    /** Hides all of it from the player of this client. It stays so while it closes. */
    public void setHidden(boolean isHidden) {
        hidden = isHidden;
    }

    public boolean isVisible() {
        return !hidden && !circle.isOff();
    }

    /** How far the great circle is open, from 0 to 1. */
    public float circle(float partialTick) {
        return circle.get(partialTick);
    }

    /** Whether the effect has all it needs, from 0 to 1. */
    public float ready(float partialTick) {
        return ready.get(partialTick);
    }

    /** What the added runes show. */
    public RuneSetAnimation runes() {
        return runes;
    }

    /** The swords turning over it, for the formations that have some. */
    public SwordAnimation swords() {
        return swords;
    }

    /** Where something is about to hit. */
    public WarningAnimation warnings() {
        return warnings;
    }

    /** How high the dome is, from 0 to 1. */
    public float dome(float partialTick) {
        return dome.get(partialTick);
    }

    /** Progress of the wave of the last hit, from 0 to 1. At 1 it is over. */
    public float hit(float partialTick) {
        return progress(hitAge, HIT_TICKS, partialTick);
    }

    /** Progress of the breaking of the dome, from 0 to 1. At 1 nothing is left of it. */
    public float shatter(float partialTick) {
        return progress(shatterAge, SHATTER_TICKS, partialTick);
    }

    private static float progress(int age, int duration, float partialTick) {
        return Mth.clamp((age + partialTick) / duration, 0, 1);
    }
}
