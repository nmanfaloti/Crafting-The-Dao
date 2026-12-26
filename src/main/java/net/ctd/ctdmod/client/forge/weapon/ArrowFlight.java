package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.network.ArrowEndPayload;
import net.ctd.ctdmod.network.ArrowPayload;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** An arrow and the thin line it draws in the air. The server tells where it stops. */
public final class ArrowFlight implements WorldEffect {
    private static final int CODE = SpiritWeaponItem.code(WeaponKind.BOW, WeaponRank.MORTAL);
    private static final float LENGTH = 0.92f;
    /** Ticks the line stays in the air, an arrow stays in a wall, and one that was turned aside falls. */
    private static final float LINE = 7;
    private static final int STAYS = 70;
    private static final int FALLS = 12;
    /** Ticks it goes on without news. */
    private static final int LATE = 6;
    private static final float THIN = 0.045f;
    private static final int PARTS = 14;
    /** Where the hand of a bow is beside the eyes, in blocks: the line leaves from there, and joins the way of the arrow this far ahead. */
    private static final float BESIDE = 0.32f;
    private static final float BELOW = 0.28f;
    private static final float JOINS = 5;
    private static final float CLEAR = 1.6f;
    /** The ground breaks under one that goes through all, this often, if it is not higher than that. In blocks. */
    private static final double FURROW = 1.9;
    private static final double LOW = 2.4;
    private static final float CRACK = 0.95f;
    private static final float STAR = 5;

    private static final Map<Integer, ArrowFlight> FLYING = new HashMap<>();

    private final Level level;
    private final int id;
    private final Vec3 start;
    private final Vec3 speed;
    private final float gravity;
    private final float life;
    private final float size;
    private final boolean furrows;
    private final int rgb;
    private final Vec3 hand;
    private float age;
    private double furrowed;
    /** When it stopped, in ticks; and what stopped it. */
    private float stopped = Float.MAX_VALUE;
    private ArrowEndPayload.End how = ArrowEndPayload.End.LOST;
    private Vec3 end = Vec3.ZERO;

    private ArrowFlight(Level level, Entity shooter, int id, Vec3 start, Vec3 speed, float gravity, float range, float size, boolean furrows) {
        this.level = level;
        this.id = id;
        this.start = start;
        this.speed = speed;
        this.gravity = gravity;
        this.size = size;
        this.furrows = furrows;
        life = range / (float) speed.length();
        rgb = shooter instanceof LivingEntity body ? light(body) : MoonFall.MOON;
        hand = new Vec3(speed.z, 0, -speed.x).normalize().scale(BESIDE).subtract(0, BELOW, 0);
    }

    /** Plain steel barely shines, and an arrow goes too fast to be seen without a little more. */
    static int light(LivingEntity body) {
        return BladeTrail.hasLight(body) ? BladeTrail.light(body) : MoonFall.MOON;
    }

    public static void launch(Level level, ArrowPayload arrow) {
        ArrowFlight flight = new ArrowFlight(level, level.getEntity(arrow.shooter()), arrow.id(), arrow.from(), arrow.speed(), arrow.gravity(), arrow.range(), arrow.size(), arrow.pierce());
        FLYING.put(arrow.id(), flight);
        WorldEffects.add(flight);
    }

    /** One that is only seen. @param range how far it goes, in blocks, unless a wall is nearer */
    static ArrowFlight seen(LivingEntity body, Vec3 from, Vec3 heading, float range) {
        Vec3 way = body.level().clip(new ClipContext(from, from.add(heading.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getLocation().subtract(from);
        ArrowFlight flight = new ArrowFlight(body.level(), body, 0, from, heading.scale(3.2), 0, (float) way.length(), 1.4f, false);
        flight.stopped = flight.life;
        flight.end = from.add(way);
        flight.how = way.length() < range - 0.1 ? ArrowEndPayload.End.STUCK : ArrowEndPayload.End.LOST;
        return flight;
    }

    public static void stop(ArrowEndPayload news) {
        ArrowFlight flight = FLYING.remove(news.id());
        if (flight != null) {
            flight.end = news.at();
            flight.how = news.how();
            flight.stopped = Math.max(0.01f, (float) (news.at().distanceTo(flight.start) / flight.speed.length()));
        }
    }

    @Override
    public void tick() {
        float before = age++;
        if (furrows) {
            furrow(Math.min(age, Math.min(stopped, life)));
        }
        if (stopped > before && stopped <= age) {
            land();
        }
    }

    private void land() {
        switch (how) {
            case STUCK -> WorldEffects.sound(end, SoundEvents.ARROW_HIT, 0.8f, 1.1f);
            case TURNED -> WorldEffects.sound(end, SoundEvents.TRIDENT_HIT_GROUND, 0.7f, 1.6f);
            default -> {
            }
        }
    }

    private void furrow(float until) {
        double gone = until * speed.length();
        while (furrowed + FURROW <= gone) {
            furrowed += FURROW;
            Vec3 over = place((float) (furrowed / speed.length()));
            BlockHitResult ground = level.clip(new ClipContext(over, over.subtract(0, LOW, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (ground.getType() != HitResult.Type.MISS) {
                WorldEffects.add(new QuakeShock(level, ground.getLocation(), ground.getBlockPos(), CRACK, rgb, 0));
            }
        }
    }

    @Override
    public boolean isOver() {
        boolean over = stopped == Float.MAX_VALUE ? age > life + LATE : age > stopped + switch (how) {
            case STUCK -> STAYS;
            case TURNED -> FALLS;
            default -> LINE;
        };
        if (over) {
            FLYING.remove(id);
        }
        return over;
    }

    /** Where the server has it, this long after it left. */
    private Vec3 place(float time) {
        return start.add(speed.scale(time)).subtract(0, gravity * time * Math.max(0, time - 1) / 2, 0);
    }

    /** Where it is seen: it leaves from the bow, not from the eyes. */
    private Vec3 seen(float time) {
        double joins = Mth.clamp(1 - time * speed.length() / JOINS, 0, 1);
        return place(time).add(hand.scale(joins * joins));
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float now = Math.min(time, Math.min(stopped, life));
        LightBrush light = new LightBrush(new Matrix4f());
        float left = 1 - Math.max(0, time - Math.min(stopped, life)) / LINE;
        if (left > 0) {
            line(fx, light, now, time, left);
        }
        float since = time - stopped;
        if (since >= 0 && since < STAR && how != ArrowEndPayload.End.LOST) {
            light.facing(LightBrush.Light.STAR, fx.local(end), 0.55f * size * (1 - since / STAR), 0.4f, rgb, 1 - since / STAR, id);
        }
        light.paint();
        if (since < 0 ? time <= life : how == ArrowEndPayload.End.STUCK || how == ArrowEndPayload.End.TURNED) {
            shaft(fx, now, since);
        }
    }

    /** Fine and clear near the head, and a wider breath of air that it opens. */
    private void line(FxBrush fx, LightBrush light, float now, float time, float left) {
        float tail = Math.min(now, Math.max(0, time - LINE));
        Vector3f[] points = new Vector3f[PARTS];
        float[] clear = new float[PARTS];
        for (int i = 0; i < PARTS; i++) {
            points[i] = fx.local(seen(Mth.lerp((float) i / (PARTS - 1), tail, now)));
            clear[i] = light.away(points[i], CLEAR);
        }
        LightBrush.Along strength = k -> clear[Math.round(k * (PARTS - 1))] * left * k;
        light.ribbon(LightBrush.Light.CUT, points, k -> THIN * size * (1.2f + 2.6f * (1 - k)), rgb, k -> 0.45f * strength.at(k), true, id);
        light.ribbon(LightBrush.Light.CUT, points, k -> THIN * size, rgb, strength, true, id + 1);
    }

    private void shaft(FxBrush fx, float now, float since) {
        Vec3 at = since >= 0 ? end : seen(now);
        Vector3f way = seen(now + 0.05f).subtract(seen(Math.max(0, now - 0.05f))).toVector3f().normalize();
        Matrix4f pose = new Matrix4f(fx.pose().last().pose()).translate(fx.local(at));
        float sunk = 1;
        if (since >= 0 && how == ArrowEndPayload.End.TURNED) {
            Vec3 back = speed.normalize().scale(-0.16 * since).add(0, 0.24 * since - 0.03 * since * since, 0);
            pose.translate(back.toVector3f()).rotateX(since * 0.9f);
            sunk = 0.5f;
        } else if (since >= 0) {
            way.y += 0.10f * Mth.cos(since * 2.6f) * (float) Math.exp(-since * 0.35f);        // it still trembles in the wall
            way.normalize();
        } else if (fx.local(at).length() < 1.1f) {
            return;
        }
        pose.rotate(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way)).scale(1 + 0.35f * (size - 1)).translate(0, -LENGTH * sunk, 0);
        int lit = LevelRenderer.getLightColor(level, BlockPos.containing(at.subtract(speed.normalize().scale(0.4))));
        BowShapes.arrow(CODE, pose, WeaponClient.brightness(lit));
    }

    @Override
    public Vec3 center() {
        return seen(Math.min(age, Math.min(stopped, life)));
    }

    @Override
    public double reach() {
        return 96;
    }
}
