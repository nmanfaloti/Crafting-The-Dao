package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.GoldenHand;
import net.ctd.ctdmod.combat.feat.PalmFeat;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A hand of light leaves the palm that strikes, grows as it goes, and stops as if on a wall. */
final class PalmShock implements WorldEffect {
    static final int GOLD = 0xFFB52E;
    static final int BRIGHT = 0xFFE9A8;
    /** Ticks to get there, and to vanish. */
    private static final float GOES = PalmFeat.GOES;
    private static final float FADES = 6;
    /** The light it leaves behind it. */
    private static final int WAKE = 7;
    private static final float WAKE_WIDE = 0.10f;
    private static final float BESIDE = 0.62f;
    private static final float SMALL = 0.35f;
    private static final float SHAKE = 0.16f;
    private static final float CLEAR = 1.6f;
    private static final float GOLDEN = 2.4f;

    private final Vec3 at;
    private final Vector3f way;
    private final Vector3f aside;
    private final Vector3f fingers;
    private final float size;
    private final float far;
    private final boolean right;
    private int age;

    /** @param size half of its height, in blocks @param roll which way its fingers lean, in radians: a left hand leans to the left */
    PalmShock(Vec3 at, Vector3f way, float size, float far, float roll) {
        this.way = way;
        this.size = size;
        this.far = far;
        right = roll >= 0;
        Vector3f beside = new Vector3f(way).cross(0, 1, 0).normalize();
        // two that leave together are side by side
        this.at = at.add(new Vec3(beside).scale(Math.signum(roll) * BESIDE * size));
        aside = beside.rotateAxis(roll, way.x, way.y, way.z);
        fingers = new Vector3f(aside).cross(way);
        WorldEffects.sound(at, SoundEvents.BELL_BLOCK, 0.6f + 0.6f * size, 1.35f - 0.25f * size);
        WorldEffects.sound(at, SoundEvents.PLAYER_ATTACK_STRONG, 0.8f, 0.6f);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= GOES + FADES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float left = 1 - Mth.clamp(time / GOES, 0, 1);
        float gone = Mth.clamp((time - GOES) / FADES, 0, 1);
        Vector3f from = fx.local(at);
        LightBrush light = new LightBrush(new Matrix4f());
        float open = 1 - left * left;
        float half = size * Mth.lerp(open, SMALL, 1);
        Vector3f middle = new Vector3f(from).fma(far * open, way);
        GoldenHand.paint(fx, middle, way, fingers, half, right, GOLD, 1 - gone * gone);
        for (int i = 0; i < WAKE; i++) {
            float angle = i * GOLDEN;
            Vector3f tip = new Vector3f(middle).fma(0.55f * half * Mth.cos(angle), aside).fma(0.7f * half * Mth.sin(angle), fingers).fma(-0.15f * half, way);
            Vector3f tail = new Vector3f(tip).fma(-far * open * (0.5f + 0.06f * i), way);
            light.line(LightBrush.Light.CUT, tail, tip, WAKE_WIDE * size, GOLD, 0.7f * (1 - gone) * light.away(tail, CLEAR), i);
        }
        float burst = Mth.clamp((time - GOES) / 4 + 0.5f, 0, 1);
        light.quad(LightBrush.Light.SHOCK, new Vector3f(middle).fma(0.25f * half, way), new Vector3f(aside).mul(half * (0.8f + 1.3f * burst)), new Vector3f(fingers).mul(half * (0.8f + 1.3f * burst)), BRIGHT, burst * (1 - burst) * 3, 4);
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * size * Math.max(0, 1 - (age + partialTick) / GOES);
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 48;
    }
}
