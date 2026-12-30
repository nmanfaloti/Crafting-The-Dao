package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.GoldenHand;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A hand of light falls flat on the ground, or bursts out of it. */
final class StampShock implements WorldEffect {
    private static final float FALLS_FROM = 6;
    /** How deep it comes from, and how high it stops, for a hand of 1. */
    private static final float DEEP = 1.1f;
    private static final float OVER = 1.5f;
    /** A hand that lies is not in the ground, for a hand of 1. */
    private static final float LIES = 0.16f;
    /** Ticks it stays, and to vanish. */
    private static final float STAYS = 3;
    private static final float FADES = 6;
    private static final int LINES = 9;
    private static final float GOLDEN = 2.4f;
    private static final float SHAKE = 0.22f;

    private final Vec3 place;
    private final Vector3f way;
    private final float size;
    private final float lands;
    private final boolean rises;
    private int age;

    /** @param place on the ground @param way where its fingers point, level @param size half of its length, in blocks @param lands ticks before it does */
    StampShock(Vec3 place, Vector3f way, float size, float lands, boolean rises) {
        this.place = place;
        this.way = way;
        this.size = size;
        this.lands = Math.max(1, lands);
        this.rises = rises;
    }

    @Override
    public void tick() {
        if (++age == Math.round(lands)) {
            WorldEffects.sound(place, SoundEvents.MACE_SMASH_GROUND, 0.9f, 0.75f);
            WorldEffects.sound(place, SoundEvents.BELL_BLOCK, 0.7f + 0.5f * size, 1.1f - 0.2f * size);
        }
    }

    @Override
    public boolean isOver() {
        return age >= lands + STAYS + FADES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float come = Mth.clamp(time / lands, 0, 1);
        float since = time - lands;
        float shown = 1 - Mth.clamp((since - STAYS) / FADES, 0, 1);
        float high = size * (rises ? Mth.lerp((float) Math.sqrt(come), -DEEP, OVER) : LIES) + (rises ? 0 : FALLS_FROM * (1 - come * come));
        Vector3f ground = fx.local(place);
        Vector3f middle = new Vector3f(ground).add(0, high, 0);
        GoldenHand.paint(fx, middle, new Vector3f(0, rises ? 1 : -1, 0), way, size, !rises, PalmShock.GOLD, shown);
        LightBrush light = new LightBrush(new Matrix4f());
        light.ground(LightBrush.Light.SEAL, ground.x, ground.y + 0.06f, ground.z, size * 1.5f, 0.04f * time, PalmShock.GOLD, 0.8f * come * shown, 1);
        float burst = Mth.clamp(since / 6, 0, 1);
        light.ground(LightBrush.Light.SHOCK, ground.x, ground.y + 0.08f, ground.z, size * (1 + 1.6f * burst), 0, PalmShock.BRIGHT, burst * (1 - burst) * 3.2f, 2);
        for (int i = 0; i < LINES; i++) {
            float far = size * (0.4f + 0.6f * Mth.frac(i * 0.618f));
            Vector3f foot = new Vector3f(rises ? ground : middle).add(far * Mth.cos(i * GOLDEN), 0, far * Mth.sin(i * GOLDEN));
            float tall = rises ? 0.8f + 2.2f * come * Mth.frac(i * 0.37f) : 2.4f * come;
            light.line(LightBrush.Light.SPARK, foot, new Vector3f(foot).add(0, tall, 0), 0.09f, PalmShock.BRIGHT, come * (1 - Mth.clamp(since / 4, 0, 1)), i);
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        float since = age + partialTick - lands;
        return since < 0 ? 0 : SHAKE * size * Math.max(0, 1 - since / 5);
    }

    @Override
    public Vec3 center() {
        return place;
    }

    @Override
    public double reach() {
        return 48;
    }
}
