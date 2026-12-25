package net.ctd.ctdmod.client.forge.weapon;

import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.boon.Swallows;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A swallow of light that leaves someone, dives on another and goes through them as a cut. */
public final class SwallowFlight implements WorldEffect {
    /** Ticks it goes on past whom it cut. */
    private static final float PAST = 4;
    private static final float SIZE = 0.85f;
    private static final int TAIL = 12;
    /** How much of its way the wind behind it covers. */
    private static final float WIND = 0.4f;
    private static final float CUT = 2;
    private static final float CLEAR = 1.4f;

    private final Entity target;
    private final int wait;
    private final int seed;
    private final Vec3 start;
    private final Vec3 bend;
    private Vec3 end;
    private int age;

    private SwallowFlight(Entity from, Entity target, int order) {
        this.target = target;
        wait = order * Swallows.EACH;
        seed = order;
        end = middle(target);
        float side = order % 2 == 0 ? 1 : -1;
        Vec3 way = end.subtract(from.position()).multiply(1, 0, 1).normalize();
        Vec3 aside = new Vec3(-way.z, 0, way.x).scale(side);
        start = from.position().add(aside.scale(1.3 + 0.2 * order)).add(0, 1.5 + 0.2 * (order % 3), 0);
        bend = start.add(aside.scale(1.8)).add(way.scale(1.2)).add(0, 1.1 + 0.4 * (order % 3), 0);
    }

    public static void launch(Level level, int from, List<Integer> targets) {
        Entity body = level.getEntity(from);
        for (int i = 0; body != null && i < targets.size(); i++) {
            Entity target = level.getEntity(targets.get(i));
            if (target != null) {
                WorldEffects.add(new SwallowFlight(body, target, i));
            }
        }
    }

    private static Vec3 middle(Entity target) {
        return target.position().add(0, target.getBbHeight() * 0.6, 0);
    }

    @Override
    public void tick() {
        age++;
        if (age <= wait + Swallows.FLIGHT && target.isAlive()) {
            end = middle(target);
        }
        if (age == wait + 1) {
            WorldEffects.sound(start, SoundEvents.TRIDENT_THROW.value(), 0.6f, 1.6f + 0.1f * (seed % 4));
        }
        if (age == wait + Swallows.FLIGHT) {
            Vector3f way = end.subtract(bend).toVector3f().normalize();
            Vector3f aside = new Vector3f(way).cross(0, 1, 0);
            aside = (aside.lengthSquared() < 1e-4f ? new Vector3f(1, 0, 0) : aside.normalize()).rotateAxis(seed * 1.1f, way.x, way.y, way.z);
            WorldEffects.add(new CrescentShock(end.subtract(new Vec3(way).scale(0.8)), way, aside, CUT, 150 * Mth.DEG_TO_RAD, SwallowArt.SKY));
            WorldEffects.sound(end, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 1.5f);
        }
    }

    @Override
    public boolean isOver() {
        return age >= wait + Swallows.FLIGHT + PAST;
    }

    /** 0 where it leaves, 1 on its target, straight on after. */
    private Vec3 place(float t) {
        if (t > 1) {
            return end.add(end.subtract(bend).normalize().scale((t - 1) * 6));
        }
        float s = 1 - Math.max(0, t);
        float k = Math.max(0, t);
        return start.scale(s * s).add(bend.scale(2 * s * k)).add(end.scale(k * k));
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float t = (age + partialTick - wait) / Swallows.FLIGHT;
        if (t <= 0) {
            return;
        }
        t = t < 1 ? t * (0.45f + 0.55f * t) : t;                                        // it dives faster and faster
        float left = Mth.clamp(1 - (t - 1) * Swallows.FLIGHT / PAST, 0, 1);
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f at = fx.local(place(t));
        Vector3f way = fx.local(place(t + 0.03f)).sub(at).normalize();
        float strength = left * light.away(at, CLEAR);
        Vector3f[] wind = new Vector3f[TAIL];
        for (int i = 0; i < TAIL; i++) {
            wind[i] = fx.local(place(t - WIND * (TAIL - 1 - i) / (TAIL - 1)));
        }
        light.ribbon(LightBrush.Light.CUT, wind, k -> 0.2f * k, SwallowArt.SKY, k -> 0.8f * k * strength, true, seed);
        SwallowArt.draw(light, at, way, SIZE, 0.5f - t * 0.6f, SwallowArt.SKY, strength, seed);
        light.paint();
    }

    @Override
    public Vec3 center() {
        return end;
    }

    @Override
    public double reach() {
        return 64;
    }
}
