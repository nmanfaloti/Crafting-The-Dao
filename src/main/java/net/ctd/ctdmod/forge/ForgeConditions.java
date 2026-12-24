package net.ctd.ctdmod.forge;

import javax.annotation.Nullable;

import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.minecraft.util.Mth;

/**
 * What the place, the tools and the realm of the smith change, read once when the forging starts.
 *
 * @param climate  the energy of the place, which decides how the fire behaves
 * @param zones    how much wider everything the smith must aim at is (0.1 = 10 %), may be negative
 * @param maxReds  mistakes that make everything explode, 0 when nothing can explode
 * @param mastered the elements fight, but the smith is strong enough to use it
 * @param calm     how fast the temperature moves (1 = as usual), from the flame under the anvil
 * @param sight    the smith sees where the metal asks to be struck
 * @param folds    how many times the metal can be folded again
 */
public record ForgeConditions(Climate climate, float zones, int maxReds, boolean mastered, float calm, boolean sight, int folds) {
    /** The energy of a place. */
    public enum Climate {
        HOT, TEMPERATE, COLD_OR_WET
    }

    /** What stands around the anvil. {@code flame}: rank of the flame right under it, 0 without one. */
    public record Tools(boolean hearth, boolean hammer, int flame, float calm) {
        public static final Tools NONE = new Tools(false, false, 0, 1);
    }

    /** Realm at which a smith is at ease with each rank. */
    private static final int[] REALMS = {1, 2, 4, 6, 8, 10};
    /** From this realm on, the flame of Qi is hot enough for a Thousand Refinements. */
    private static final int QI_FLAME = 3;
    private static final float STEP = 0.1f;
    private static final float HAMMER = 0.05f;
    private static final float FLAME = 0.04f;
    private static final float MISSING_REALM = 0.08f;
    private static final float MOST = 0.35f;
    private static final float LEAST = -0.45f;

    public static int realmFor(WeaponRank rank) {
        return REALMS[rank.ordinal()];
    }

    public static ForgeConditions of(@Nullable ForgeElement element, Climate climate, Tools tools, int realm, WeaponRank rank) {
        float place = switch (climate) {
            case HOT -> STEP;
            case TEMPERATE -> 0;
            case COLD_OR_WET -> element == ForgeElement.WATER ? STEP : -STEP;
        };
        int above = realm - realmFor(rank);
        float zones = Mth.clamp(place + (tools.hearth ? STEP : 0) + (tools.hammer ? HAMMER : 0) + FLAME * tools.flame
                + MISSING_REALM * Math.min(0, above), LEAST, MOST);
        boolean conflict = element == ForgeElement.WATER && climate == Climate.HOT
                || element == ForgeElement.FIRE && climate == Climate.COLD_OR_WET;
        boolean mastered = conflict && above >= 2;
        return new ForgeConditions(climate, zones, !conflict || mastered ? 0 : above < 0 ? 2 : 4, mastered, tools.calm,
                rank == WeaponRank.MORTAL || above >= 2, realm >= QI_FLAME ? 2 : 1);
    }

    /** A width to aim at, wider or narrower as the conditions say. */
    public float widen(float width) {
        return width * (1 + zones);
    }
}
