package net.ctd.ctdmod.blockentity.alchemy;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.Mth;

/** The cracks of a cauldron, one for each point of durability lost, shown only while it is repaired. Client side. */
public final class CrackState {
    /** Ticks a crack takes to close. */
    private static final int CLOSE_TIME = 22;
    private static final float FADE = 0.08f;

    private record Closing(int crack, int since) {
    }

    private final List<Closing> closing = new ArrayList<>();
    private boolean repairing;
    private int open;
    private int age;
    private float shown;
    private float shownBefore;
    /** Angle they face, chosen when they appear; none while they are hidden. */
    @Nullable
    private Float facing;

    void accept(boolean nowRepairing, int wear) {
        if (repairing) {
            for (int crack = wear; crack < open; crack++) {
                closing.add(new Closing(crack, age));
            }
        }
        repairing = nowRepairing;
        open = wear;
    }

    void tick() {
        age++;
        shownBefore = shown;
        shown = Mth.approach(shown, repairing ? 1 : 0, FADE);
        if (shown == 0) {
            facing = null;
        }
        closing.removeIf(crack -> age - crack.since > CLOSE_TIME);
    }

    public boolean isRepairing() {
        return repairing;
    }

    /** The angle around the cauldron that the cracks face: {@code now} when they appear, and the same until they are gone. */
    public float facing(float now) {
        if (facing == null) {
            facing = now;
        }
        return facing;
    }

    /** How much the cracks show, 0 to 1. */
    public float shown(float partialTick) {
        return Mth.lerp(partialTick, shownBefore, shown);
    }

    /** Cracks still open: numbers 0 to this, excluded. */
    public int open() {
        return open;
    }

    @FunctionalInterface
    public interface ClosingCrack {
        /** @param closed from 0, still open, to 1 */
        void accept(int crack, float closed);
    }

    public void forEachClosing(float partialTick, ClosingCrack action) {
        closing.forEach(crack -> action.accept(crack.crack, Mth.clamp((age - crack.since + partialTick) / CLOSE_TIME, 0, 1)));
    }
}
