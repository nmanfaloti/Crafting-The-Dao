package net.ctd.ctdmod.formation;

/** A running formation in the world, as the effects see it. */
public interface ActiveFormation {
    Formation formation();

    FormationShape shape();

    /** Last known level of the owner. */
    FormationLevel ownerLevel();

    /** Share of its power the formation has now, see {@link MentalLink}. */
    float efficiency();

    /** To call when the formation helped a player: its owner learns from it. */
    void onUsed();
}
