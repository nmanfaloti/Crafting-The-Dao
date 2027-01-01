package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.WarPikes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Where a spear is planted, those of a whole line burst out of the ground around it, one circle after the other, and sink back. */
final class SpearCrownShock implements WorldEffect {
    private static final int CIRCLES = 3;
    /** Of the first circle, and how many more each of the next ones has. */
    private static final int FIRST = 6;
    private static final int MORE = 5;
    /** Ticks between two circles; to come out, to stay, to sink. */
    private static final float NEXT = 1.6f;
    private static final float RISES = 2.5f;
    private static final float STAYS = 9;
    private static final float SINKS = 6;
    /** How far they lean outwards: the first and the last circle, in radians. */
    private static final float UPRIGHT = 0.22f;
    private static final float LEANS = 0.62f;
    /** Of a spear, for a crown of one block. */
    private static final float SCALE = 0.17f;
    private static final float HIDDEN = 0.25f;
    private static final float CLEAR = 2;
    private static final float SHAKE = 0.1f;

    private final Vec3 middle;
    private final float size;
    private int age;

    /** @param middle on the ground @param size of its last circle, in blocks */
    SpearCrownShock(Vec3 middle, float size) {
        this.middle = middle;
        this.size = size;
        WorldEffects.sound(middle, SoundEvents.TRIDENT_HIT_GROUND, 2, 0.6f);
        WorldEffects.sound(middle, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4f, 0.8f);
        WorldEffects.sound(middle, SoundEvents.TRIDENT_RIPTIDE_1.value(), 1, 0.7f);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= NEXT * CIRCLES + RISES + STAYS + SINKS;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        Vector3f foot = fx.local(middle);
        float whole = SCALE * size;
        LightBrush light = new LightBrush(new Matrix4f());
        for (int circle = 0; circle < CIRCLES; circle++) {
            float since = time - NEXT * circle;
            if (since <= 0) {
                continue;
            }
            float share = (circle + 1f) / CIRCLES;
            float out = 1 - (float) Math.pow(1 - Math.min(1, since / RISES), 3);
            float gone = Mth.clamp((since - RISES - STAYS) / SINKS, 0, 1);
            float lean = Mth.lerp((float) circle / (CIRCLES - 1), UPRIGHT, LEANS);
            int many = FIRST + MORE * circle;
            for (int i = 0; i < many; i++) {
                float angle = Mth.TWO_PI * (i + 0.5f * (circle % 2)) / many;
                Vector3f away = new Vector3f(Mth.cos(angle), 0, Mth.sin(angle));
                Vector3f along = new Vector3f(away).mul(Mth.sin(lean)).add(0, Mth.cos(lean), 0);
                Vector3f ahead = new Vector3f(away).mul(Mth.cos(lean)).add(0, -Mth.sin(lean), 0);
                float under = WarPikes.HIGH * whole * (HIDDEN + (1 - HIDDEN) * (1 - out * (1 - gone * gone)));
                Vector3f at = new Vector3f(foot).fma(size * share * 0.8f, away).fma(-under, along);
                WarPikes.paint(fx, WarPikes.Model.PIKE, at, along, ahead, whole, PikeShock.CRIMSON, 1 - 0.6f * Math.min(1, since / STAYS), (1 - gone) * light.away(at, CLEAR));
            }
            float ring = Math.min(1, since / (RISES + 5));
            light.ground(LightBrush.Light.SHOCK, foot.x, foot.y + 0.07f, foot.z, size * share * (0.4f + 0.8f * ring), circle % 2 == 0 ? PikeShock.GLOWS : PikeShock.CRIMSON, 1 - ring, circle);
        }
        float glow = Mth.clamp(1 - time / (RISES + STAYS), 0, 1);
        light.ground(LightBrush.Light.GROUND, foot.x, foot.y + 0.05f, foot.z, size * 1.2f, PikeShock.CRIMSON, glow, 5);
        light.facing(LightBrush.Light.STAR, new Vector3f(foot).add(0, 0.6f, 0), size * 0.5f, 0, PikeShock.PALE, Math.max(0, 1 - time / 5), 6);
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * size * Math.max(0, 1 - (age + partialTick) / 8);
    }

    @Override
    public Vec3 center() {
        return middle;
    }

    @Override
    public double reach() {
        return 48;
    }
}
