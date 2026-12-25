package net.ctd.ctdmod.combat;

/** How long a guard just raised deflects. Hammering the button makes it shorter and shorter, until the hand rests. */
public final class DeflectWindow {
    /** Raising the guard again sooner than this, in ticks, is hammering. */
    private static final int CALM = 14;
    /** Ticks lost each time. */
    private static final int LOSS = 2;

    private int since = CALM;
    private int hammered;
    private int length;

    /** The guard is raised. @param late ticks the connection takes, which the player cannot help */
    public void open(int usual, int late) {
        hammered = since < CALM ? hammered + 1 : 0;
        length = usual - LOSS * hammered;
        length = length > 0 ? length + late : 0;
        since = 0;
    }

    public void tick() {
        since++;
    }

    public boolean isOpen() {
        return since < length;
    }

    /** It deflected a blow: the next one needs another press, that is not hammering. */
    public void succeed() {
        hammered = 0;
        since = CALM;
    }
}
