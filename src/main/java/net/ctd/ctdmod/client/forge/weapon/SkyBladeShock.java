package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.GreatSwords;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The sword of the sky does what the hand does: held by nobody, far larger, it goes through the same cut. */
final class SkyBladeShock implements WorldEffect {
    static final int AZURE = 0x3E8CFF;
    static final int PALE = 0xD6ECFF;
    /** Ticks to appear where the cut starts, to go through it, and to fade. */
    private static final float COMES = 1.5f;
    private static final float CUTS = 2.5f;
    private static final float FADES = 7;
    /** Of the sword, for a cut of one block. */
    private static final float SCALE = 0.20f;
    private static final int LAYERS = 2;
    private static final float SHAKE = 0.03f;

    private final Vec3 at;
    private final Vector3f way;
    private final Vector3f aside;
    private final float size;
    private final float arc;
    private int age;

    /** @param at what it turns around @param way ahead @param aside where the cut goes to @param size how far its point is, in blocks @param arc in radians */
    SkyBladeShock(Vec3 at, Vector3f way, Vector3f aside, float size, float arc) {
        this.at = at;
        this.way = way;
        this.aside = aside;
        this.size = size;
        this.arc = arc;
        WorldEffects.sound(at, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.7f, 1.5f - 0.08f * size);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= COMES + CUTS + FADES;
    }

    private Vector3f to(float angle) {
        return new Vector3f(way).mul(Mth.cos(angle)).fma(Mth.sin(angle), aside);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float on = Mth.clamp((time - COMES) / CUTS, 0, 1);
        float gone = Mth.clamp((time - COMES - CUTS) / FADES, 0, 1);
        float shown = Math.min(1, time / COMES) * (1 - gone);
        float angle = arc * (on * on * (3 - 2 * on) - 0.5f);
        Vector3f middle = fx.local(at);
        Vector3f out = to(angle);
        Vector3f edge = to(angle + Mth.HALF_PI);
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f point = new Vector3f(middle).fma(size, out);
        GreatSwords.paint(fx, point, new Vector3f(out).negate(), edge, SCALE * size, AZURE, 1 - 0.5f * gone, shown * light.away(point, 1.5f));
        if (on > 0) {
            for (int i = 0; i < LAYERS; i++) {
                light.sweep(middle, way, aside, size * (i == 0 ? 0.35f : 0.75f), size * 1.03f, Math.max(-arc / 2, angle - 2.2f), angle, i == 0 ? AZURE : PALE, 1 - gone * gone, i);
            }
            light.line(LightBrush.Light.CUT, middle, point, 0.05f * size, PALE, shown, 3);
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * size * Math.max(0, 1 - Math.abs(age + partialTick - COMES - CUTS) / 5);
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
