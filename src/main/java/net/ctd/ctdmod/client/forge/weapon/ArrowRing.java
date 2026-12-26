package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The air a great arrow goes through: one thin ring, soon gone. Who shoots sees it small and beside the aim. */
final class ArrowRing implements WorldEffect {
    private static final int LENGTH = 5;
    private static final int POINTS = 40;
    private static final float WIDE = 0.022f;
    private static final float STRENGTH = 0.55f;
    private static final float GO = 0.9f;
    /** For the eyes of who shoots: right, up and ahead of them, in blocks, and how much smaller. */
    private static final Vector3f ASIDE = new Vector3f(-0.42f, -0.62f, 1.9f);
    private static final float SMALLER = 0.26f;

    private final Vec3 at;
    private final Vector3f way;
    private final Vector3f right;
    private final Vector3f up;
    private final float size;
    private final int rgb;
    private int age;

    ArrowRing(LivingEntity body, Vec3 at, Vector3f way, float size, int rgb) {
        Minecraft game = Minecraft.getInstance();
        boolean own = body == game.getCameraEntity() && game.options.getCameraType().isFirstPerson();
        this.way = own ? body.getLookAngle().toVector3f() : way;
        Vector3f level = new Vector3f(this.way).cross(0, 1, 0);
        right = level.lengthSquared() < 1.0E-4f ? new Vector3f(1, 0, 0) : level.normalize();
        up = new Vector3f(right).cross(this.way).normalize();
        Vector3f beside = new Vector3f(right).mul(ASIDE.x).fma(ASIDE.y, up).fma(ASIDE.z, this.way);
        this.at = own ? body.getEyePosition().add(beside.x, beside.y, beside.z) : at;
        this.size = own ? size * SMALLER : size * 0.6f;
        this.rgb = rgb;
        WorldEffects.sound(this.at, SoundEvents.WIND_CHARGE_BURST.value(), 0.6f, 0.9f);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = Math.min(1, (age + partialTick) / LENGTH);
        float open = 1 - (1 - time) * (1 - time);
        float wide = size * (0.25f + 0.75f * open);
        Vector3f middle = fx.local(at).fma(size * GO * open, way);
        Vector3f[] ring = new Vector3f[POINTS + 1];
        for (int i = 0; i <= POINTS; i++) {
            float angle = Mth.TWO_PI * i / POINTS - Mth.HALF_PI;
            ring[i] = new Vector3f(middle).fma(wide * Mth.cos(angle), right).fma(wide * Mth.sin(angle), up);
        }
        LightBrush light = new LightBrush(new Matrix4f());
        light.ribbon(LightBrush.Light.CUT, ring, along -> WIDE * (1 - 0.5f * time), rgb, along -> STRENGTH * (1 - time), true, 1);
        light.paint();
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 32;
    }
}
