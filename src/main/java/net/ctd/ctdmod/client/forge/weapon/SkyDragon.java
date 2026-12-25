package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.DragonBody;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A dragon of Qi that bursts from the ground around someone who leaps, turns over in the sky and falls with them, its jaws before their weapon. */
final class SkyDragon implements WorldEffect {
    static final int JADE = 0x54E0C8;
    /** Ticks: at most until the ground, and from there to the end. */
    private static final int LONGEST = 40;
    private static final int LEAVES = 6;
    private static final int AFTER = 16;
    /** How far its snout is ahead of the body, in blocks, and how fast it goes on in the ground, per tick. */
    private static final float AHEAD = 2.6f;
    private static final float GOES_ON = 1.7f;
    /** It coils around its way: how wide, how soon, and how tight. */
    private static final float COIL = 1.5f;
    private static final float OPENS = 3;
    private static final float TIGHT = 0.75f;
    private static final float RING = 7;
    /** Nearer than this, in blocks, one is in the light: that much of it is left. */
    private static final float INSIDE = 3;
    private static final float WITHIN = 0.35f;

    private final LivingEntity body;
    private final float size;
    private final int rgb;
    private final Vector3f side;
    private final Vec3 start;
    /** Where the body went, tick after tick. */
    private final List<Vec3> way = new ArrayList<>();
    private int age;
    private int landed = -1;

    SkyDragon(LivingEntity body, float size, int rgb) {
        this.body = body;
        this.size = size;
        this.rgb = rgb;
        float yaw = body.getYRot() * Mth.DEG_TO_RAD;
        side = new Vector3f(Mth.cos(yaw), 0, Mth.sin(yaw));
        start = body.position();
        way.add(start.subtract(0, 1, 0));
        way.add(start);
        WorldEffects.sound(start, SoundEvents.ENDER_DRAGON_GROWL, 0.9f, 1.5f);
        WorldEffects.sound(start, SoundEvents.WIND_CHARGE_BURST.value(), 1.2f, 0.6f);
    }

    @Override
    public void tick() {
        age++;
        if (landed >= 0) {
            return;
        }
        Vec3 last = way.getLast();
        Vec3 now = body.position();
        boolean falls = way.size() > 2 && last.y < way.get(way.size() - 2).y - 0.5;
        way.add(now);
        if (age > LEAVES && (falls && (body.onGround() || now.y > last.y - 0.2) || age >= LONGEST)) {
            landed = age;
            WorldEffects.sound(now, SoundEvents.ENDER_DRAGON_GROWL, 1.2f, 0.9f);
            WorldEffects.sound(now, SoundEvents.TRIDENT_THUNDER.value(), 0.8f, 1.2f);
        }
    }

    @Override
    public boolean isOver() {
        return landed >= 0 && age >= landed + AFTER || body.isRemoved();
    }

    /** The place this far behind the body, along its way; ahead of it if negative. */
    private Vec3 along(float behind, float partialTick) {
        int last = way.size() - 1;
        Vec3 here = landed >= 0 ? way.get(last) : way.get(last - 1).lerp(way.get(last), partialTick);
        if (behind < 0) {
            boolean falls = landed >= 0 || way.get(last).y < way.get(last - 1).y - 0.5;
            boolean rises = way.get(last).y > way.get(last - 1).y + 0.3;
            return here.add(falls ? new Vec3(0, behind, 0) : rises ? new Vec3(0, -behind, 0) : new Vec3(side.z, 0, -side.x).scale(-behind));
        }
        for (int i = last - 1; i >= 0; i--) {
            double step = here.distanceTo(way.get(i));
            if (behind <= step) {
                return step < 1e-4 ? here : here.lerp(way.get(i), behind / step);
            }
            behind -= (float) step;
            here = way.get(i);
        }
        return here.subtract(0, behind, 0);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float after = landed < 0 ? 0 : time - landed;
        float shown = Math.min(1, time / 3) * Mth.clamp((AFTER - after) / 6, 0, 1);
        float lead = AHEAD + after * GOES_ON;
        float turn = time * 0.25f;
        DragonBody.render(fx.pose(), fx.buffers(), behind -> {
            Vector3f at = fx.local(along(behind - lead, partialTick));
            float wide = COIL * Math.min(1, behind / OPENS);
            float angle = behind * TIGHT + turn;
            return at.add(side.x * wide * Mth.cos(angle) - side.z * wide * Mth.sin(angle), 0, side.z * wide * Mth.cos(angle) + side.x * wide * Mth.sin(angle));
        }, side, size, false, rgb, shown, 7);
        burst(fx.local(start), time / 10, 0.6f);
        if (landed >= 0) {
            burst(fx.local(way.getLast()), after / AFTER, 1);
        }
    }

    /** The air and the light where it goes through the ground. */
    private void burst(Vector3f at, float t, float strong) {
        LightBrush light = new LightBrush(new Matrix4f().translation(at));
        float seen = at.length() < INSIDE ? WITHIN : 1;                                  // whoever stands in it must still see
        if (t < 1) {
            float open = 1 - (1 - t) * (1 - t) * (1 - t);
            float left = (1 - t) * (1 - t) * strong;
            light.ground(LightBrush.Light.SHOCK, 0, 0.08f, 0, RING * strong * open, rgb, left, 11);
            light.wall(0.6f + RING * 0.5f * strong * open, 5 * strong * (1 - 0.5f * t), rgb, left * 0.8f * seen, 13);
            if (seen == 1) {
                light.wall(0.4f + 0.8f * open, 11 * strong, 0xFFFFFF, left * 0.6f, 17);
            }
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return landed < 0 ? 0 : Math.max(0, 1 - (age + partialTick - landed) / 12);
    }

    @Override
    public float flash(float partialTick) {
        return landed < 0 ? 0 : 0.1f * Math.max(0, 1 - (age + partialTick - landed) / 4);
    }

    @Override
    public Vec3 center() {
        return body.position();
    }

    @Override
    public double reach() {
        return 72;
    }
}
