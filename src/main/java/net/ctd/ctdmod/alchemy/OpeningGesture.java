package net.ctd.ctdmod.alchemy;

import net.minecraft.util.Mth;

/**
 * The Opening: a needle swings from one end to the other, and the lid must be lifted while it crosses the bright zone.
 * In the zone, all the pills the alchemist can draw come out; close to it, one less; otherwise, or too late, one.
 */
public final class OpeningGesture {
    /** Ticks before the gesture counts, so that a key still tapped from the heating does not open the lid. */
    private static final int LEAD_IN = 20;
    /** Ticks to lift the lid once the gesture counts. */
    private static final int TIME_LIMIT = 200;
    /** Ticks the result stays on screen. */
    private static final int RESULT_TIME = 25;
    /** "Close to the zone": in a zone this many times wider. */
    public static final float NEAR_FACTOR = 3f;
    private static final float ZONE_CENTER = 0.68f;

    private final int maxPills;
    private final float speed;
    private final float width;

    private int ticks;
    private int pills;
    private int ticksSinceOpened;

    /**
     * @param maxPills what the alchemist can draw at best; 0 for recipes without pills, which skip this stage
     * @param speed    swing of the needle per tick, in radians
     * @param width    width of the zone, the needle moving between 0 and 1
     */
    public OpeningGesture(int maxPills, float speed, float width) {
        this.maxPills = maxPills;
        this.speed = speed;
        this.width = Math.min(width, 1f);
    }

    public boolean isNeeded() {
        return maxPills > 0;
    }

    /** @return whether the stage is over */
    public boolean tick() {
        if (isOpened()) {
            return ++ticksSinceOpened >= RESULT_TIME;
        }
        ticks++;
        if (ticks >= LEAD_IN + TIME_LIMIT) {
            pills = 1;                                           // too late: the vapour settled
        }
        return false;
    }

    /** Lifts the lid now. */
    public void open() {
        if (isOpened() || !isReady()) {
            return;
        }
        float distance = Math.abs(needle() - ZONE_CENTER);
        if (distance <= width / 2) {
            pills = maxPills;
        } else {
            pills = distance <= width / 2 * NEAR_FACTOR ? Math.max(1, maxPills - 1) : 1;
        }
    }

    public boolean isReady() {
        return ticks >= LEAD_IN;
    }

    public boolean isOpened() {
        return pills > 0;
    }

    /** Pills drawn, 0 until the lid is lifted. */
    public int pills() {
        return pills;
    }

    public int maxPills() {
        return maxPills;
    }

    public float needle() {
        return 0.5f - 0.5f * Mth.cos(ticks * speed);
    }

    public float zoneCenter() {
        return ZONE_CENTER;
    }

    public float zoneWidth() {
        return width;
    }
}
