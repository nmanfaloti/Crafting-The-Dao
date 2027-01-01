package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A spear goes once round, and the fire it lights runs away from it on the ground: one ring of flames that grows and dies. */
final class FlameWheelShock implements WorldEffect {
    private static final int GOLD = 0xFF8420;
    /** Ticks it runs, and how far it already is when it is lit, as a share of its size. */
    private static final float RUNS = 11;
    private static final float LIT = 0.35f;
    /** Tongues for each block of its size, and how high they are for a size of 1, in blocks. */
    private static final int TONGUES = 4;
    private static final float HIGH = 0.24f;
    private static final float WIDE = 3.4f;
    private static final float LIFT = 0.06f;
    private static final float CLEAR = 1.8f;
    private static final float SHAKE = 0.05f;

    private final Vec3 middle;
    private final float size;
    private int age;

    /** @param middle on the ground @param size how far it goes, in blocks */
    FlameWheelShock(Vec3 middle, float size) {
        this.middle = middle;
        this.size = size;
        WorldEffects.sound(middle, SoundEvents.FIRECHARGE_USE, 1.2f, 0.7f);
        WorldEffects.sound(middle, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.55f);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= RUNS;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = Math.min(1, (age + partialTick) / RUNS);
        float far = size * Mth.lerp(1 - (1 - time) * (1 - time), LIT, 1);
        float left = 1 - time * time * time;
        float high = HIGH * size * Mth.sin(Mth.PI * Math.min(1, 0.25f + 0.75f * time));
        Vector3f foot = fx.local(middle).add(0, LIFT, 0);
        LightBrush light = new LightBrush(new Matrix4f());
        light.ground(LightBrush.Light.SHOCK, foot.x, foot.y, foot.z, far * 1.08f, PikeShock.CRIMSON, left, 1);
        light.ground(LightBrush.Light.SHOCK, foot.x, foot.y, foot.z, far, GOLD, left, 2);
        light.ground(LightBrush.Light.GROUND, foot.x, foot.y, foot.z, far, PikeShock.CRIMSON, 0.5f * left, 3);
        int tongues = Math.round(TONGUES * size);
        float half = WIDE * Mth.PI * far / tongues;
        for (int i = 0; i < tongues; i++) {
            float angle = Mth.TWO_PI * i / tongues;
            float own = high * (0.7f + 0.3f * Mth.sin(i * 2.4f));
            Vector3f at = new Vector3f(foot).add(far * Mth.cos(angle), own, far * Mth.sin(angle));
            Vector3f along = new Vector3f(-Mth.sin(angle), 0, Mth.cos(angle)).mul(half);
            light.quad(LightBrush.Light.FLAME, at, along, new Vector3f(0, own, 0), i % 3 == 0 ? GOLD : PikeShock.CRIMSON, left * light.away(at, CLEAR), i);
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * size * Math.max(0, 1 - (age + partialTick) / RUNS);
    }

    @Override
    public Vec3 center() {
        return middle;
    }

    @Override
    public double reach() {
        return 40;
    }
}
