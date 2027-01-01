package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.LightningTint;
import net.ctd.ctdmod.network.TalismanPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A talisman that flies to someone and sticks to their chest: sparks run on it until it is spent. */
public final class StuckTalisman implements WorldEffect {
    /** Ticks to fly there, and to burn once it is spent. */
    private static final float FLIES = 4;
    private static final float BURNS = 5;
    /** Half of its height, in blocks, and how far before the body it hangs. */
    private static final float HALF = 0.62f;
    private static final float BEFORE = 0.12f;
    private static final float BREAST = 0.62f;
    /** Ticks before the end from which it trembles. */
    private static final int TREMBLES = 24;

    /** The one that each has on them, by who threw it. */
    private static final Map<Long, StuckTalisman> STUCK = new HashMap<>();

    private final Entity target;
    private final Vec3 from;
    private final int seed;
    private int left;
    private int age;
    private int spent = -1;

    private StuckTalisman(Entity target, Vec3 from, int left, int seed) {
        this.target = target;
        this.from = from;
        this.left = left;
        this.seed = seed;
    }

    public static void tell(Level level, TalismanPayload told) {
        long key = (long) told.author() << 32 | told.target() & 0xFFFFFFFFL;
        StuckTalisman before = STUCK.remove(key);
        if (before != null) {
            before.spent = before.age;
        }
        Entity target = level.getEntity(told.target());
        Entity author = level.getEntity(told.author());
        if (told.left() > 0 && target != null) {
            StuckTalisman one = new StuckTalisman(target, (author == null ? target : author).position().add(0, 1.3, 0), told.left(), told.target());
            STUCK.put(key, one);
            WorldEffects.add(one);
            WorldEffects.sound(one.from, SoundEvents.BOOK_PAGE_TURN, 1.4f, 1.4f);
            WorldEffects.sound(target.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.6f);
        }
    }

    @Override
    public void tick() {
        age++;
        left--;
    }

    @Override
    public boolean isOver() {
        return target.isRemoved() || (spent >= 0 ? age - spent > BURNS : left < -BURNS);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        Vector3f heart = fx.local(target.getPosition(partialTick).add(0, target.getBbHeight() * BREAST, 0));
        Vector3f toEye = new Vector3f(-heart.x, 0, -heart.z);
        if (toEye.lengthSquared() < 1e-4f) {
            return;
        }
        toEye.normalize();
        float flown = Mth.clamp(time / FLIES, 0, 1);
        float gone = spent < 0 ? 0 : Mth.clamp((time - spent) / BURNS, 0, 1);
        float shaken = spent < 0 && left < TREMBLES ? 0.05f * Mth.sin(time * 2.6f) : 0;
        Vector3f stuck = new Vector3f(heart).fma(target.getBbWidth() / 2 + BEFORE, toEye);
        Vector3f at = fx.local(from).lerp(stuck, flown).add(shaken, 0, -shaken);
        float turn = (1 - flown) * 9 + 0.10f * Mth.sin(time * 0.35f);
        Vector3f across = new Vector3f(toEye).cross(0, 1, 0).mul(HALF * Mth.cos(turn)).fma(HALF * Mth.sin(turn), toEye);
        Vector3f high = new Vector3f(0, HALF * (1 + 0.4f * gone), 0);
        LightBrush light = new LightBrush(new Matrix4f());
        light.quad(LightBrush.Light.TALISMAN, at, across, high, LightningTint.CINNABAR, 1 - gone, seed);
        if (flown >= 1 && spent < 0) {
            int shape = Bolts.shape(seed, time);
            for (int i = 0; i < 4; i++) {
                float angle = i * Mth.HALF_PI + shape;
                Vector3f to = new Vector3f(at).fma(0.55f * Mth.cos(angle), new Vector3f(across).normalize()).add(0, 0.75f * Mth.sin(angle), 0);
                Bolts.draw(light, Bolts.line(new Vector3f(at), to, 0.2f, shape + i), 0.035f, LightningTint.GOLD, LightningTint.WHITE, 0.8f);
            }
        }
        light.facing(LightBrush.Light.STAR, at, 0.5f + 1.2f * gone, 0, LightningTint.PALE, 0.35f + 0.4f * gone * (1 - gone), seed);
        light.paint();
    }

    @Override
    public Vec3 center() {
        return target.position();
    }

    @Override
    public double reach() {
        return 48;
    }
}
