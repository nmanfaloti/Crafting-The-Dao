package net.ctd.ctdmod.blockentity.formation;

import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.ctd.ctdmod.blockentity.component.Transition;
import net.ctd.ctdmod.formation.FormationLook;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.FormationSight;
import net.ctd.ctdmod.formation.Zone;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Opening and closing of the great circle and the dome of a formation, and the hits the dome takes. Ticked on the
 * client by the centre of the formation, whatever it is built with.
 */
public final class FormationAnimation {
    private static final int CIRCLE_TICKS = 40;
    private static final int DOME_TICKS = 20;
    private static final int HIT_TICKS = 12;
    private static final int SHATTER_TICKS = 24;

    private final Transition circle;
    private final Transition dome;
    private final Transition ready = new Transition(CIRCLE_TICKS);
    private final RuneSetAnimation runes = new RuneSetAnimation();
    private final SwordAnimation swords = new SwordAnimation();
    private final WarningAnimation warnings = new WarningAnimation();
    /** Whether it is breached: it keeps its circle, broken and still. */
    private boolean breached;
    /** When it stopped turning. */
    private long stillSince;
    private int hitAge = HIT_TICKS;
    private int shatterAge = SHATTER_TICKS;
    // Of the last formation that ran, still needed while it closes
    private FormationShape zone = new FormationShape(BlockPos.ZERO, 0);
    private FormationLook look = FormationLook.DEFAULT;
    private FormationSight sight = FormationSight.ALL;
    private float swordDistance = Float.POSITIVE_INFINITY;
    /** The space it takes, and the tick it was measured at. */
    @Nullable
    private AABB bounds;
    private long boundsTime;

    public FormationAnimation() {
        this(CIRCLE_TICKS, DOME_TICKS);
    }

    /** One that does not take the usual time to open. */
    public FormationAnimation(int circleTicks, int domeTicks) {
        circle = new Transition(circleTicks);
        dome = new Transition(domeTicks);
    }

    /** It opens now, and not some time ago. */
    public void open() {
        circle.restart();
        dome.restart();
    }

    public void tick(FormationRunner runner) {
        boolean active = runner.isActive();
        if (runner.isBreached() && !breached) {
            stillSince = runner.level().getGameTime();
        }
        breached = runner.isBreached();
        if (active || breached) {
            zone = runner.shape();
            look = runner.look();
        }
        hitAge = Math.min(hitAge + 1, HIT_TICKS);
        shatterAge = Math.min(shatterAge + 1, SHATTER_TICKS);
        // The dome rises after the circle, and goes away before it
        circle.tick(active || breached || !dome.isOff() || shatterAge < SHATTER_TICKS);
        dome.tick(active && look.dome() && circle.isOn());
        ready.tick(runner.isReady());
        runes.tick(runner.runes(), active && circle.isOn());
        swords.tick(runner);
        warnings.tick();
    }

    /** Handles a block event of the centre. Returns whether it was for the animation. */
    public boolean handleEvent(int event) {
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

    /** Where it acts. */
    public Zone zone() {
        return zone;
    }

    /** The space it takes. The game asks for it at each image, but it only changes with the ticks. */
    public AABB bounds(long now, Supplier<AABB> measure) {
        if (bounds == null || now != boundsTime) {
            bounds = measure.get();
            boundsTime = now;
        }
        return bounds;
    }

    /** Distance from the centre to the corners along each axis. */
    public int radius() {
        return zone.radius();
    }

    /** How many blocks over the centre the zone goes up to. */
    public int height() {
        return zone.height();
    }

    public boolean isBreached() {
        return breached;
    }

    /** The moment to draw the circle at: a breached one does not turn any more. */
    public long time(long now) {
        return breached ? stillSince : now;
    }

    public FormationLook look() {
        return look;
    }

    /**
     * Sets what the player of this client sees of it. It stays so while it closes.
     *
     * @param newSwordDistance see {@link FormationSight#swordDistance}
     */
    public void setSight(FormationSight newSight, float newSwordDistance) {
        sight = newSight;
        swordDistance = newSwordDistance;
    }

    public FormationSight sight() {
        return sight;
    }

    /** From how far the player sees its swords, in blocks. */
    public float swordDistance() {
        return swordDistance;
    }

    /** Whether the player may see all of it, and not only the dangers. */
    public boolean isShown() {
        return sight == FormationSight.ALL;
    }

    /** Whether something of it shows now, apart from the swords. */
    public boolean isVisible() {
        return sight != FormationSight.NOTHING && !isClosed();
    }

    /** Whether nothing is left of it. */
    public boolean isClosed() {
        return circle.isOff();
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
