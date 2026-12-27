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

/** The sky of the world of the head of the Peng: a full moon over the bamboo, that turns to amber as the eye of a tiger. */
final class BambooSky extends BossSky {
    static final ResourceKey<Level> WORLD = world("bamboo_grove");

    BambooSky() {
        super(WORLD, "bamboo_sky", new Vec3(0.20, 0.09, 0.04), new Vector3f(0.38f, 0.38f, 0.84f), new Vector3f(0.84f, 0.42f, 0.36f));
    }

    @Override
    protected WorldEffect air(ClientLevel level) {
        return new Leaves(level);
    }

    /** They fall all the time, slowly. */
    private static final class Leaves implements WorldEffect {
        private static final double AROUND = 18;
        private static final Vec3 FALLS = new Vec3(0.05, -0.05, 0.03);

        private final ClientLevel level;
        private final Petals leaves = new Petals(new ArtColor(0x35552E, 0x86A66A), LightBrush.Light.SHARD);

        private Leaves(ClientLevel level) {
            this.level = level;
        }

        @Override
        public void tick() {
            leaves.fling(center().add((leaves.draw() * 2 - 1) * AROUND, leaves.draw() * 9 + 1, (leaves.draw() * 2 - 1) * AROUND), FALLS, 0.04);
            leaves.tick();
        }

        @Override
        public boolean isOver() {
            return Minecraft.getInstance().level != level;
        }

        @Override
        public void render(FxBrush fx, float partialTick) {
            LightBrush light = new LightBrush(new Matrix4f());
            leaves.draw(fx, light, partialTick);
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
