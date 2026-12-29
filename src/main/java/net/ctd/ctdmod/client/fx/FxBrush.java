package net.ctd.ctdmod.client.fx;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Aura.Along;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

/** Draws the effects of {@link Aura} at places of the world. */
public final class FxBrush {
    private final PoseStack pose;
    private final MultiBufferSource.BufferSource buffers;
    private final Vec3 camera;

    FxBrush(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        this.pose = pose;
        this.buffers = buffers;
        this.camera = camera;
    }

    public PoseStack pose() {
        return pose;
    }

    public MultiBufferSource buffers() {
        return buffers;
    }

    public Vec3 camera() {
        return camera;
    }

    /** A place as seen from the camera, for the pose. */
    public Vector3f local(Vec3 at) {
        return at.subtract(camera).toVector3f();
    }

    /** An effect facing the viewer. */
    public void facing(Effect effect, Vec3 at, float size, int rgb, float strength, int seed) {
        if (strength > 0.004f && size > 0) {
            Vector3f p = local(at);
            Aura.draw(effect, pose, buffers, p.x, p.y, p.z, size, 0, rgb, strength, seed);
        }
    }

    /** An effect lying flat, as on the ground. */
    public void flat(Effect effect, Vec3 at, float size, int rgb, float strength, int seed) {
        tilted(effect, at, size, 0, 0, rgb, strength, seed);
    }

    /** A flat effect tipped by {@code tilt} radians towards the direction {@code heading}. */
    public void tilted(Effect effect, Vec3 at, float size, float tilt, float heading, int rgb, float strength, int seed) {
        if (strength > 0.004f && size > 0) {
            Vector3f u = new Vector3f(size, 0, 0).rotateZ(tilt).rotateY(heading);
            Vector3f v = new Vector3f(0, 0, size).rotateY(heading);
            Aura.drawFixed(effect, pose, buffers, local(at), u, v, rgb, strength, seed);
        }
    }

    public void ribbon(Effect effect, List<Vec3> points, Along width, int rgb, Along strength, int seed) {
        List<Vector3f> local = new ArrayList<>(points.size());
        points.forEach(point -> local.add(local(point)));
        Aura.ribbon(effect, pose, buffers, local, width, rgb, strength, seed);
    }

    /** A shaft of light standing at a place. */
    public void beam(Vec3 foot, double height, float width, int rgb, float strength, int seed) {
        if (strength > 0.004f) {
            ribbon(Effect.BEAM, List.of(foot, foot.add(0, height, 0)), along -> width, rgb, along -> strength, seed);
        }
    }

    public void flush() {
        Aura.flush(buffers);
        buffers.endBatch();
    }
}
