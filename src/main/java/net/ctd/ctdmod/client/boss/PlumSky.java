package net.ctd.ctdmod.client.boss;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The sky of the world of the head of Mount Hua: a morning over a sea of clouds, that turns red when they hold nothing back any more. */
final class PlumSky extends CloudSky {
    static final ResourceKey<Level> WORLD = world("plum_peak");

    PlumSky() {
        super(WORLD, "plum_sky", new Vec3(0.42, 0.06, 0.09), new Vector3f(1), new Vector3f(0.95f, 0.52f, 0.50f));
    }

    @Override
    protected WorldEffect air(ClientLevel level) {
        return new Wind(level);
    }

    // ------------------------------------------------------------------ petals in the wind

    /** They cross the place all the time; it also darkens the day when the sky is red. */
    private final class Wind implements WorldEffect {
        private static final int MANY = 5;
        private static final double AROUND = 22;
        private static final Vec3 BLOWS = new Vec3(0.34, 0.03, 0.16);
        private static final float DARK = 0.45f;

        private final ClientLevel level;
        private final Petals petals = new Petals(new ArtColor(0xF58CB0, 0xFFD9E6), LightBrush.Light.PETAL);

        private Wind(ClientLevel level) {
            this.level = level;
        }

        private static Vec3 eyes() {
            return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        }

        @Override
        public void tick() {
            Vec3 eyes = eyes();
            for (int i = 0; i < MANY; i++) {
                petals.fling(eyes.add((petals.draw() * 2 - 1.3) * AROUND, petals.draw() * 12 - 3, (petals.draw() * 2 - 1.2) * AROUND), BLOWS.scale(1 + fury(1)), 0.08);
            }
            petals.tick();
        }

        @Override
        public boolean isOver() {
            return Minecraft.getInstance().level != level;
        }

        @Override
        public void render(FxBrush fx, float partialTick) {
            LightBrush light = new LightBrush(new Matrix4f());
            petals.draw(fx, light, partialTick);
            light.paint();
        }

        @Override
        public float gloom(float partialTick) {
            return DARK * fury(partialTick);
        }

        @Override
        public Vec3 center() {
            return eyes();
        }

        @Override
        public double reach() {
            return 64;
        }
    }
}
