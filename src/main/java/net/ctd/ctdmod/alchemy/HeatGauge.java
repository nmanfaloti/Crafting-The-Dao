package net.ctd.ctdmod.alchemy;

import net.ctd.ctdmod.alchemy.flame.FlameInfluence;
import net.minecraft.util.Mth;

/**
 * The heat of a cauldron, on a scale from 0 to 1, and the green zone that drifts over it. Shared by the mini-games that
 * ask to keep a temperature. It counts the time spent in each zone.
 */
public final class HeatGauge {
    public enum Zone {
        COLD, STABLE, HOT
    }

    /** What a client needs to draw the gauge. */
    public interface View {
        float temperature();

        float zoneCenter();

        float zoneWidth();

        /** How close it is to boiling over, from 0 to 1. */
        float danger();

        default Zone zone() {
            return zoneOf(temperature(), zoneCenter(), zoneWidth());
        }
    }

    private final float heatRate;
    private final float coolRate;
    /** Ticks in a row in the red zone after which it boils over. */
    private final int patience;

    private float temperature;
    private float phase;
    private int greenTicks;
    private int hotTicks;
    private int totalTicks;
    private int hotStreak;

    public HeatGauge(float heatRate, float coolRate, int patience) {
        this.heatRate = heatRate;
        this.coolRate = coolRate;
        this.patience = patience;
    }

    /**
     * @param speed how far the zone drifts
     * @param width width of the zone
     * @return where the temperature is now
     */
    public Zone tick(boolean heating, FlameInfluence influence, float speed, float width) {
        totalTicks++;
        temperature = Mth.clamp(temperature + (heating ? heatRate : -coolRate) * influence.temperature(), 0f, 1f);
        phase += speed * influence.zoneSpeed();
        Zone zone = zoneOf(temperature, zoneCenter(), width);
        switch (zone) {
            case STABLE -> greenTicks++;
            case HOT -> hotTicks++;
            case COLD -> { }
        }
        hotStreak = zone == Zone.HOT ? hotStreak + 1 : 0;
        return zone;
    }

    /** Puts the temperature just below the zone, so that the player has to heat a little first. */
    public void coolBelowZone(float width) {
        temperature = Math.max(0f, zoneCenter() - width / 2f - 0.05f);
        hotStreak = 0;
    }

    /** Counts the time from zero again. */
    public void resetCount() {
        greenTicks = 0;
        hotTicks = 0;
        totalTicks = 0;
    }

    public boolean hasBoiledOver() {
        return hotStreak >= patience;
    }

    public float danger() {
        return Math.min(1f, (float) hotStreak / patience);
    }

    public float temperature() {
        return temperature;
    }

    /** Centre of the green zone, drifting smoothly between about 0.2 and 0.8. */
    public float zoneCenter() {
        return 0.5f + 0.24f * Mth.sin(phase) + 0.06f * Mth.sin(phase * 2.3f + 1f);
    }

    /** Share of the time spent in the green zone, ticks in the red zone counting double. */
    public float mastery() {
        return totalTicks == 0 ? 0f : (float) greenTicks / (totalTicks + hotTicks);
    }

    public static Zone zoneOf(float temperature, float zoneCenter, float zoneWidth) {
        float half = zoneWidth / 2f;
        if (temperature < zoneCenter - half) {
            return Zone.COLD;
        }
        return temperature > zoneCenter + half ? Zone.HOT : Zone.STABLE;
    }
}
