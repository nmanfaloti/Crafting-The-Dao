package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.SoulPaint;
import net.ctd.ctdmod.skill.effect.PlantedBanner;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The day goes down around a soul banner that is planted, until its souls are gone; rings and threads at its foot. */
public final class BannerShade implements WorldEffect {
    /** How dark the sky gets, then all the rest. */
    private static final float SKY = 0.28f;
    private static final float WORLD = 0.42f;
    private static final int NIGHT = 0x05090D;
    /** How much of it comes, and goes, in a tick. */
    private static final float FALLS = 0.12f;
    private static final float LIFTS = 0.09f;
    /** As dark up to this share of the reach. */
    private static final float WHOLE = 0.4f;
    /** Ticks the rings take to open and to fade. */
    private static final float OPENS = 5;
    private static final float FADES = 26;
    /** The black breath at its foot: half its size, and how high it lies. */
    private static final float BREATH = 1.5f;
    private static final float BREATH_HIGH = 0.03f;
    private static final int THREADS = 9;
    private static final int THREAD = 8;

    /** The darkest of them around the viewer: two of them are not twice as dark. */
    private static BannerShade darkest;

    private final PlantedBanner banner;
    private float dark;
    private float before;

    private BannerShade(PlantedBanner banner) {
        this.banner = banner;
    }

    public static void follow(PlantedBanner banner) {
        WorldEffects.add(new BannerShade(banner));
    }

    @Override
    public void tick() {
        before = dark;
        boolean stands = !banner.isRemoved() && banner.state() == PlantedBanner.State.PLANTED;
        dark = Mth.clamp(dark + (stands ? FALLS : -LIFTS), 0, 1);
        if (dark > 0 && (darkest == null || darkest.dark < dark)) {
            darkest = this;
        } else if (dark == 0 && darkest == this) {
            darkest = null;
        }
    }

    @Override
    public boolean isOver() {
        return banner.isRemoved() && dark == 0 && before == 0;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        LightBrush light = new LightBrush(new Matrix4f());
        if (darkest == this || darkest != null && darkest.isOver()) {
            float near = Mth.clamp((float) (1 - banner.position().distanceTo(fx.camera()) / reach()) / WHOLE, 0, 1);
            light.night(NIGHT, WORLD * amount(partialTick) * near);
        }
        if (!banner.isRemoved() && banner.state() != PlantedBanner.State.RAISED) {
            foot(light, fx.local(banner.position()), banner.since() + partialTick);
        }
        light.paint();
        if (!banner.isRemoved()) {
            Vector3f at = fx.local(banner.position()).add(0, BREATH_HIGH, 0);
            SoulPaint.lay(fx.pose().last(), fx.buffers().getBuffer(SoulPaint.PALE), SoulPaint.Shape.HALO, at, new Vector3f(BREATH, 0, 0), new Vector3f(0, 0, BREATH), SoulPaint.HOLE, 0.8f * amount(partialTick));
        }
    }

    private void foot(LightBrush light, Vector3f at, float since) {
        boolean stands = banner.state() == PlantedBanner.State.PLANTED;
        float left = stands ? 1 - since / FADES : 0;
        if (left <= 0) {
            return;
        }
        float open = 1 - (float) Math.pow(1 - Math.min(1, since / OPENS), 3);
        Vector3f middle = new Vector3f(at).add(0, 0.04f, 0);
        PalmWave.ring(light, middle, new Vector3f(open, 0, 0), new Vector3f(0, 0, open), 0.045f, SoulPaint.SOUL, 0.95f * left);
        PalmWave.ring(light, middle, new Vector3f(1.18f * open, 0, 0), new Vector3f(0, 0, 1.18f * open), 0.02f, SoulPaint.BONE, 0.7f * left);
        for (int i = 0; i < THREADS; i++) {
            float angle = i * 2.4f;
            float far = 0.2f + 0.6f * Mth.frac(i * 0.618f);
            float high = (0.25f + 0.3f * Mth.frac(i * 0.382f)) * open;
            float rises = 0.03f * since;
            Vector3f foot = new Vector3f(at).add(Mth.cos(angle) * far, rises, Mth.sin(angle) * far);
            Vector3f[] thread = new Vector3f[THREAD + 1];
            for (int k = 0; k <= THREAD; k++) {
                thread[k] = new Vector3f(foot).add(0.05f * Mth.sin(k * 0.9f + i + since * 0.2f), high * k / THREAD, 0.05f * Mth.cos(k * 0.7f + i));
            }
            light.ribbon(LightBrush.Light.CUT, thread, along -> 0.022f, SoulPaint.SOUL, along -> 0.8f * left * Mth.sin(along * Mth.PI), true, i);
        }
    }

    private float amount(float partialTick) {
        return (float) Mth.smoothstep(Mth.lerp(partialTick, before, dark));
    }

    /** The world around is told that it fades with the distance; near the banner it is whole. */
    @Override
    public float gloom(float partialTick) {
        return SKY * amount(partialTick) / (1 - WHOLE);
    }

    @Override
    public Vec3 center() {
        return banner.position();
    }

    @Override
    public double reach() {
        return 64;
    }
}
