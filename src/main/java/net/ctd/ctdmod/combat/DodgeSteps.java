package net.ctd.ctdmod.combat;

/** Two dodges in a row, then a pause. */
public final class DodgeSteps {
    private static final int MOST = 2;
    /** Ticks to get them back. */
    private static final int PAUSE = 26;

    private int left = MOST;
    private int rest;

    public boolean take() {
        if (left == 0) {
            return false;
        }
        left--;
        rest = PAUSE;
        return true;
    }

    public void tick() {
        if (rest > 0 && --rest == 0) {
            left = MOST;
        }
    }
}
