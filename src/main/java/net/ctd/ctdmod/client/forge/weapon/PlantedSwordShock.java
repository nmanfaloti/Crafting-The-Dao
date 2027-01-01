package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.GreatSwords;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A sword of the sky falls, stays planted for a moment, and goes. */
final class PlantedSwordShock implements WorldEffect {
    /** Ticks to fall, to stay and to go. */
    static final int FALLS = 4;
    private static final float STAYS = 13;
    private static final float FADES = 8;
    private static final float FROM = 14;
    private static final float DEEP = 0.85f;
    private static final float SHAKE = 0.07f;

    private final Level level;
    private final Vec3 foot;
    private final Vector3f wide;
    private final float size;
    private int age;

    /** @param foot on the ground @param wide the way its guard goes @param size of the sword: see {@link GreatSwords} */
    PlantedSwordShock(Level level, Vec3 foot, Vector3f wide, float size) {
        this.level = level;
        this.foot = foot;
        this.wide = wide;
        this.size = size;
    }

    @Override
    public void tick() {
        if (++age != FALLS) {
            return;
        }
        WorldEffects.sound(foot, SoundEvents.ANVIL_LAND, 0.35f + 0.25f * size, Math.max(0.5f, 1.25f - 0.25f * size));
        WorldEffects.sound(foot, SoundEvents.TRIDENT_HIT_GROUND, 1.2f, 0.6f);
        BlockPos under = BlockPos.containing(foot.subtract(0, 0.2, 0));
        if (!level.getBlockState(under).isAir()) {
            WorldEffects.add(new QuakeShock(level, foot, under, 1.3f * size, SkyBladeShock.PALE, SkyBladeShock.AZURE));
        }
    }

    @Override
    public boolean isOver() {
        return age >= FALLS + STAYS + FADES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float down = Math.min(1, time / FALLS);
        float since = time - FALLS;
        float gone = Mth.clamp((since - STAYS) / FADES, 0, 1);
        float shakes = since < 0 ? 0 : 0.05f * Math.max(0, 1 - since / 8) * Mth.sin(since * 2.6f);
        Vector3f grip = new Vector3f(0, 1, 0).fma(shakes, wide).normalize();
        Vector3f across = new Vector3f(wide).fma(-wide.dot(grip), grip).normalize();
        Vector3f at = fx.local(foot);
        Vector3f point = new Vector3f(at).add(0, FROM * (1 - down * down), 0).fma(-DEEP * size * down, grip);
        LightBrush light = new LightBrush(new Matrix4f());
        GreatSwords.paint(fx, point, grip, across, size, SkyBladeShock.AZURE, Math.max(0.15f, 1 - Math.max(0, since) / 12), Math.min(1, time / 2) * (1 - gone) * light.away(at, 1.5f));
        if (since < 0) {
            light.line(LightBrush.Light.CUT, new Vector3f(point).add(0, GreatSwords.HIGH * size, 0), new Vector3f(point).add(0, (GreatSwords.HIGH + 4) * size, 0), 0.5f * size, SkyBladeShock.AZURE, down, 1);
            light.ground(LightBrush.Light.GROUND, at.x, at.y + 0.05f, at.z, 1.4f * size, SkyBladeShock.AZURE, 0.7f * down, 2);
        } else {
            float open = Mth.sqrt(Math.min(1, since / 9));
            light.ground(LightBrush.Light.SHOCK, at.x, at.y + 0.07f, at.z, 2.6f * size * open, SkyBladeShock.PALE, 1 - Math.min(1, since / 9), 3);
            light.ground(LightBrush.Light.GROUND, at.x, at.y + 0.05f, at.z, 1.6f * size, SkyBladeShock.AZURE, 0.8f * (1 - gone), 4);
            light.facing(LightBrush.Light.STAR, new Vector3f(at).add(0, 0.6f, 0), 1.2f * size, 0, SkyBladeShock.PALE, Math.max(0, 1 - since / 5), 5);
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        float since = age + partialTick - FALLS;
        return since < 0 ? 0 : SHAKE * size * Math.max(0, 1 - since / 7);
    }

    @Override
    public Vec3 center() {
        return foot;
    }

    @Override
    public double reach() {
        return 48;
    }
}
