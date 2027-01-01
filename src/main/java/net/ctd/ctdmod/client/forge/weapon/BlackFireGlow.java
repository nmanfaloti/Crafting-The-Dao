package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.BlackFirePayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One black fire on the ground: tongues of night with a red edge. When it is claimed, it runs over the ground to its author and goes up into the blade. */
public final class BlackFireGlow implements WorldEffect {
    private static final int RED = 0xFF1E32;
    private static final int HOT = 0xFF9A7A;
    private static final float DIES = 8;
    /** Ticks it takes to come back. */
    private static final float RUNS = 7;
    private static final float HIGH = 2.2f;
    private static final float WIDE = 1.35f;
    /** In blocks from the eye: where it is hardly seen, not to hide who is behind, and how much farther it is seen whole. */
    private static final float TOO_NEAR = 1.5f;
    private static final float FAR_ENOUGH = 4;
    private static final float LEAST = 0.2f;

    private static final Map<Integer, BlackFireGlow> BURNING = new HashMap<>();

    private final Entity author;
    private final int number;
    private final Vec3 place;
    private final float radius;
    private int left;
    private int age;
    private int claimed = -1;

    private BlackFireGlow(Entity author, BlackFirePayload told) {
        this.author = author;
        number = told.number();
        place = told.place();
        radius = told.radius();
        left = told.left();
    }

    public static void tell(Level level, BlackFirePayload told) {
        BlackFireGlow fire = BURNING.get(told.number());
        if (told.left() > 0) {
            fire = new BlackFireGlow(level.getEntity(told.author()), told);
            BURNING.put(told.number(), fire);
            WorldEffects.add(fire);
            WorldEffects.sound(told.place(), SoundEvents.FIRECHARGE_USE, 0.5f, 0.5f);
        } else if (fire != null) {
            BURNING.remove(told.number());
            if (told.left() == BlackFirePayload.CLAIMED && fire.author != null) {
                fire.claimed = fire.age;
                WorldEffects.sound(told.place(), SoundEvents.SOUL_ESCAPE.value(), 1.5f, 0.6f);
            } else {
                fire.left = 0;
            }
        }
    }

    @Override
    public void tick() {
        age++;
        left--;
        if (isOver()) {
            BURNING.remove(number, this);
        }
    }

    @Override
    public boolean isOver() {
        return claimed >= 0 ? age - claimed > RUNS + DIES : left < -DIES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        LightBrush light = new LightBrush(new Matrix4f());
        float grown = Mth.clamp(time / 4, 0, 1);
        if (claimed < 0) {
            burn(light, fx.local(place), time, grown * Mth.clamp((left - partialTick + DIES) / DIES, 0, 1));
        } else {
            float since = time - claimed;
            burn(light, fx.local(place), time, Mth.clamp(1 - since / 4, 0, 1));
            run(light, fx, since, partialTick);
        }
        light.paint();
    }

    private void burn(LightBrush light, Vector3f foot, float time, float shown) {
        if (shown < 0.01f) {
            return;
        }
        light.ground(LightBrush.Light.SCORCH, foot.x, foot.y + 0.04f, foot.z, radius * 1.15f, number, RED, 0.9f * shown, number);
        light.ground(LightBrush.Light.GROUND, foot.x, foot.y + 0.06f, foot.z, radius * 1.2f, 0.4f * number, RED, shown, number);
        // one fire, that breathes: several would hide each other
        float high = HIGH * shown * (0.9f + 0.1f * Mth.sin(time * 0.31f + number));
        stand(light, foot, WIDE * radius, high, shown * Mth.clamp((foot.length() - TOO_NEAR) / FAR_ENOUGH, LEAST, 1), number);
    }

    /** It stands, and turns to the eye. */
    private static void stand(LightBrush light, Vector3f foot, float half, float high, float shown, int seed) {
        Vector3f side = new Vector3f(-foot.z, 0, foot.x);
        side = side.lengthSquared() < 1e-4f ? new Vector3f(half, 0, 0) : side.normalize(half);
        light.quad(LightBrush.Light.PYRE, new Vector3f(foot).add(0, high / 2, 0), side, new Vector3f(0, high / 2, 0), RED, shown, seed);
    }

    private void run(LightBrush light, FxBrush fx, float since, float partialTick) {
        Vec3 blade = author.getPosition(partialTick).add(0, 1.2, 0);
        float head = Mth.clamp(since / RUNS, 0, 1);
        float tail = Mth.clamp((since - 3) / RUNS, 0, 1);
        float shown = Mth.clamp((RUNS + DIES - since) / DIES, 0, 1);
        if (tail >= 1) {
            return;
        }
        Vector3f from = fx.local(place.lerp(blade, tail).add(0, 0.5, 0));
        Vector3f to = fx.local(place.lerp(blade, head).add(0, 0.5, 0));
        // its tip is what trails behind
        light.line(LightBrush.Light.NIGHTFIRE, new Vector3f(to), new Vector3f(from), 1.2f, RED, shown, number);
        light.line(LightBrush.Light.CUT, from, to, 0.14f, HOT, shown, number);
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
