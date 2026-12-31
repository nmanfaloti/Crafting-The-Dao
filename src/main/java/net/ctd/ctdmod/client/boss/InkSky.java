package net.ctd.ctdmod.client.boss;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.vfx.InkBrush;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The sky of the world of the head of Wudang: mountains painted on paper with a wet brush. When they hold nothing back any more, the paper is black and the ink white. */
final class InkSky extends BossSky {
    static final ResourceKey<Level> WORLD = world("ink_lake");

    InkSky() {
        super(WORLD, "ink_sky", new Vec3(0.05, 0.05, 0.06), new Vector3f(0.96f, 0.97f, 1), new Vector3f(0.74f, 0.76f, 0.84f));
        InkWater.lieUnder(this);
    }

    @Override
    protected WorldEffect air(ClientLevel level) {
        return new Drops(this, level);
    }

    /** Drops of both inks that leave the water and go up, as if nothing held them down. The water listens to it to know how the time goes. */
    private static final class Drops implements WorldEffect {
        private static final int MANY = 46;
        private static final double AROUND = 22;
        private static final double HIGH = 15;
        private static final float RISES = 0.0045f;
        private static final float FASTER = 0.008f;

        private final InkSky sky;
        private final ClientLevel level;
        private float gone;
        private float goneBefore;

        private Drops(InkSky sky, ClientLevel level) {
            this.sky = sky;
            this.level = level;
        }

        @Override
        public void tick() {
            goneBefore = gone;
            gone += RISES + FASTER * sky.fury(1);
        }

        @Override
        public boolean isOver() {
            return Minecraft.getInstance().level != level;
        }

        @Override
        public void render(FxBrush fx, float partialTick) {
            InkBrush ink = new InkBrush(fx);
            Vec3 middle = InkWater.middle(fx.camera());
            float time = Mth.lerp(partialTick, goneBefore, gone);
            for (int i = 0; i < MANY; i++) {
                float way = Mth.frac(time + i * 0.618f);
                double far = AROUND * Math.sqrt((i + 0.5) / MANY);
                float angle = i * 2.39996f - way * 0.8f;
                float size = (0.05f + 0.09f * Mth.frac(i * 0.37f)) * Mth.sin(Mth.PI * Math.min(1, way * 1.05f));
                ink.drop(middle.add(Mth.cos(angle) * far, way * way * HIGH + 0.1, Mth.sin(angle) * far), new Vec3(0, size * 5, 0), size, i % 2, 1, i);
            }
            ink.paint();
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
