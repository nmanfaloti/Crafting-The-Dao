package net.ctd.ctdmod.client.flame.field;

import java.util.List;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.alchemy.flame.FallingLotus;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.flame.HeavenlyLotus;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Blast;
import net.minecraft.util.Mth;

/** The lotus that comes down from the sky, its ray, and its crash. */
public final class JudgementPainter implements FieldPainter<FallingLotus> {
    /** Radius of the flower compared to that of the attack. */
    private static final float WIDE = 0.62f;
    private static final float SPIN = 0.018f;
    private static final int RAYS = 9;

    @Override
    public void paint(FallingLotus attack, Scene scene) {
        float radius = attack.radius() * scene.size();
        float age = scene.age();
        float blown = attack.burstProgress(age);
        float high = attack.height(age) * radius;
        float ray = attack.shining(age);
        float near = Ease.ramp(age, 0, attack.descend());
        PoseStack pose = scene.pose();
        if (blown > 0) {
            Blast.render(pose, scene.buffers(), radius, blown, scene.rgb(), scene.accent(), scene.seed());
            float left = 1 - blown;
            Blast.flat(Effect.WAVE, pose, scene.buffers(), 0.3f, radius * (0.2f + 1.3f * blown), 0xFFFFFF, left, scene.seed() + 3);
            shaft(radius * 0.5f * left, radius * 2.5f, 0.9f * left * left, scene);
        }
        // the place where it will fall
        Blast.flat(Effect.WAVE, pose, scene.buffers(), radius, scene.rgb(), 0.65f * near * (1 - blown), scene.seed());
        Blast.flat(Effect.GLOW, pose, scene.buffers(), radius * 1.15f, scene.rgb(), (0.25f * near + 0.45f * ray) * (1 - blown), scene.seed());
        if (ray > 0) {
            shaft(radius * 0.30f * ray, high, 0.85f * ray, scene);
            for (int i = 0; i < RAYS; i++) {                                    // thin rays all round that sweep the ground
                float angle = Mth.TWO_PI * i / RAYS + age * 0.05f;
                Vector3f from = new Vector3f(Mth.cos(angle) * radius * 0.18f, high, Mth.sin(angle) * radius * 0.18f);
                Vector3f to = new Vector3f(Mth.cos(angle) * radius * 0.88f, 0, Mth.sin(angle) * radius * 0.88f);
                Aura.ribbon(Effect.BEAM, pose, scene.buffers(), List.of(to, from), along -> 1.1f * scene.size(), scene.rgb(), along -> 0.55f * ray, scene.seed() + i);
                Aura.draw(Effect.FIRE, pose, scene.buffers(), to.x, 1.3f, to.z, 1.5f, 0, scene.accent(), 0.7f * ray, scene.seed() + i * 2);
            }
            Blast.flat(Effect.WAVE, pose, scene.buffers(), 0.15f, radius * Mth.frac(age / attack.interval()), scene.accent(), 0.7f * ray * (1 - Mth.frac(age / attack.interval())), scene.seed() + 1);
        }
        float flower = radius * WIDE;
        pose.pushPose();
        pose.translate(0, high + 0.4, 0);
        Blast.facing(Effect.GLOW, pose, scene.buffers(), flower * 0.2f, flower * 1.7f, scene.rgb(), 0.55f * near * (1 - blown), scene.seed());
        Blast.facing(Effect.RAYS, pose, scene.buffers(), flower * 0.2f, flower * 2.1f, scene.accent(), (0.35f + 0.3f * ray) * near * (1 - blown), scene.seed());
        pose.mulPose(Axis.YP.rotation(age * SPIN));
        HeavenlyLotus.render(pose, scene.buffers(), flower, Ease.ramp(age, attack.descend() * 0.35f, attack.descend()) * (1 + 0.15f * blown),
                Math.min(1, age / 12) * (1 - Ease.ramp(blown, 0, 0.55f)), scene.rgb());
        pose.popPose();
    }

    private static void shaft(float width, float height, float strength, Scene scene) {
        List<Vector3f> line = List.of(new Vector3f(0, 0, 0), new Vector3f(0, height, 0));
        Aura.ribbon(Effect.BEAM, scene.pose(), scene.buffers(), line, along -> width * 2, scene.rgb(), along -> strength, scene.seed());
        Aura.ribbon(Effect.BEAM, scene.pose(), scene.buffers(), line, along -> width, 0xFFFFFF, along -> strength, scene.seed() + 5);
    }
}
