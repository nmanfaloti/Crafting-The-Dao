package net.ctd.ctdmod.client.mesh;

/**
 * Makes a mesh glow like metal over a fire, strongest at the bottom.
 *
 * @param strength 0: not at all
 * @param height   where the light has died out, in blocks above the origin of the mesh
 */
public record Heat(int rgb, float strength, float height) {
    public static final Heat NONE = new Heat(0, 0, 1);
}
