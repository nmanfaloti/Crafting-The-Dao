package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.combat.feat.VolleyFeat;
import net.ctd.ctdmod.network.VolleyPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Daggers that leave the sleeves of someone as a fan. With threads, they hang there, then are all torn back at once. */
public final class DaggerVolley implements WorldEffect {
    /** Ticks they stay where they ended when nothing brings them back, and then what is left of the threads. */
    private static final int LEFT = 9;
    private static final int FADES = 5;
    /** Length and half of the width of the light behind one, in blocks. */
    private static final float TRAIL = 3.2f;
    private static final float WIDE = 0.15f;
    /** Turns about itself in a tick, in radians: a thrown blade never quite flies straight. */
    private static final float ROLL = 0.9f;
    /** How far threads hang while nothing pulls on them, in blocks. */
    private static final float SAG = 0.22f;
    private static final int PARTS = 4;
    /** So near the eyes, a thread is not shown. */
    private static final float CLEAR = 1.6f;
    private static final float SHAKE = 0.05f;

    private final LivingEntity body;
    private final int code;
    private final VolleyPayload way;
    private final Petals motes = new Petals(HiddenBlade.COLOR, LightBrush.Light.STAR);
    private int age;

    private DaggerVolley(LivingEntity body, VolleyPayload way) {
        this.body = body;
        this.way = way;
        code = HiddenBlade.code(body);
    }

    public static void launch(Level level, VolleyPayload way) {
        if (level.getEntity(way.entity()) instanceof LivingEntity body) {
            WorldEffects.add(new DaggerVolley(body, way));
            WorldEffects.sound(way.start(), SoundEvents.TRIDENT_THROW.value(), 0.8f, 1.7f);
            WorldEffects.sound(way.start(), SoundEvents.CROSSBOW_SHOOT, 0.7f, 1.8f);
        }
    }

    private boolean isTied() {
        return way.back() > 0;
    }

    private int flies() {
        return way.out() + way.stays() + way.back();
    }

    @Override
    public void tick() {
        age++;
        motes.tick();
        if (age == way.out()) {
            for (Vec3 end : way.ends()) {
                motes.burst(end, 3, 0.10);
            }
            WorldEffects.sound(way.ends().get(way.ends().size() / 2), SoundEvents.TRIDENT_HIT_GROUND, 0.8f, 1.6f);
        }
        if (isTied() && age == way.out() + way.stays()) {
            WorldEffects.sound(body.position(), SoundEvents.TRIPWIRE_CLICK_ON, 1.2f, 1.5f);
            WorldEffects.sound(body.position(), SoundEvents.TRIDENT_RETURN, 1, 1.5f);
        }
    }

    @Override
    public boolean isOver() {
        return body.isRemoved() || age >= flies() + (isTied() ? FADES : LEFT);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        boolean home = isTied() && time > way.out() + way.stays();
        Vec3 hands = VolleyFeat.hands(body.getPosition(partialTick));
        LightBrush light = new LightBrush(new Matrix4f());
        for (int i = 0; i < way.ends().size(); i++) {
            Vec3 end = way.ends().get(i);
            Vec3 from = home ? hands : way.start();
            Vector3f line = end.subtract(from).toVector3f();
            if (line.lengthSquared() < 1e-3f) {
                continue;
            }
            float far = line.length();
            line.div(far);
            float along = VolleyFeat.along(time, way.out(), way.stays(), way.back());
            Vec3 at = from.lerp(end, along);
            boolean moves = time < way.out() || home && time < flies();
            if (time < flies() || !isTied()) {
                float gone = isTied() ? 0 : Mth.clamp((time - way.out() - LEFT + 4) / 4, 0, 1);
                HiddenBlade.draw(fx, code, at, line, moves ? ROLL * time + i : i, way.size() * (1 - gone));
            }
            if (moves) {
                float tail = Math.min(TRAIL, home ? far * (1 - along) : far * along);
                Vector3f head = fx.local(at).fma(0.5f * way.size(), line);
                Vector3f back = new Vector3f(head).fma(home ? tail : -tail, line);
                light.line(LightBrush.Light.SPARK, back, head, 2.2f * WIDE * way.size(), HiddenBlade.COLOR.deep(), 0.8f, i);
                light.line(LightBrush.Light.CUT, back, head, WIDE * way.size(), i % 2 == 0 ? HiddenBlade.COLOR.bright() : HiddenBlade.COLOR.deep(), 1, i);
            }
            if (isTied()) {
                float shown = time < flies() ? 1 : Math.max(0, 1 - (time - flies()) / FADES);
                float slack = home || time < way.out() ? 0 : Mth.sin(Mth.PI * Math.min(1, (time - way.out()) / Math.max(1, way.stays())));
                thread(light, fx.local(hands), fx.local(at), SAG * slack, shown, i);
            }
        }
        motes.draw(fx, light, partialTick);
        light.paint();
    }

    private static void thread(LightBrush light, Vector3f hand, Vector3f blade, float sag, float shown, int seed) {
        Vector3f before = hand;
        for (int i = 1; i <= PARTS; i++) {
            float k = (float) i / PARTS;
            Vector3f next = new Vector3f(hand).lerp(blade, k).sub(0, sag * 4 * k * (1 - k), 0);
            HiddenBlade.thread(light, before, next, shown * light.away(before, CLEAR), seed);
            before = next;
        }
    }

    @Override
    public float shake(float partialTick) {
        float torn = age + partialTick - way.out() - way.stays();
        return isTied() && torn > 0 ? SHAKE * way.ends().size() / 6 * Math.max(0, 1 - torn / 6) : 0;
    }

    @Override
    public Vec3 center() {
        return way.start();
    }

    @Override
    public double reach() {
        return 64;
    }
}
