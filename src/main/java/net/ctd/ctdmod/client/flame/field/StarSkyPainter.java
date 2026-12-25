package net.ctd.ctdmod.client.flame.field;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.flame.StarRain;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Blast;
import net.minecraft.util.Mth;

/** The night sky that opens over the place; the stars that fall from it are {@code FallingStar}s. */
public final class StarSkyPainter implements FieldPainter<StarRain> {
    /** Height of the sky compared to the radius of the attack, and at least, in blocks. */
    private static final float HIGH = 0.85f;
    private static final float LEAST = 13;
    private static final int LIGHTS = 9;

    public static float height(float radius) {
        return Math.max(LEAST, radius * HIGH);
    }

    @Override
    public void paint(StarRain attack, Scene scene) {
        float radius = attack.radius() * scene.size();
        float open = attack.gloom(scene.age());
        float high = height(radius);
        PoseStack pose = scene.pose();
        Blast.flat(Effect.GLOW, pose, scene.buffers(), high + 1.2f, radius * 2.1f * open, scene.rgb(), 0.6f * open, scene.seed());
        Blast.flat(Effect.NIGHT, pose, scene.buffers(), high, radius * 1.75f * open, scene.accent(), Math.min(1, open * 1.6f), scene.seed());
        Blast.flat(Effect.GLOW, pose, scene.buffers(), radius * 1.1f, scene.rgb(), 0.35f * open, scene.seed());                 // its light on the ground
        for (int i = 0; i < LIGHTS; i++) {                                     // dust of stars drifting down
            float angle = Mth.TWO_PI * scene.chance(i);
            float far = radius * Mth.sqrt(scene.chance(i + 30));
            float down = Mth.frac(scene.age() * 0.012f + scene.chance(i + 60));
            Aura.draw(Effect.SPARKS, pose, scene.buffers(), Mth.cos(angle) * far, high * (1 - down), Mth.sin(angle) * far, 2.4f, 0, scene.accent(),
                    open * Mth.sin(down * Mth.PI), scene.seed() + i);
        }
    }
}
