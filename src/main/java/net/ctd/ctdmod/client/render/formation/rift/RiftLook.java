package net.ctd.ctdmod.client.render.formation.rift;

import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.ctd.ctdmod.formation.teleportation.RiftStyle;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * How a style of rift is drawn. All lengths are in blocks.
 *
 * @param shader     name of what draws the opening and its halo. It gets positions from the middle, where 1 is the edge
 * @param halfWidth  of the opening
 * @param halfHeight of the opening
 * @param middle     height of its middle
 * @param sideMargin space for the halo on each side
 * @param upMargin   the same above and below
 * @param lowest     nothing is drawn below it
 * @param shard      what floats along its edge
 * @param frame      what is around it
 */
record RiftLook(String shader, float halfWidth, float halfHeight, float middle, float sideMargin, float upMargin,
        float lowest, ParticleOptions shard, RiftFrame frame) {
    /** What is drawn around the opening, a little closer to the eye. */
    @FunctionalInterface
    interface RiftFrame {
        RiftFrame NONE = (rift, camera, modelView) -> { };

        void draw(ClientRift rift, Vec3 camera, Matrix4f modelView);
    }

    private static final float RIFT_HALF_WIDTH = (float) RiftPlane.WIDTH / 2;
    private static final float RIFT_HALF_HEIGHT = (float) RiftPlane.HEIGHT / 2;
    private static final RiftLook TORN = new RiftLook("formation_rift", RIFT_HALF_WIDTH, RIFT_HALF_HEIGHT,
            RIFT_HALF_HEIGHT + 0.1f, RIFT_HALF_WIDTH * 0.4f, RIFT_HALF_HEIGHT * 0.36f, Float.NEGATIVE_INFINITY,
            ParticleTypes.REVERSE_PORTAL, RiftFrame.NONE);
    /** A grain of golden sand. */
    private static final ParticleOptions GRAIN = new DustParticleOptions(new Vector3f(1, 0.87f, 0.59f), 0.4f);
    private static final RiftLook GATE = gate(false);
    private static final RiftLook GATE_MIRRORED = gate(true);

    private static RiftLook gate(boolean isMirrored) {
        float margin = GateFrame.HALF_SIZE - RIFT_HALF_WIDTH;
        return new RiftLook("formation_gate", RIFT_HALF_WIDTH, RIFT_HALF_WIDTH, GateFrame.MIDDLE, margin, margin,
                0.01f, GRAIN, new GateFrame(isMirrored));
    }

    static RiftLook of(RiftStyle style) {
        return switch (style) {
            case TORN -> TORN;
            case GATE -> GATE;
            case GATE_MIRRORED -> GATE_MIRRORED;
        };
    }

    float right() {
        return halfWidth + sideMargin;
    }

    float bottom() {
        return Math.max(middle - halfHeight - upMargin, lowest);
    }

    float top() {
        return middle + halfHeight + upMargin;
    }
}
