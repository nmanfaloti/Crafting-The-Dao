package net.ctd.ctdmod.client.flame.field;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.flame.BlackHole;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.BlackHoleLens;
import net.ctd.ctdmod.client.vfx.Blast;
import net.minecraft.util.Mth;

/** The black hole: the bent image, the lights it swallows, and its collapse. */
public final class BlackHolePainter implements FieldPainter<BlackHole> {
    private static final int STREAMS = 16;
    private static final int STREAM_POINTS = 14;

    @Override
    public void paint(BlackHole attack, Scene scene) {
        float radius = attack.radius() * scene.size();
        float age = scene.age();
        float core = attack.core(age) * scene.size();
        float blown = attack.burstProgress(age);
        PoseStack pose = scene.pose();
        if (blown > 0) {
            float left = (1 - blown) * (1 - blown);
            pose.pushPose();
            pose.translate(0, -Math.min(6.5, radius * 0.3), 0);
            Blast.render(pose, scene.buffers(), radius, blown, scene.rgb(), scene.accent(), scene.seed());
            pose.popPose();
            for (int i = 0; i < 3; i++) {                                       // rings that run away at every slant
                Vector3f u = new Vector3f(1, 0, 0).rotateZ(i * 1.05f).rotateY(i * 2);
                Vector3f v = new Vector3f(0, 0, 1).rotateZ(i * 1.05f).rotateY(i * 2);
                float size = radius * (0.2f + 1.3f * (1 - left));
                Aura.drawFixed(Effect.WAVE, pose, scene.buffers(), new Vector3f(), u.mul(size), v.mul(size), i == 1 ? 0xFFFFFF : scene.accent(), left, scene.seed() + i);
            }
            Blast.facing(Effect.GLOW, pose, scene.buffers(), 0, radius * 0.8f * left, 0xFFFFFF, left, scene.seed());
            return;
        }
        float shown = Math.min(1, age / attack.grow());
        for (int i = 0; i < STREAMS; i++) {                                     // torn light, spiralling in
            float life = Mth.frac(age * 0.022f + scene.chance(i));
            float start = Mth.TWO_PI * scene.chance(i + 20);
            float slant = (scene.chance(i + 40) - 0.35f) * 0.9f;
            List<Vector3f> points = new ArrayList<>(STREAM_POINTS);
            for (int j = 0; j < STREAM_POINTS; j++) {
                float k = Mth.clamp(life * 1.35f - 0.35f * j / STREAM_POINTS, 0, 1);
                float far = Mth.lerp((float) Math.pow(k, 0.8), radius * 0.75f, core * 0.9f);
                float angle = start + 3.4f * k * k;
                points.add(new Vector3f(Mth.cos(angle) * far, far * slant * (1 - 0.6f * k), Mth.sin(angle) * far));
            }
            Aura.ribbon(Effect.RIBBON, pose, scene.buffers(), points, along -> 0.42f * scene.size() * Math.min(1, along * 4) * (1 - along), i % 3 == 0 ? scene.accent() : scene.rgb(),
                    along -> shown * Mth.sin(life * Mth.PI) * (1 - along), scene.seed() + i);
        }
        Blast.facing(Effect.GLOW, pose, scene.buffers(), 0, core * 5, scene.rgb(), 0.25f * shown, scene.seed());
        // the image in a wider circle than the ball: the nearer the collapse, the brighter
        BlackHoleLens.render(pose, scene.buffers(), core, scene.accent(), shown);
    }
}
