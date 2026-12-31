package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.IronBrush;
import net.ctd.ctdmod.client.vfx.IronBrush.Matter;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A swarm of small throwing knives leaves the sleeves and draws the petals of a giant lotus in the air, each on its thread; then all turn round and fly to its heart. */
final class BladeLotusShock implements WorldEffect {
    private static final int VENOM = 0x35D67A;
    private static final int NIGHT = 0x8A4BE0;
    /** Each row of petals: how many, how far they rise when it is open, in radians, and how long they are, as a share of the flower. */
    private static final float[][] ROWS = {{9, 0.10f, 1}, {8, 0.46f, 0.84f}, {6, 0.90f, 0.66f}};
    /** Knives that draw the edge of a petal, and its half width as a share of its length. */
    private static final int EDGE = 9;
    private static final float WIDE = 0.27f;
    /** Where the edge of a petal starts, as a share of its length. */
    private static final float ROOT = 0.34f;
    /** Ticks to open, how much later the last knives leave, then to turn round, to come back, and to be gone after that. */
    private static final float OPENS = 3;
    private static final float LATE = 1.5f;
    private static final float TURN = 2.5f;
    private static final float SHUTS = 2.5f;
    private static final float FADES = 6;
    private static final float TURNS = 0.035f;
    /** Of a knife, in blocks: from its butt to its point, and half of its blade. */
    private static final float KNIFE = 0.62f;
    private static final float THICK = 0.042f;
    private static final float HEART = 1.0f;
    private static final float THREAD = 0.012f;
    private static final float CLEAR = 1.2f;
    private static final float SHAKE = 0.3f;

    private final Vec3 feet;
    private final float size;
    private final float hangs;
    private int age;

    /** @param size of the open flower, in blocks @param hangs ticks from its first blade to the moment it is shut */
    BladeLotusShock(Vec3 feet, float size, float hangs) {
        this.feet = feet;
        this.size = size;
        this.hangs = hangs;
        WorldEffects.sound(feet, SoundEvents.TRIDENT_THROW.value(), 1.4f, 1.5f);
        WorldEffects.sound(feet, SoundEvents.TRIDENT_RIPTIDE_1.value(), 1, 1.4f);
    }

    @Override
    public void tick() {
        age++;
        if (age == Math.round(hangs)) {
            WorldEffects.sound(feet, SoundEvents.PLAYER_ATTACK_CRIT, 2, 0.7f);
            WorldEffects.sound(feet, SoundEvents.TRIDENT_HIT, 2, 0.8f);
            WorldEffects.sound(feet, SoundEvents.CHAIN_BREAK, 1.6f, 0.7f);
        }
    }

    @Override
    public boolean isOver() {
        return age >= hangs + FADES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float gone = Mth.clamp((time - hangs) / FADES, 0, 1);
        Vector3f heart = fx.local(feet).add(0, HEART, 0);
        LightBrush light = new LightBrush(new Matrix4f());
        IronBrush iron = new IronBrush();
        float open = Math.min(1, time / OPENS) * (1 - shut(time));
        light.ground(LightBrush.Light.LOTUS, heart.x, heart.y - HEART + 0.06f, heart.z, size * open, TURNS * time, VENOM, 0.55f * open, 1);
        for (int row = 0; row < ROWS.length; row++) {
            int many = (int) ROWS[row][0];
            for (int i = 0; i < many; i++) {
                float angle = Mth.TWO_PI * (i + 0.5f * (row % 2)) / many + (row % 2 == 0 ? 1 : -1) * TURNS * time;
                petal(iron, light, heart, angle, ROWS[row][1], size * ROWS[row][2], time, 1 - gone, row * 16 + i);
            }
        }
        flashes(light, heart, time, gone);
        iron.paint();
        light.paint();
    }

    /** 0 while they hang, 1 once they are back. */
    private float shut(float time) {
        float back = Mth.clamp((time - hangs + SHUTS) / SHUTS, 0, 1);
        return back * back;
    }

    /** The knives along its edge, each on its way out, hanging, or on its way back. */
    private void petal(IronBrush iron, LightBrush light, Vector3f heart, float angle, float rise, float far, float time, float left, int seed) {
        Vector3f way = new Vector3f(Mth.cos(angle) * Mth.cos(rise), Mth.sin(rise), Mth.sin(angle) * Mth.cos(rise));
        Vector3f across = new Vector3f(-Mth.sin(angle), 0, Mth.cos(angle));
        float back = shut(time);
        float turned = Mth.clamp((time - hangs + SHUTS + TURN) / TURN, 0, 1);
        int glow = seed % 2 == 0 ? NIGHT : VENOM;
        for (int j = 0; j < EDGE; j++) {
            float aside = 2f * j / (EDGE - 1) - 1;
            float on = ROOT + (1 - ROOT) * (1 - Math.abs(aside));
            Vector3f place = new Vector3f(way).mul(far * on).fma(Math.signum(aside) * WIDE * far * Mth.sin(Mth.PI * (float) Math.pow(on, 1.6)), across);
            float out = Mth.clamp((time - LATE * Math.abs(aside)) / OPENS, 0, 1);
            out = 1 - (1 - out) * (1 - out) * (1 - out);
            Vector3f ray = new Vector3f(place).normalize();
            Vector3f at = new Vector3f(heart).fma(out * (1 - back), place);
            // it goes over its own head to look back at the heart
            Vector3f points = new Vector3f(ray).mul(Mth.cos(Mth.PI * turned)).add(0, Mth.sin(Mth.PI * turned), 0).normalize();
            float shown = left * Math.min(1, 4 * out) * light.away(at, CLEAR);
            knife(iron, at, points, glow, shown);
            light.line(LightBrush.Light.CUT, heart, at, THREAD, PikeShock.PALE, 0.45f * shown, seed + j);
            float speed = out < 1 ? 1 - out : back > 0 && back < 1 ? 1 : 0;
            if (speed > 0) {
                Vector3f tail = new Vector3f(at).fma(back > 0 ? 1.8f : -1.8f, ray);
                light.line(LightBrush.Light.SPARK, tail, at, 0.07f, glow, speed * shown, seed + j);
            }
            if (j % 2 == 0) {
                light.facing(LightBrush.Light.STAR, new Vector3f(at).fma(KNIFE * 0.5f, points), 0.10f, seed, glow, 0.8f * shown, seed + j);
            }
        }
    }

    /** A leaf of steel without a guard, a wrapped grip and nothing else: it hides in a sleeve. */
    private static void knife(IronBrush iron, Vector3f at, Vector3f way, int glow, float shown) {
        Vector3f butt = new Vector3f(at).fma(-KNIFE * 0.5f, way);
        Vector3f neck = new Vector3f(at).fma(-KNIFE * 0.18f, way);
        Vector3f belly = new Vector3f(at).fma(KNIFE * 0.10f, way);
        Vector3f tip = new Vector3f(at).fma(KNIFE * 0.5f, way);
        iron.bar(Matter.IRON, butt, neck, THICK * 0.45f, THICK * 0.40f, 4, glow, shown);
        iron.bar(Matter.NEEDLE, neck, belly, THICK * 0.45f, THICK, 4, glow, shown);
        iron.bar(Matter.NEEDLE, belly, tip, THICK, 0.002f, 4, glow, shown);
    }

    private void flashes(LightBrush light, Vector3f heart, float time, float gone) {
        float first = Math.min(1, time / (OPENS * 2));
        light.ground(LightBrush.Light.SHOCK, heart.x, heart.y - HEART + 0.08f, heart.z, size * 1.15f * first, NIGHT, 1 - first, 2);
        if (gone > 0) {
            light.ground(LightBrush.Light.SHOCK, heart.x, heart.y - HEART + 0.08f, heart.z, size * (0.3f + 0.9f * gone), VENOM, 1 - gone, 3);
            light.facing(LightBrush.Light.STAR, new Vector3f(heart).add(0, 0.8f, 0), size * 0.35f, 0, VENOM, 1 - gone, 4);
        }
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * Math.max(0, 1 - Math.abs(age + partialTick - hangs) / FADES);
    }

    @Override
    public Vec3 center() {
        return feet;
    }

    @Override
    public double reach() {
        return 48;
    }
}
