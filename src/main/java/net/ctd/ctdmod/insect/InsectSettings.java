package net.ctd.ctdmod.insect;

import net.ctd.ctdmod.herb.HerbStage;

/** Numbers of the insects and their venom. */
public final class InsectSettings {
    /** Ticks an insect takes to turn a meal into venom: five minutes. */
    public static final int DIGESTION = 6000;

    /** What a meal is worth, by what it is: toxic sludge, then a poison herb by its stage. */
    static final int SLUDGE_MEAL = 1;
    private static final int[] HERB_MEALS = {1, 1, 3, 8};

    /** Meals an insect needs in all to reach a stage. */
    static final int MATURE_MEALS = 8;
    static final int ANCESTRAL_MEALS = 32;

    /** Among 100 wild insects, how many are that old. */
    static final int WILD_MATURE = 14;
    static final int WILD_ANCESTRAL = 1;

    /** Blows a coated weapon gives before it is dry. */
    public static final int BLOWS = 20;
    /** Blows left are only told by steps of this: the weapon would move in hand at each blow. */
    static final int TOLD_BLOWS = 5;

    /** Venoms, by strength from 1 to 3. */
    static final float[] STUN_CHANCE = {0.1f, 0.18f, 0.28f};
    static final int STUN_TICKS = 20;
    static final int[] POISON_TICKS = {80, 100, 120};
    static final int[] COLD_TICKS = {40, 60, 80};

    private InsectSettings() {
    }

    static int meal(HerbStage stage) {
        return HERB_MEALS[stage.ordinal()];
    }

    /** From 1 to 3. */
    static int strength(HerbStage stage) {
        return Math.max(1, stage.ordinal());
    }
}
