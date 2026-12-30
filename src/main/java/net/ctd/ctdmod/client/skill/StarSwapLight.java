package net.ctd.ctdmod.client.skill;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.StarSwapPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** A pale star under who casts, one as dark as night under whom they aim at, and a line between; then the two stars cross. */
public final class StarSwapLight implements WorldEffect {
    private static final int PALE = 0xE4F1FF;
    private static final int NIGHT = 0x080E4D;
    private static final int RAYS = 8;
    private static final float SIZE = 0.95f;
    private static final float EDGE = 0.03f;
    /** Ticks the stars take to open, to cross, and to go out. */
    private static final float OPENS = 5;
    private static final float CROSSES = 5;
    private static final float FADES = 14;
    private static final int TRAIL = 18;
    /** How far aside of the straight line they go, as a share of it. */
    private static final float ASIDE = 0.16f;
    private static final double GROUND = 0.03;

    private static final Map<Integer, StarSwapLight> UNDER_WAY = new HashMap<>();

    private final Entity caster;
    private final Entity target;
    private Vec3 from;
    private Vec3 to;
    private int age;
    /** Since they changed places; not yet when negative. */
    private int since = -1;
    private boolean over;

    private StarSwapLight(Entity caster, Entity target, StarSwapPayload told) {
        this.caster = caster;
        this.target = target;
        from = told.from();
        to = told.to();
    }

    public static void show(StarSwapPayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        UNDER_WAY.values().removeIf(StarSwapLight::isOver);
        if (minecraft.level == null) {
            return;
        }
        StarSwapLight light = UNDER_WAY.remove(told.caster());
        if (told.state() == StarSwapPayload.State.BEGUN) {
            Entity caster = minecraft.level.getEntity(told.caster());
            Entity target = minecraft.level.getEntity(told.target());
            if (caster != null && target != null) {
                light = new StarSwapLight(caster, target, told);
                UNDER_WAY.put(told.caster(), light);
                WorldEffects.add(light);
                WorldEffects.sound(told.from(), SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f, 1.3f);
            }
        } else if (light != null && told.state() == StarSwapPayload.State.GONE) {
            light.over = true;
        } else if (light != null) {
            light.from = told.from();
            light.to = told.to();
            light.since = 0;
            for (Vec3 at : new Vec3[] {told.from(), told.to()}) {
                WorldEffects.sound(at, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.5f, 1.5f);
                WorldEffects.sound(at, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8f);
            }
        }
    }

    @Override
    public void tick() {
        age++;
        if (since >= 0) {
            since++;
        }
    }

    @Override
    public boolean isOver() {
        return over || since > CROSSES + FADES || since < 0 && age > 40 || caster.level() != Minecraft.getInstance().level;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        StarInk ink = new StarInk(new Matrix4f(fx.pose().last().pose()), fx.buffers());
        Vec3 a = (since < 0 ? caster.getPosition(partialTick) : from).add(0, GROUND, 0);
        Vec3 b = (since < 0 ? target.getPosition(partialTick) : to).add(0, GROUND, 0);
        Vector3f here = fx.local(a);
        Vector3f there = fx.local(b);
        if (since < 0) {
            float open = Mth.clamp((age + partialTick) / OPENS, 0, 1);
            open = 1 - (1 - open) * (1 - open);
            line(ink, here, new Vector3f(here).lerp(there, open), 1);
            star(ink, here, false, SIZE * open, 1);
            star(ink, there, true, SIZE * open, 1);
            return;
        }
        float now = since + partialTick;
        float left = Mth.clamp(1 - (now - CROSSES) / FADES, 0, 1);
        line(ink, here, there, 0.6f * left * left);
        if (now < CROSSES) {
            float along = (float) Mth.smoothstep(now / CROSSES);
            crossing(ink, here, there, along, false);
            crossing(ink, there, here, along, true);
        } else {
            // the pale one went with the caster
            star(ink, there, false, SIZE, left);
            star(ink, here, true, SIZE, left);
        }
    }

    private static void crossing(StarInk ink, Vector3f from, Vector3f to, float along, boolean dark) {
        Vector3f[] way = new Vector3f[TRAIL + 1];
        for (int i = 0; i <= TRAIL; i++) {
            way[i] = on(from, to, along * i / TRAIL);
        }
        if (along > 0.02f) {
            ink.ribbon(way, k -> 0.1f * k, dark ? 0.02f : 0, 1, dark ? NIGHT : PALE, PALE, k -> k);
        }
        star(ink, way[TRAIL], dark, SIZE * 0.6f, 1);
    }

    /** Each keeps to its own right, as those who meet on a path. */
    private static Vector3f on(Vector3f from, Vector3f to, float along) {
        Vector3f way = new Vector3f(to).sub(from);
        Vector3f aside = new Vector3f(-way.z, 0, way.x).mul(ASIDE * Mth.sin(Mth.PI * along));
        return new Vector3f(from).fma(along, way).add(aside).add(0, 0.12f * Mth.sin(Mth.PI * along), 0);
    }

    private static void line(StarInk ink, Vector3f from, Vector3f to, float strength) {
        if (from.distance(to) > 0.1f) {
            ink.ribbon(new Vector3f[] {from, new Vector3f(from).lerp(to, 0.5f), to}, k -> 0.018f, 0, PALE, k -> strength);
        }
    }

    private static void star(StarInk ink, Vector3f at, boolean dark, float size, float strength) {
        if (size <= 0.02f) {
            return;
        }
        Vector3f[] flat = {new Vector3f(1, 0, 0), new Vector3f(0, 0, 1)};
        ink.ring(at, flat, size * 0.78f, 0.016f, 2, PALE, 0.8f * strength);
        ink.star(at, flat, RAYS, size, EDGE, 0, 3, dark ? PALE : NIGHT, strength);
        ink.star(at, flat, RAYS, size, 0, 0, 5, dark ? NIGHT : PALE, strength);
    }

    @Override
    public Vec3 center() {
        return from.lerp(to, 0.5);
    }

    @Override
    public double reach() {
        return 80;
    }
}
