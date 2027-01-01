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

/** The sky of the world of the head of the Taoists: a river of stars, and the Dipper that turns around the North Star, that burns when they hold nothing back any more. */
final class StarSky extends BossSky {
    static final ResourceKey<Level> WORLD = world("star_terrace");

    StarSky() {
        super(WORLD, "star_sky", new Vec3(0.05, 0.08, 0.22), new Vector3f(0.70f, 0.76f, 1.00f), new Vector3f(0.92f, 0.76f, 0.80f));
    }

    @Override
    protected WorldEffect air(ClientLevel level) {
        return new StarDust(level);
    }

    /** Dust of stars, that rises. */
    private static final class StarDust implements WorldEffect {
        private static final double AROUND = 20;
        private static final Vec3 DRIFTS = new Vec3(0.01, 0.045, 0.01);

        private final ClientLevel level;
        private final Petals dust = new Petals(new ArtColor(0xFFB648, 0xBFD2FF), LightBrush.Light.STAR);

        private StarDust(ClientLevel level) {
            this.level = level;
        }

        @Override
        public void tick() {
            dust.fling(center().add((dust.draw() * 2 - 1) * AROUND, dust.draw() * 8 - 3, (dust.draw() * 2 - 1) * AROUND), DRIFTS, 0.03);
            dust.tick();
        }

        @Override
        public boolean isOver() {
            return Minecraft.getInstance().level != level;
        }

        @Override
        public void render(FxBrush fx, float partialTick) {
            LightBrush light = new LightBrush(new Matrix4f());
            dust.draw(fx, light, partialTick);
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
