package net.ctd.ctdmod.client.boss;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.client.vfx.WarPikes;
import net.ctd.ctdmod.combat.foe.boss.world.Places;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The sky of the world of the head of the Yang: a sun as wide as a hill goes down behind an army that stands on the horizon. It bleeds when they hold nothing back any more. */
final class SunsetSky extends BossSky {
    static final ResourceKey<Level> WORLD = world("sunset_field");

    SunsetSky() {
        super(WORLD, "sunset_sky", new Vec3(0.30, 0.02, 0.03), new Vector3f(1, 0.74f, 0.56f), new Vector3f(1, 0.44f, 0.36f));
    }

    @Override
    protected WorldEffect air(ClientLevel level) {
        return new Field(level);
    }

    /** The spears that a battle left all around, and the ashes that the wind carries over them. */
    private static final class Field implements WorldEffect {
        private static final int QUARTERS = 4;
        private static final double AROUND = 20;
        private static final Vec3 WIND = new Vec3(0.16, 0.02, 0.05);
        private static final int GLOWS = 0xFF7A3C;

        private final ClientLevel level;
        private final Petals ashes = new Petals(new ArtColor(0xF0322E, 0xFFC08A), LightBrush.Light.STAR);

        private Field(ClientLevel level) {
            this.level = level;
        }

        @Override
        public void tick() {
            ashes.fling(center().add((ashes.draw() * 2 - 1) * AROUND, ashes.draw() * 8 - 3, (ashes.draw() * 2 - 1) * AROUND), WIND, 0.03);
            ashes.tick();
        }

        @Override
        public boolean isOver() {
            return Minecraft.getInstance().level != level;
        }

        @Override
        public void render(FxBrush fx, float partialTick) {
            Vector3f middle = fx.local(Places.near(center()));
            for (int i = 0; i < QUARTERS; i++) {
                float turn = (float) Math.PI * 2 * i / QUARTERS;
                WarPikes.paint(fx, WarPikes.Model.FIELD, middle, new Vector3f(0, 1, 0), new Vector3f((float) Math.cos(turn), 0, (float) Math.sin(turn)), 1, GLOWS, 0, 1);
            }
            LightBrush light = new LightBrush(new Matrix4f());
            ashes.draw(fx, light, partialTick);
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
