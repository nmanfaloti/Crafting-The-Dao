package net.ctd.ctdmod.herb;

import net.ctd.ctdmod.formation.FormationLevel;

/**
 * Numbers of the spirit herbs. The game ticks a plant about once every 68 s, so without a formation a first century takes
 * some 11 minutes, 500 years two hours more, and 1000 years four hours more. An Eternal Spring divides all that by 2 to 10.
 */
public final class HerbSettings {
    /** Chance to gain a century at each random tick, by the age already reached. */
    static final float FIRST_CENTURY = 1 / 10f;
    static final float UNTIL_MATURE = 1 / 25f;
    static final float UNTIL_ANCESTRAL = 1 / 40f;

    /** Light of an ancestral herb. */
    public static final int ANCESTRAL_LIGHT = 8;

    /** Chance that a common herb gives a second seed. */
    static final float SECOND_SEED = 0.5f;

    /** An Eternal Spring of this level or better can turn ripe wheat into jade wheat, with this chance. */
    static final FormationLevel JADE_WHEAT_LEVEL = FormationLevel.ADVANCED;
    static final float JADE_WHEAT = 0.05f;

    /** Share of the strength of a pill left when one of its herbs was soiled. */
    public static final float SOILED_POTENCY = 0.5f;

    /** Ticks of poison from a poison herb touched without jade. */
    static final int POISON_TICKS = 100;

    /** Ticks to eat an herb that gives a constitution. */
    static final int EAT_TICKS = 40;

    /** Lightning Constitution: chance that a blow stuns, and for how long. */
    static final float STUN_CHANCE = 0.1f;
    static final int STUN_TICKS = 20;
    /** Indestructible Body: share of the physical damage still taken. */
    static final float PHYSICAL_DAMAGE = 0.9f;
    /** Pure Heart: share of the toxicity still received. */
    public static final float PURE_HEART_TOXICITY = 0.5f;

    private HerbSettings() {
    }

    static float chance(int years) {
        return years < HerbStage.YOUNG.years() ? FIRST_CENTURY : years < HerbStage.MATURE.years() ? UNTIL_MATURE : UNTIL_ANCESTRAL;
    }
}
