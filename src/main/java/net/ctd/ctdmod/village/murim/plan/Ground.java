package net.ctd.ctdmod.village.murim.plan;

/** What a village is planned on. */
public interface Ground {
    double height(int x, int z);

    /** The land that is really there, when the village stands over it. */
    default double floor(int x, int z) {
        return height(x, z);
    }

    /** Whether it is left to the sea. */
    default boolean isSea(int x, int z) {
        return false;
    }
}
