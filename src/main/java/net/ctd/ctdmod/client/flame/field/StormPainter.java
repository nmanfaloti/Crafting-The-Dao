package net.ctd.ctdmod.client.flame.field;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.flame.DragonStorm;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Blast;
import net.ctd.ctdmod.client.vfx.DragonBody;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** The black clouds, and two of the nine dragons turning under them; those that dive are {@code DivingDragon}s. */
public final class StormPainter implements FieldPainter<DragonStorm> {
    /** Height of the clouds compared to the radius of the attack, and at least, in blocks. */
    private static final float HIGH = 0.75f;
    private static final float LEAST = 11;
    private static final int LAYERS = 6;
    private static final float THICK = 3.5f;
    private static final int WAITING = 2;
    private static final int BILLOWS = 16;

    /** Height of the clouds of a storm of this radius, over the ground. */
    public static float height(float radius) {
        return Math.max(LEAST, radius * HIGH);
    }

    @Override
    public void paint(DragonStorm attack, Scene scene) {
        float radius = attack.radius() * scene.size();
        float shown = attack.gloom(scene.age());
        float high = height(radius);
        PoseStack pose = scene.pose();
        double eye = scene.field().getY() - Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().y;
        boolean below = eye + high > 0;
        float flicker = Math.max(0, Mth.sin(scene.age() * 1.9f) * Mth.sin(scene.age() * 0.73f + 1));                // lightning inside
        for (int i = 0; i < LAYERS; i++) {
            int layer = below ? LAYERS - 1 - i : i;                             // the farthest from the eye first
            float up = (float) layer / (LAYERS - 1);
            Blast.flat(Effect.CLOUD, pose, scene.buffers(), high + up * THICK, radius * 1.35f * (0.5f + 0.5f * shown) * (0.8f + 0.2f * Mth.sin(up * Mth.PI)),
                    scale(scene.rgb(), 0.25f + 0.75f * flicker), shown * 0.85f, scene.seed() + layer);
        }
        for (int i = 0; i < BILLOWS; i++) {                                     // clouds hanging under the others: seen from the side, they are not flat
            float angle = 2.4f * i + scene.age() * 0.008f;
            float far = radius * 1.15f * Mth.sqrt((i + 0.5f) / BILLOWS) * (0.5f + 0.5f * shown);
            Aura.draw(Effect.MIST, pose, scene.buffers(), Mth.cos(angle) * far, high + 0.8f + scene.chance(i), Mth.sin(angle) * far, radius * 0.36f, 0,
                    scale(scene.rgb(), 0.45f + 0.55f * flicker), shown * 0.8f, scene.seed() + i);
        }
        Blast.flat(Effect.GLOW, pose, scene.buffers(), radius, scene.rgb(), shown * (0.18f + 0.3f * flicker), scene.seed());
        int left = attack.dragons() - Mth.floor((scene.age() - attack.gather()) / attack.interval());
        for (int i = 0; i < Math.min(WAITING, left); i++) {
            float turn = scene.age() * 0.075f + Mth.PI * i;
            float wide = radius * (0.38f + 0.14f * i);
            float scale = 0.95f * scene.size();
            DragonBody.render(pose, scene.buffers(), behind -> {
                float angle = turn - behind / wide;
                return new Vector3f(Mth.cos(angle) * wide, high - 1.6f + 0.9f * Mth.sin(angle * 3 + scene.age() * 0.05f), Mth.sin(angle) * wide);
            }, null, scale, true, scene.rgb(), Ease.ramp(scene.age(), 6, attack.gather()) * shown, scene.seed() + i);
        }
    }

    private static int scale(int rgb, float by) {
        return Math.round((rgb >> 16 & 0xFF) * by) << 16 | Math.round((rgb >> 8 & 0xFF) * by) << 8 | Math.round((rgb & 0xFF) * by);
    }
}
