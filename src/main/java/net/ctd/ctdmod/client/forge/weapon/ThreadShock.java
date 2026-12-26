package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The cut of a great blow of a thin blade: a hair of light, far wider than the blade, that hangs in the air where it was drawn. Without an arc it is straight. */
public final class ThreadShock implements WorldEffect {
    private static final int STEPS = 24;
    /** Ticks: to be drawn, then to be seen. */
    private static final float DRAWN = 1.5f;
    private static final int LENGTH = 10;
    /** A straight one is what is left of a step too fast to be seen: it waits for the wounds. */
    private static final int WAITS = 9;
    private static final float WIDE = 0.13f;

    private final Vec3 at;
    private final Vector3f way;
    private final Vector3f aside;
    private final float size;
    private final float arc;
    private final int rgb;
    private int age;

    /** @param way its middle, of length 1, @param aside to which side it is drawn, @param arc in radians */
    public ThreadShock(Vec3 at, Vector3f way, Vector3f aside, float size, float arc, int rgb) {
        this.at = at;
        this.way = way;
        this.aside = aside;
        this.size = size;
        this.arc = arc;
        this.rgb = rgb;
    }

    @Override
    public void tick() {
        age++;
    }

    private int waits() {
        return arc == 0 ? WAITS : 0;
    }

    @Override
    public boolean isOver() {
        return age >= waits() + LENGTH;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float drawn = Math.min(1, time / DRAWN);
        float left = 1 - Mth.clamp((time - DRAWN - waits()) / (LENGTH - DRAWN), 0, 1);
        Vector3f middle = fx.local(at);
        Vector3f[] line = new Vector3f[STEPS + 1];
        for (int i = 0; i <= STEPS; i++) {
            float k = drawn * i / STEPS;
            if (arc == 0) {
                line[i] = new Vector3f(middle).fma(size * k, way);
            } else {
                float angle = arc * (k - 0.5f);
                Vector3f out = new Vector3f(way).mul(Mth.cos(angle)).fma(Mth.sin(angle), aside);
                line[i] = new Vector3f(middle).fma(size, out);
            }
        }
        LightBrush light = new LightBrush(new Matrix4f());
        Hairline.draw(light, line, WIDE, rgb, left);
        light.paint();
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
