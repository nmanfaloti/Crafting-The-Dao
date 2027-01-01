package net.ctd.ctdmod.client.boss;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The sky of the world of the head of the Tang: a thin moon over a sea of poisoned mist; a web is spun between its stars when they hold nothing back any more. */
final class GardenSky extends BossSky {
    static final ResourceKey<Level> WORLD = world("poison_garden");

    GardenSky() {
        super(WORLD, "garden_sky", new Vec3(0.04, 0.10, 0.07), new Vector3f(0.62f, 0.60f, 0.86f), new Vector3f(0.52f, 0.78f, 0.62f));
    }

    @Override
    protected WorldEffect air(ClientLevel level) {
        return new Spores(level);
    }

    /** Spores that shine, green and violet, and never seem to come down. */
    private static final class Spores implements WorldEffect {
        private static final double AROUND = 20;
        private static final Vec3 DRIFTS = new Vec3(0.02, 0.025, -0.015);

        private final ClientLevel level;
        private final Petals spores = new Petals(new ArtColor(0x35D67A, 0xC58BFF), LightBrush.Light.STAR);

        private Spores(ClientLevel level) {
            this.level = level;
        }

        @Override
        public void tick() {
            spores.fling(center().add((spores.draw() * 2 - 1) * AROUND, spores.draw() * 8 - 3, (spores.draw() * 2 - 1) * AROUND), DRIFTS, 0.03);
            spores.tick();
        }

        @Override
        public boolean isOver() {
            return Minecraft.getInstance().level != level;
        }

        @Override
        public void render(FxBrush fx, float partialTick) {
            LightBrush light = new LightBrush(new Matrix4f());
            spores.draw(fx, light, partialTick);
            light.paint();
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
