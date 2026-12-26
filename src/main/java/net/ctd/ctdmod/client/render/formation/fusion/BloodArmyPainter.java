package net.ctd.ctdmod.client.render.formation.fusion;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ctd.ctdmod.formation.fusion.BloodArmyPower;
import net.ctd.ctdmod.formation.fusion.BloodWarrior;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the seal and the threads that lift the dead of a {@link BloodArmyPower}. The warriors are entities. The
 * pictures come from {@code art/formations/faces_textures.py}.
 */
final class BloodArmyPainter implements FusionPainter<BloodArmyPower> {
    private static final RenderType POOL = SceneCanvas.glow("army_pool");
    private static final RenderType THREADS = SceneCanvas.glow("army_threads");
    private static final int FADE_TICKS = 15;
    private static final int TICKS = BloodWarrior.RISE_TICKS + FADE_TICKS;
    private static final float POOL_RADIUS = 1.9f;
    private static final int SIDES = 12;
    private static final float THREADS_RADIUS = 1.12f;
    private static final float THREADS_HEIGHT = 2.5f;
    private static final float THREADS_SPEED = 0.04f;

    @Override
    public int ticks(BloodArmyPower power, int act) {
        return TICKS;
    }

    @Override
    public AABB bounds(BloodArmyPower power, Vec3 place, FusionPair pair) {
        return new AABB(place, place).inflate(POOL_RADIUS, 0.1, POOL_RADIUS).expandTowards(0, THREADS_HEIGHT, 0);
    }

    @Override
    public void draw(BloodArmyPower power, SceneCanvas canvas) {
        float alpha = canvas.fade(FADE_TICKS);
        float open = canvas.part(0, 8);
        canvas.flat(POOL, 0.05f, POOL_RADIUS * Mth.lerp(open, 0.4f, 1), canvas.age() / 60, SceneCanvas.WHITE,
                open * alpha);
        VertexConsumer buffer = canvas.buffers().getBuffer(THREADS);
        float top = THREADS_HEIGHT * canvas.part(2, 12);
        float flow = canvas.age() * THREADS_SPEED;
        for (int i = 0; i < SIDES; i++) {
            float from = Mth.TWO_PI * i / SIDES;
            float to = Mth.TWO_PI * (i + 1) / SIDES;
            float u = i * 2f / SIDES;
            float nextU = (i + 1) * 2f / SIDES;
            canvas.point(buffer, x(from), top, z(from), u, flow, SceneCanvas.WHITE, 0); // They melt into the air
            canvas.point(buffer, x(from), 0, z(from), u, flow + 1, SceneCanvas.WHITE, alpha);
            canvas.point(buffer, x(to), 0, z(to), nextU, flow + 1, SceneCanvas.WHITE, alpha);
            canvas.point(buffer, x(to), top, z(to), nextU, flow, SceneCanvas.WHITE, 0);
        }
    }

    private static float x(float turn) {
        return THREADS_RADIUS * Mth.cos(turn);
    }

    private static float z(float turn) {
        return THREADS_RADIUS * Mth.sin(turn);
    }
}
