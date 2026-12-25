package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.minecraft.world.phys.Vec3;

/** A long low step that nothing touches at first. */
public final class DodgeAction extends CombatAction {
    private static final int LENGTH = 10;
    /** Ticks during which nothing touches who dodges. */
    private static final int UNTOUCHED = 7;
    private static final int CUT = 7;
    /** Ticks at its very start that make it a perfect one. */
    private static final int PERFECT = 4;
    private static final float SPEED = 0.95f;
    private static final float PACE = 0.3f;

    private final String movement;
    private final float angle;
    private Vec3 start = Vec3.ZERO;
    private boolean perfect;

    private DodgeAction(String movement, float angle) {
        this.movement = movement;
        this.angle = angle;
    }

    public static DodgeAction to(CombatInput way) {
        return switch (way) {
            case DODGE_FRONT -> new DodgeAction("dodge_front", 0);
            case DODGE_RIGHT -> new DodgeAction("dodge_right", 90);
            case DODGE_LEFT -> new DodgeAction("dodge_left", -90);
            default -> new DodgeAction("dodge_back", 180);
        };
    }

    @Override
    public void begin(Fighter fighter) {
        start = fighter.body().position();
        fighter.show(CombatCue.once(fighter.style(), movement), false);
        fighter.leap(angle, SPEED);
    }

    /** Where they were. */
    public Vec3 start() {
        return start;
    }

    /** Whether a blow that comes now would be avoided at the last moment. */
    public boolean isFresh(int late) {
        return !perfect && age <= PERFECT + late;
    }

    /** The same, and it only happens once. */
    public boolean perfects(int late) {
        boolean now = isFresh(late);
        perfect |= now;
        return now;
    }

    @Override
    public boolean isUntouched() {
        return age <= UNTOUCHED;
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= LENGTH;
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return age >= CUT;
    }

    @Override
    public float pace() {
        return PACE;
    }
}
