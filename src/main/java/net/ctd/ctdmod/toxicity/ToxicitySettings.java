package net.ctd.ctdmod.toxicity;

/** The numbers of the toxicity rules. */
public final class ToxicitySettings {
    public static final float MAX = 100f;
    /** From here, pills are half as strong. */
    public static final float WEAKER_PILLS = 50f;
    /** From here, meditation gives half the Qi; once deviated, the body also suffers. */
    public static final float SLOWER_MEDITATION = 80f;
    /** A deviated Qi settles once toxicity is back under this. */
    public static final float DEVIATION_END = 50f;
    /** Share of the max Qi lost when the Qi deviates. */
    public static final float DEVIATION_QI_LOSS = 0.2f;
    /** While deviated and above {@link #SLOWER_MEDITATION}: damage every so often, and nausea. */
    public static final float DEVIATION_DAMAGE = 1f;
    public static final int DEVIATION_DAMAGE_INTERVAL = 200;
    public static final int DEVIATION_NAUSEA_TICKS = 220;

    /** Toxicity lost per minute, on its own and while meditating. */
    public static final float DECAY_PER_MINUTE = 1f;
    public static final float MEDITATION_DECAY_PER_MINUTE = 5f;
    /** Toxicity lost by sleeping through the night. */
    public static final float SLEEP_DECAY = 20f;

    private ToxicitySettings() {
    }
}
