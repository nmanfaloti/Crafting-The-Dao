package net.ctd.ctdmod.formation;

/** What gives energy to the formations linked to the same protection as its own formation. */
public interface EnergySource {
    /**
     * Takes some energy, or nothing at all if there is not enough.
     *
     * @param ticks of use of a formation that uses its energy at the normal speed, whatever its level
     */
    boolean draw(float ticks);
}
