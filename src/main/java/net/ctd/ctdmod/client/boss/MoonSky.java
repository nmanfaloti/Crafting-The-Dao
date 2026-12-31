package net.ctd.ctdmod.client.boss;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.combat.foe.boss.world.Places;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The sky of the world of the lord of the tide: a moon far too large over a sea without a wave. When they hold nothing back any more, it comes down to the water. */
final class MoonSky extends BossSky {
    static final ResourceKey<Level> WORLD = world("moon_tide");

    MoonSky() {
        super(WORLD, "moon_sky", new Vec3(0.03, 0.05, 0.13), new Vector3f(0.62f, 0.72f, 0.98f), new Vector3f(0.70f, 0.78f, 1.0f));
        TideWater.lieUnder(this);
    }

    @Override
    protected WorldEffect air(ClientLevel level) {
        return new Rain(this, level);
    }

    /** Thin and slow; it falls thicker in the end. Each drop leaves a ring on the water. */
    private static final class Rain implements WorldEffect {
        private static final int MANY = 150;
        private static final int CALM = 60;
        private static final double AROUND = 17;
        private static final double HIGH = 13;
        private static final float FALLS = 0.040f;
        private static final float RING = 0.14f;
        private static final int DROP = 0xBFD4FF;
        private static final int WATER = 0x5F86D8;

        private final MoonSky sky;
        private final ClientLevel level;
        private int age;

        private Rain(MoonSky sky, ClientLevel level) {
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
            double ground = Places.near(eye).y + 0.03;
            LightBrush light = new LightBrush(new Matrix4f());
            int many = (int) Mth.lerp(sky.fury(partialTick), CALM, MANY);
            for (int i = 0; i < many; i++) {
                float whole = (age + partialTick) * FALLS + i * 0.618f;
                int turn = Mth.floor(whole);
                float way = whole - turn;
                // each time it falls somewhere else, in a square of the world that goes with the eye
                double x = around(eye.x, i * 7.31 + turn * 3.77);
                double z = around(eye.z, i * 4.93 + turn * 9.13);
                if (way < 1 - RING) {
                    double y = ground + HIGH * (1 - way / (1 - RING));
                    Vector3f at = fx.local(new Vec3(x, y, z));
                    light.line(LightBrush.Light.SPARK, new Vector3f(at).add(0.05f, 0.75f, 0), at, 0.016f, DROP, 0.55f, i);
                } else {
                    float opens = (way - 1 + RING) / RING;
                    Vector3f at = fx.local(new Vec3(x, ground, z));
                    light.ground(LightBrush.Light.SHOCK, at.x, at.y, at.z, 0.1f + 0.5f * opens, 0, WATER, 0.6f * (1 - opens), i);
                }
            }
            light.paint();
        }

        private static double around(double eye, double which) {
            double side = 2 * AROUND;
            return eye - AROUND + Mth.positiveModulo(which * 5.17 - eye + AROUND, side);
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
