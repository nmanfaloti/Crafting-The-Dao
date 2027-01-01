package net.ctd.ctdmod.client.boss;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.client.vfx.GreatSwords;
import net.ctd.ctdmod.combat.foe.boss.world.Places;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The sky of the world of the head of the Namgung: all of it is azure, over a sea of clouds where swords as high as towers stand. */
final class AzureSky extends BossSky {
    static final ResourceKey<Level> WORLD = world("azure_palace");

    AzureSky() {
        super(WORLD, "azure_sky", new Vec3(0.05, 0.12, 0.34), new Vector3f(1.0f, 1.0f, 1.0f), new Vector3f(0.70f, 0.82f, 1.0f));
    }

    @Override
    protected WorldEffect air(ClientLevel level) {
        return new Swords(level);
    }

    /** Those that stand on the rocks all around, and the light that the wind carries. */
    private static final class Swords implements WorldEffect {
        private static final double AROUND = 20;
        private static final Vec3 WIND = new Vec3(0.07, 0.03, 0.02);
        private static final int AZURE = 0x4A94FF;
        private static final float DEEP = 0.7f;

        private final ClientLevel level;
        private final Petals motes = new Petals(new ArtColor(0x7FB8FF, 0xFFFFFF), LightBrush.Light.STAR);

        private Swords(ClientLevel level) {
            this.level = level;
        }

        @Override
        public void tick() {
            motes.fling(center().add((motes.draw() * 2 - 1) * AROUND, motes.draw() * 8 - 3, (motes.draw() * 2 - 1) * AROUND), WIND, 0.03);
            motes.tick();
        }

        @Override
        public boolean isOver() {
            return Minecraft.getInstance().level != level;
        }

        @Override
        public void render(FxBrush fx, float partialTick) {
            Vec3 middle = Places.near(center());
            LightBrush light = new LightBrush(new Matrix4f());
            for (Places.Stand stand : Places.AZURE_SWORDS) {
                float turn = stand.degrees() * Mth.DEG_TO_RAD;
                Vec3 foot = middle.add(Mth.sin(turn) * stand.far(), stand.high() - DEEP * stand.size(), -Mth.cos(turn) * stand.far());
                // each leans a little, its flat side to the court
                Vector3f grip = new Vector3f(Mth.cos(turn), 0, Mth.sin(turn)).mul(0.10f * Mth.sin(stand.degrees() * 2.3f)).add(0, 1, 0).normalize();
                Vector3f wide = new Vector3f(Mth.cos(turn), 0, Mth.sin(turn));
                wide.fma(-wide.dot(grip), grip).normalize();
                GreatSwords.paint(fx, fx.local(foot), grip, wide, stand.size(), AZURE, 0.12f, 1);
            }
            motes.draw(fx, light, partialTick);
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
