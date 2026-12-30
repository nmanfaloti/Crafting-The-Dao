package net.ctd.ctdmod.village;

import java.util.List;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDHerbs.Herb;
import net.ctd.ctdmod.season.Season;

/** Numbers of the herbalist: the field and the prices, in spirit crystals. */
public final class StallSettings {
    /** How far from the stall the field goes, and how much higher or lower. */
    public static final int REACH = 8;
    static final int STEP = 1;

    /** Ticks: between two chores, bent over a plant, and before giving up on one that cannot be reached. */
    static final int REST = 60;
    static final int CHORE = 25;
    static final int GIVE_UP = 300;
    /** Share of the plots that get the first crop of the season. */
    static final float FIRST_CROP = 0.65f;

    /** What the stall can pay each day. */
    public static final int PURSE = 32;

    /** Prices paid, in parts of a crystal: by the stage of an herb from young on, and by the quality of a dish from bland on. */
    static final int PARTS = 8;
    static final int[] HERB = {2, 16, 48};
    static final int[] DISH = {4, 8, 16, 48};
    static final int OUT_OF_SEASON = 2;
    static final int CROSSED = 2;
    static final int RARE = 4;
    static final int LEGENDARY = 3;

    /** Prices asked, in crystals; twice as much out of season. */
    static final int SEEDS = 2;
    static final int YOUNG = 3;
    static final int YOUNG_COUNT = 4;
    static final int MATURE = 5;
    static final int ANCESTRAL = 24;
    static final int SOIL = 8;
    static final int BOX = 12;

    private StallSettings() {
    }

    /** What the stall puts forward: a wild herb of the element of the season. */
    static Herb star(Season season) {
        return switch (season) {
            case SPRING -> CTDHerbs.SHADOW_MUSHROOM;
            case SUMMER -> CTDHerbs.MILLENNIAL_GINGER;
            case AUTUMN -> CTDHerbs.MOON_DATURA;
            case WINTER -> CTDHerbs.SPIRIT_DEW_GRASS;
        };
    }

    /** What is sown, the main crop first. A field in the sun is no place for the mushrooms of spring. */
    static List<Herb> crops(Season season) {
        return switch (season) {
            case SPRING -> List.of(CTDHerbs.GINSENG, CTDHerbs.SPIRIT_DEW_GRASS, CTDHerbs.MILLENNIAL_GINGER);
            case SUMMER -> List.of(CTDHerbs.MILLENNIAL_GINGER, CTDHerbs.GINSENG);
            case AUTUMN -> List.of(CTDHerbs.MOON_DATURA, CTDHerbs.GINSENG);
            case WINTER -> List.of(CTDHerbs.SPIRIT_DEW_GRASS, CTDHerbs.GINSENG);
        };
    }
}
