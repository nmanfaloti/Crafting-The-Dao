package net.ctd.ctdmod.client.sect;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A cape that hangs from the neck in one piece, and moves as those of the game do.
 *
 * @param behind how far behind the middle of the body it starts, in pixels
 */
record OutfitCape(float behind) {
    /** Corners are rounded in the files, in pixels. */
    private static final float ROUNDED = 0.01f;

    /** Whether a face of the chest, its corners in pixels, is part of it. */
    boolean holds(Vector3f[] corners) {
        for (Vector3f corner : corners) {
            if (corner.z < behind - ROUNDED) {
                return false;
            }
        }
        return true;
    }

    /** Where it has gone from where it is at rest, in blocks. */
    Matrix4f move(OutfitPose body) {
        CapeSwing swing = body.cape();
        return new Matrix4f(body.of(Joint.CHEST)).translate(0, 0, behind / 16).rotateX(swing.lift()).rotateZ(swing.lean()).rotateY(-swing.lean()).translate(0, 0, -behind / 16);
    }
}
