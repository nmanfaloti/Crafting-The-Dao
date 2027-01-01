package net.ctd.ctdmod.client.boss;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The sky of the world of the Heavenly Demon: a black sun with a crown of red. When they hold nothing back any more, it opens and all burns. */
final class EclipseSky extends BossSky {
    static final ResourceKey<Level> WORLD = world("black_throne");

    EclipseSky() {
        super(WORLD, "eclipse_sky", new Vec3(0.20, 0.02, 0.04), new Vector3f(0.98f, 0.62f, 0.56f), new Vector3f(1.0f, 0.46f, 0.40f));
    }

    @Override
    protected WorldEffect air(ClientLevel level) {
        return new Embers(this, level);
    }

    /** Ash goes up slowly, some of it still red. */
    private static final class Embers implements WorldEffect {
        private static final int MANY = 90;
        private static final int CALM = 45;
        private static final double AROUND = 18;
        private static final double HIGH = 12;
        private static final float RISES = 0.05f;
        private static final int RED = 0xFF3A2A;

        private final EclipseSky sky;
        private final ClientLevel level;
        private int age;

        private Embers(EclipseSky sky, ClientLevel level) {
            this.sky = sky;
            this.level = level;
        }

        @Override
        public void tick() {
            age++;
        }

        @Override
        public boolean isOver() {
            return Minecraft.getInstance().level != level;
        }

        @Override
        public void render(FxBrush fx, float partialTick) {
            Vec3 eye = center();
            float time = age + partialTick;
            LightBrush light = new LightBrush(new Matrix4f());
            int many = (int) Mth.lerp(sky.fury(partialTick), CALM, MANY);
            for (int i = 0; i < many; i++) {
                // each keeps its place in the world, repeated around the eye
                double x = around(eye.x, i * 7.31 + 1.6 * Mth.sin(time * 0.017f + i), AROUND);
                double z = around(eye.z, i * 11.17 + 1.6 * Mth.cos(time * 0.013f + i * 2), AROUND);
                double y = around(eye.y, i * 3.71 + time * RISES * (0.6 + 0.1 * (i % 9)), HIGH);
                float beats = 0.5f + 0.5f * Mth.sin(time * 0.15f + i * 2.3f);
                float edge = (float) Mth.clamp((HIGH - Math.abs(y - eye.y)) / 3, 0, 1);
                light.facing(LightBrush.Light.SPARK, fx.local(new Vec3(x, y, z)), 0.05f + 0.03f * (i % 4), i, RED, (0.35f + 0.6f * beats) * edge, i);
            }
            light.paint();
        }

        private static double around(double eye, double place, double half) {
            return eye - half + Mth.positiveModulo(place - eye + half, 2 * half);
        }

        @Override
        public Vec3 center() {
            return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        }

        @Override
        public double reach() {
            return 64;
        }
    }
}
