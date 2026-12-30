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

/** The sky of the world of the head of Shaolin: a golden sun over the clouds, around which a wheel lights up when they hold nothing back any more. */
final class TempleSky extends CloudSky {
    static final ResourceKey<Level> WORLD = world("golden_temple");

    TempleSky() {
        super(WORLD, "temple_sky", new Vec3(0.40, 0.08, 0.04), new Vector3f(1, 0.94f, 0.80f), new Vector3f(1, 0.62f, 0.42f));
    }

    @Override
    protected WorldEffect air(ClientLevel level) {
        return new Embers(level);
    }

    /** Dust of gold, that goes up slowly as from incense. */
    private static final class Embers implements WorldEffect {
        private static final double AROUND = 20;
        private static final Vec3 RISES = new Vec3(0.02, 0.09, 0.01);

        private final ClientLevel level;
        private final Petals embers = new Petals(new ArtColor(0xFFB52E, 0xFFE9A8), LightBrush.Light.STAR);

        private Embers(ClientLevel level) {
            this.level = level;
        }

        @Override
        public void tick() {
            embers.fling(center().add((embers.draw() * 2 - 1) * AROUND, embers.draw() * 8 - 4, (embers.draw() * 2 - 1) * AROUND), RISES, 0.03);
            embers.tick();
        }

        @Override
        public boolean isOver() {
            return Minecraft.getInstance().level != level;
        }

        @Override
        public void render(FxBrush fx, float partialTick) {
            LightBrush light = new LightBrush(new Matrix4f());
            embers.draw(fx, light, partialTick);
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
