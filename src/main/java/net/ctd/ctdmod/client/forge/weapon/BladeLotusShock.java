package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.IronBrush;
import net.ctd.ctdmod.client.vfx.IronBrush.Matter;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Dozens of daggers open as the petals of a giant lotus, turn an instant on their threads, then shut on its heart. */
final class BladeLotusShock implements WorldEffect {
    private static final int VENOM = 0x35D67A;
    private static final int NIGHT = 0x8A4BE0;
    /** Each row of petals: how many, how far they rise when it is open, in radians, and how long they are, as a share of the flower. */
    private static final float[][] ROWS = {{14, 0.14f, 1}, {11, 0.52f, 0.86f}, {8, 0.95f, 0.70f}};
    /** Shut, they all stand up. */
    private static final float BUD = 1.35f;
    /** Ticks to open, to shut, and to be gone after that. */
    private static final float OPENS = 3.5f;
    private static final float SHUTS = 3;
    private static final float FADES = 6;
    private static final float TURNS = 0.05f;
    /** From the heart to the butt of a dagger, as a share of its petal. */
    private static final float ROOT = 0.42f;
    private static final float THICK = 0.055f;
    private static final float HEART = 0.55f;
    private static final int KNOTS = 6;
    private static final float CLEAR = 1.6f;
    private static final float SHAKE = 0.4f;

    private final Vec3 feet;
    private final float size;
    private final float hangs;
    private int age;

    /** @param size of the open flower, in blocks @param hangs ticks from its first blade to the moment it is shut */
    BladeLotusShock(Vec3 feet, float size, float hangs) {
        this.feet = feet;
        this.size = size;
        this.hangs = hangs;
        WorldEffects.sound(feet, SoundEvents.TRIDENT_THROW.value(), 1.4f, 1.5f);
        WorldEffects.sound(feet, SoundEvents.TRIDENT_RIPTIDE_1.value(), 1, 1.4f);
    }

    @Override
    public void tick() {
        age++;
        if (age == Math.round(hangs)) {
            WorldEffects.sound(feet, SoundEvents.PLAYER_ATTACK_CRIT, 2, 0.7f);
            WorldEffects.sound(feet, SoundEvents.TRIDENT_HIT, 2, 0.8f);
            WorldEffects.sound(feet, SoundEvents.CHAIN_BREAK, 1.6f, 0.7f);
        }
    }

    @Override
    public boolean isOver() {
        return age >= hangs + FADES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float open = 1 - (float) Math.pow(1 - Math.min(1, time / OPENS), 3);
        float shut = Mth.clamp((time - hangs + SHUTS) / SHUTS, 0, 1);
        float gone = Mth.clamp((time - hangs) / FADES, 0, 1);
        Vector3f heart = fx.local(feet).add(0, HEART, 0);
        LightBrush light = new LightBrush(new Matrix4f());
        IronBrush iron = new IronBrush();
        light.ground(LightBrush.Light.LOTUS, heart.x, heart.y - HEART + 0.06f, heart.z, size * open * (1 - 0.6f * shut), TURNS * time, VENOM, 0.8f * (1 - gone), 1);
        for (int row = 0; row < ROWS.length; row++) {
            float rise = Mth.lerp(shut * shut, Mth.lerp(open, BUD, ROWS[row][1]), BUD);
            float far = size * ROWS[row][2] * open * (1 - 0.35f * shut);
            int many = (int) ROWS[row][0];
            for (int i = 0; i < many; i++) {
                float angle = Mth.TWO_PI * (i + 0.5f * (row % 2)) / many + (row % 2 == 0 ? 1 : -1) * TURNS * time + 1.2f * shut;
                Vector3f flat = new Vector3f(Mth.cos(angle), 0, Mth.sin(angle));
                petal(iron, light, heart, flat, rise, far, (1 - gone) * light.away(new Vector3f(heart).fma(far * 0.5f, flat), CLEAR), row * 16 + i);
            }
        }
        flashes(light, heart, time, gone);
        iron.paint();
        light.paint();
    }

    /** A dagger on the spine of a petal of night, that a thread holds from the heart. */
    private void petal(IronBrush iron, LightBrush light, Vector3f heart, Vector3f flat, float rise, float far, float shown, int seed) {
        Vector3f way = new Vector3f(flat).mul(Mth.cos(rise)).add(0, Mth.sin(rise), 0);
        Vector3f across = new Vector3f(-flat.z, 0, flat.x);
        Vector3f tip = new Vector3f(heart).fma(far, way);
        Vector3f butt = new Vector3f(heart).fma(far * ROOT, way);
        Vector3f guard = new Vector3f(butt).lerp(tip, 0.28f);
        Vector3f belly = new Vector3f(butt).lerp(tip, 0.45f);
        float half = THICK * size * 0.2f + THICK;
        iron.bar(Matter.WOOD, butt, guard, half * 0.55f, half * 0.45f, 5, NIGHT, shown);
        iron.bar(Matter.IRON, new Vector3f(guard).fma(-half * 2.4f, across), new Vector3f(guard).fma(half * 2.4f, across), half * 0.5f, half * 0.5f, 4, VENOM, shown);
        iron.bar(Matter.NEEDLE, guard, belly, half * 0.8f, half * 1.2f, 4, VENOM, shown);
        iron.bar(Matter.NEEDLE, belly, tip, half * 1.2f, 0.004f, 4, VENOM, shown);
        Vector3f[] left = new Vector3f[KNOTS];
        Vector3f[] right = new Vector3f[KNOTS];
        for (int k = 0; k < KNOTS; k++) {
            float on = (float) k / (KNOTS - 1);
            Vector3f at = new Vector3f(heart).fma(far * (0.12f + 0.92f * on), way).add(0, -half * 1.5f, 0);
            float wide = 0.17f * far * Mth.sin(Mth.PI * (0.10f + 0.89f * on));
            left[k] = new Vector3f(at).fma(-wide, across);
            right[k] = new Vector3f(at).fma(wide, across);
        }
        light.trail(LightBrush.Light.VEIL, left, right, seed % 2 == 0 ? NIGHT : VENOM, 0.75f * shown, seed);
        light.line(LightBrush.Light.CUT, heart, butt, 0.03f, PikeShock.PALE, 0.7f * shown, seed);
        light.facing(LightBrush.Light.STAR, tip, 0.22f, seed, VENOM, 0.8f * shown, seed);
    }

    private void flashes(LightBrush light, Vector3f heart, float time, float gone) {
        float first = Math.min(1, time / (OPENS * 2));
        light.ground(LightBrush.Light.SHOCK, heart.x, heart.y - HEART + 0.08f, heart.z, size * 1.15f * first, NIGHT, 1 - first, 2);
        if (gone > 0) {
            light.ground(LightBrush.Light.SHOCK, heart.x, heart.y - HEART + 0.08f, heart.z, size * (0.3f + 0.9f * gone), VENOM, 1 - gone, 3);
            light.facing(LightBrush.Light.STAR, new Vector3f(heart).add(0, 0.8f, 0), size * 0.6f, 0, VENOM, 1 - gone, 4);
        }
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * Math.max(0, 1 - Math.abs(age + partialTick - hangs) / FADES);
    }

    @Override
    public Vec3 center() {
        return feet;
    }

    @Override
    public double reach() {
        return 48;
    }
}
