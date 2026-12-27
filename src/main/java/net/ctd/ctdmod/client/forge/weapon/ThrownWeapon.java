package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.feat.ThrowFeat;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.network.ThrownWeaponPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The weapon of someone, that rolls away as a wheel and comes back to their hand. Until then their hands are empty. */
public final class ThrownWeapon implements WorldEffect {
    /** Whose weapon is away. */
    private static final Map<Integer, ThrownWeapon> AWAY = new HashMap<>();
    /** Turns in a tick, in radians. */
    private static final float SPIN = 1.15f;
    /** The middle it turns around, along the handle from the hand, and how far from it the blade goes. In blocks. */
    private static final float MIDDLE = 0.5f;
    private static final float RIM = 1.6f;
    private static final float INNER = 0.85f;
    /** Where the point of the blade is on the wheel, and how much of a turn its light covers. In radians. */
    private static final float POINT = 0.35f;
    private static final float TRAIL = 2.5f;
    /** As in the hands. */
    private static final float SIZE = 1.2f;
    /** Seen by who threw it, it is turned aside this much, in radians: right behind it, a wheel is only a line. */
    private static final float ASIDE = 0.6f;
    private static final int HUM = 3;
    private static final float CLEAR = 2.2f;

    private final LivingEntity body;
    private final int code;
    private final int rgb;
    private final Vec3 start;
    private final Vec3 end;
    /** How high its middle is above the feet. */
    private final double up;
    private final int out;
    private final int back;
    private int age;

    private ThrownWeapon(LivingEntity body, int code, ThrownWeaponPayload way) {
        this.body = body;
        this.code = code;
        rgb = BladeTrail.light(body);
        start = way.start();
        end = way.end();
        up = start.y - body.getY();
        out = way.out();
        back = way.back();
    }

    public static void launch(Level level, ThrownWeaponPayload way) {
        if (level.getEntity(way.entity()) instanceof LivingEntity body && body.getMainHandItem().getItem() instanceof SpiritWeaponItem weapon) {
            ThrownWeapon thrown = new ThrownWeapon(body, weapon.code(), way);
            AWAY.put(body.getId(), thrown);
            WorldEffects.add(thrown);
            WorldEffects.add(new Furrow(level, way.start(), way.end(), way.out(), true));
            WorldEffects.sound(way.start(), SoundEvents.TRIDENT_THROW.value(), 1, 0.6f);
        }
    }

    /** Whether the weapon of someone flies: it is not in their hands. */
    public static boolean isAway(LivingEntity body) {
        ThrownWeapon thrown = AWAY.isEmpty() ? null : AWAY.get(body.getId());
        if (thrown != null && (thrown.body != body || thrown.isOver())) {
            AWAY.remove(body.getId());
            return false;
        }
        return thrown != null;
    }

    @Override
    public void tick() {
        age++;
        if (age % HUM == 0) {
            WorldEffects.sound(center(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 0.65f + 0.03f * age);
        }
        if (age == out + back) {
            WorldEffects.sound(center(), SoundEvents.TRIDENT_RETURN, 1, 0.8f);
        }
    }

    @Override
    public boolean isOver() {
        return age >= out + back || body.isRemoved();
    }

    private Vec3 place(float time, float partialTick) {
        Vec3 from = time <= out ? start : body.getPosition(partialTick).add(0, up, 0);
        return from.lerp(end, ThrowFeat.along(time, out, back));
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        if (time > out + back) {
            return;
        }
        Vec3 at = place(time, partialTick);
        Vector3f middle = fx.local(at);
        Vector3f way = end.subtract(start).toVector3f().mul(1, 0, 1).normalize();
        Minecraft game = Minecraft.getInstance();
        boolean own = game.getCameraEntity() == body && game.options.getCameraType().isFirstPerson();
        if (own) {
            way.rotateY(ASIDE);
        }
        float turn = SPIN * time;
        WeaponLook look = WeaponLook.of(code);
        // the model stands along y with its blade to x: x goes ahead, and the top rolls forward
        Matrix4f pose = new Matrix4f(fx.pose().last().pose()).translate(middle).rotateY((float) Math.atan2(-way.z, way.x)).rotateZ(-turn)
                .translate(0, -MIDDLE, 0).scale(SIZE * look.size()).translate(0, -look.grip(), 0);
        // so near the eyes, the handle would fill the view
        if (!own || middle.length() > CLEAR) {
            WeaponMeshes.drawWeapon(code, pose, WeaponClient.light(at));
        }
        LightBrush light = new LightBrush(new Matrix4f());
        float strength = Math.min(1, time / 2) * light.away(middle, CLEAR);
        float head = POINT - turn;
        light.sweep(middle, way, new Vector3f(0, 1, 0), INNER, RIM, head + TRAIL, head, rgb, strength, 5);
        light.sweep(middle, way, new Vector3f(0, 1, 0), RIM * 0.9f, RIM * 1.04f, head + Mth.TWO_PI * 0.95f, head, rgb, 0.6f * strength, 9);
        light.paint();
    }

    @Override
    public Vec3 center() {
        return place(age, 1);
    }

    @Override
    public double reach() {
        return 64;
    }
}
