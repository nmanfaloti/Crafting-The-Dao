package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.DragonBody;
import net.ctd.ctdmod.client.vfx.Spirit;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The red and gold dragon of the Yang leaves the point of a spear, its jaws first, and goes through all that stands on one straight line. */
final class DragonThrustShock implements WorldEffect {
    private static final int LACQUER = 0xB01412;
    private static final int GOLD = 0xFFB648;
    private static final int EMBER = 0xFF7A28;
    /** Ticks to get there, then until nothing of it is left. */
    private static final float GOES = 7;
    private static final float FADES = 9;
    /** How far it goes on while it fades, as a share of its way. */
    private static final float ON = 0.35f;
    /** Behind the snout, in blocks, what has not left yet comes out over this length. */
    private static final float COMES = 1.6f;
    private static final float WAVES = 0.32f;
    private static final float TIGHT = 0.85f;
    private static final int RINGS = 4;
    private static final float RING = 1.5f;
    private static final float OPENS = 7;
    private static final float CLEAR = 1.8f;
    private static final float SHAKE = 0.35f;

    private final Vec3 from;
    private final Vector3f way;
    private final Vector3f aside;
    private final float size;
    private final float far;
    private int age;

    /** @param way straight ahead, of length 1 @param size of the dragon, 1 as its model @param far how far it goes, in blocks */
    DragonThrustShock(Vec3 from, Vector3f way, float size, float far) {
        this.from = from;
        this.way = way;
        this.size = size;
        this.far = far;
        aside = new Vector3f(way).cross(0, 1, 0).normalize();
        WorldEffects.sound(from, SoundEvents.ENDER_DRAGON_GROWL, 1, 1.35f);
        WorldEffects.sound(from, SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.2f, 0.8f);
        WorldEffects.sound(from, SoundEvents.TRIDENT_THROW.value(), 1.2f, 0.7f);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= GOES + FADES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float left = 1 - Mth.clamp(time / GOES, 0, 1);
        float gone = Mth.clamp((time - GOES) / FADES, 0, 1);
        float went = far * (1 - left * left + ON * gone);
        float shown = 1 - gone * gone;
        Vector3f start = fx.local(from);
        LightBrush light = new LightBrush(new Matrix4f());
        DragonBody.render(fx.pose(), fx.buffers(), behind -> {
            float at = went - behind;
            float free = Mth.clamp(at / 4, 0, 1) * WAVES * size * 2;
            return new Vector3f(start).fma(at, way).fma(free * Mth.sin(TIGHT * at), aside).add(0, free * Mth.cos(TIGHT * at), 0);
        }, null, size, behind -> Mth.clamp((went - behind) / COMES, 0, 1), false, Spirit.Matter.LACQUER, LACQUER, GOLD, shown, 7);
        Vector3f tail = new Vector3f(start).fma(went * gone, way);
        Vector3f tip = new Vector3f(start).fma(went, way);
        light.line(LightBrush.Light.CUT, tail, tip, 0.9f * size * shown, PikeShock.CRIMSON, 0.7f * shown, 1);
        light.line(LightBrush.Light.CUT, tail, tip, 0.3f * size * shown, PikeShock.PALE, shown, 2);
        for (int i = 0; i < RINGS; i++) {
            float place = (i + 0.5f) / RINGS;
            float own = (time - GOES * (1 - Mth.sqrt(1 - place))) / OPENS;
            if (own > 0 && own < 1) {
                float half = RING * size * (0.6f + 1.4f * Mth.sqrt(own));
                Vector3f at = new Vector3f(start).fma(far * place, way);
                light.quad(LightBrush.Light.SHOCK, at, new Vector3f(aside).mul(half), new Vector3f(0, half, 0), i % 2 == 0 ? EMBER : PikeShock.CRIMSON, (1 - own) * light.away(at, CLEAR), i);
            }
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * Math.max(0, 1 - (age + partialTick) / GOES);
    }

    @Override
    public Vec3 center() {
        return from;
    }

    @Override
    public double reach() {
        return 56;
    }
}
