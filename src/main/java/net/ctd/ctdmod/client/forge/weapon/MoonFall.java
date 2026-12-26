package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.SkyfallPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The rain of the ninth heaven: an arrow goes up until nobody sees it, the day darkens and a moon opens up there. Its light lies down on the
 * ground where it will fall. Then it all comes down at once, and arrows of light after it.
 */
public final class MoonFall implements WorldEffect {
    static final int MOON = 0xBFD8FF;
    private static final int SILVER = 0xE8F1FF;
    /** Ticks the arrow is seen going up, and how high it goes. */
    private static final float RISES = 9;
    private static final float SKY = 70;
    /** The moon: how high over the place and how big, in blocks, and ticks it takes to open. */
    private static final float MOON_HIGH = 46;
    private static final float MOON_SIZE = 17;
    private static final float OPENS = 16;
    /** The column: ticks it stands, and ticks its head takes to come down. */
    private static final float COLUMN = 17;
    private static final float FALLS = 2.5f;
    /** An arrow of the rain: ticks it falls for and then shines, from how high, and how many leave each tick. */
    private static final float DROP = 5;
    private static final float SPLASH = 6;
    private static final float DROP_HIGH = 24;
    private static final int DROPS = 5;
    private static final int LEAVES = 14;

    private static final Map<String, MoonFall> LAST = new HashMap<>();

    private final Level level;
    @Nullable
    private final Entity target;
    private final Vec3 from;
    private final SkyfallPayload fall;
    private final int seed = RandomSource.create().nextInt(1 << 12);
    private Vec3 place;
    private Vec3 before;
    private boolean locked;
    private int age;

    private MoonFall(Level level, SkyfallPayload fall) {
        this.level = level;
        this.fall = fall;
        target = level.getEntity(fall.target());
        Entity shooter = level.getEntity(fall.shooter());
        from = shooter == null ? fall.place() : shooter.getEyePosition().add(0, 0.8, 0);
        place = fall.place();
        before = place;
    }

    private static String key(SkyfallPayload fall) {
        return fall.shooter() + "/" + fall.column();
    }

    public static void tell(Level level, SkyfallPayload fall) {
        MoonFall last = LAST.get(key(fall));
        if (last != null && !last.isOver() && fall.left() <= fall.locks()) {
            last.place = fall.place();
            last.locked = true;
            return;
        }
        MoonFall next = new MoonFall(level, fall);
        LAST.put(key(fall), next);
        WorldEffects.add(next);
    }

    @Override
    public void tick() {
        age++;
        before = place;
        if (!locked && age < fall.left() - fall.locks() && target != null && target.isAlive()) {
            place = new Vec3(target.getX() + fall.aside().x, target.onGround() && fall.column() == 0 ? target.getY() : place.y, target.getZ() + fall.aside().z);
        }
        if (age == Math.round(OPENS * 0.6f)) {
            WorldEffects.sound(place, SoundEvents.BEACON_ACTIVATE, 3, 0.55f);
        }
        if (age == fall.left() - fall.locks()) {
            WorldEffects.sound(place, SoundEvents.BELL_RESONATE, 3, 1.3f);
        }
        if (age == fall.left()) {
            land();
        }
        int into = age - fall.left();
        if (into > 0 && into < fall.rains() && age % 2 == 0) {
            WorldEffects.sound(drop(age * DROPS), SoundEvents.TRIDENT_HIT_GROUND, 0.6f, 1.4f + 0.05f * (age % 5));
        }
        if (isOver()) {
            LAST.remove(key(fall), this);
        }
    }

    private void land() {
        BlockPos under = BlockPos.containing(place.x, place.y - 0.2, place.z);
        if (!level.getBlockState(under).isAir()) {
            WorldEffects.add(new QuakeShock(level, place, under, fall.radius() * 2, SILVER, MOON));
        }
        WorldEffects.sound(place, SoundEvents.LIGHTNING_BOLT_IMPACT, 5, 0.6f);
        WorldEffects.sound(place, SoundEvents.GENERIC_EXPLODE.value(), 4, 0.7f);
        WorldEffects.sound(place, SoundEvents.TRIDENT_THUNDER.value(), 4, 1.2f);
    }

    @Override
    public boolean isOver() {
        return age > fall.left() + Math.max(COLUMN, fall.rains() + DROP) + LEAVES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        Vector3f ground = fx.local(before.lerp(place, partialTick));
        LightBrush light = new LightBrush(new Matrix4f());
        rise(fx, light, time);
        moon(light, ground, time);
        warning(light, ground, time);
        rain(fx, light, time - fall.left() - 2);
        column(light, ground, time - fall.left());
        light.paint();
    }

    private void rise(FxBrush fx, LightBrush light, float time) {
        if (time > RISES + 6) {
            return;
        }
        Vector3f foot = fx.local(from);
        Vector3f head = new Vector3f(foot).add(0, SKY * LightArt.ramp(time, 0, RISES), 0);
        Vector3f tail = new Vector3f(foot).add(0, SKY * LightArt.ramp(time, 4, RISES), 0);
        float strength = 1 - LightArt.ramp(time, RISES, 6);
        light.line(LightBrush.Light.CUT, tail, head, 0.30f, MOON, 0.6f * strength, 2);
        light.line(LightBrush.Light.CUT, tail, head, 0.09f, SILVER, strength, 1);
        light.facing(LightBrush.Light.STAR, head, 2.2f, 0, SILVER, strength, 4);
    }

    private float left(float time) {
        return 1 - LightArt.ramp(time, fall.left() + fall.rains(), LEAVES);
    }

    private void moon(LightBrush light, Vector3f ground, float time) {
        float open = LightArt.ramp(time, 5, OPENS);
        float shown = open * left(time);
        if (shown <= 0) {
            return;
        }
        Vector3f at = new Vector3f(ground).add(0, MOON_HIGH, 0);
        float struck = LightArt.fade(time, fall.left() - 2, 9);
        light.facing(LightBrush.Light.FULLMOON, at, MOON_SIZE * (0.55f + 0.45f * open) * (1 + 0.12f * struck), 0, MOON, shown, seed);
        light.facing(LightBrush.Light.STAR, at, MOON_SIZE * 1.4f, 0, SILVER, struck, 6);
    }

    /** The light of the moon on the ground, as wide as what will fall, and a rim that closes on it. */
    private void warning(LightBrush light, Vector3f ground, float time) {
        float shown = LightArt.ramp(time, 8, 10) * (1 - LightArt.ramp(time, fall.left(), 3));
        if (shown <= 0) {
            return;
        }
        float y = ground.y + 0.04f;
        float near = LightArt.ramp(time, fall.left() - fall.locks(), fall.locks());
        light.ground(LightBrush.Light.FULLMOON, ground.x, y, ground.z, fall.radius() * 1.75f, 0.01f * time, MOON, (0.35f + 0.5f * near) * shown, seed);
        light.ground(LightBrush.Light.SHOCK, ground.x, y + 0.02f, ground.z, Mth.lerp(near, fall.rain(), fall.radius() * 1.05f), SILVER, 0.75f * shown, seed);
        light.line(LightBrush.Light.CUT, new Vector3f(ground), new Vector3f(ground).add(0, MOON_HIGH, 0), 0.05f + 0.25f * near, MOON, (0.25f + 0.55f * near) * shown, 3);
    }

    /** @param time since the fall, in ticks */
    private void column(LightBrush light, Vector3f ground, float time) {
        if (time < -FALLS || time > COLUMN) {
            return;
        }
        float down = MOON_HIGH * (1 - Mth.clamp((time + FALLS) / FALLS, 0, 1));
        float leaves = LightArt.ramp(time, 5, COLUMN - 5);
        float wide = fall.radius() * (1 + 0.35f * LightArt.fade(time, 0, 5)) * (1 - 0.85f * leaves);
        Vector3f foot = new Vector3f(ground).add(0, down, 0);
        Vector3f top = new Vector3f(ground).add(0, MOON_HIGH * 2, 0);                  // the light of a pillar thins out as it goes up
        float strength = 1 - leaves;
        light.line(LightBrush.Light.PILLAR, foot, top, wide * 2.1f, MOON, 0.8f * strength, 1);
        light.line(LightBrush.Light.PILLAR, foot, top, wide * 1.2f, SILVER, strength, 2);
        light.line(LightBrush.Light.PILLAR, foot, top, wide * 0.55f, 0xFFFFFF, strength, 7);
        if (time < 0) {
            light.facing(LightBrush.Light.STAR, foot, 5, 0, SILVER, 1, 1);
            return;
        }
        float open = LightArt.ramp(time, 0, 11);
        for (int i = 0; i < 2; i++) {
            float reach = fall.rain() * (1.5f - 0.5f * i) * (0.15f + 0.85f * open);
            light.ground(LightBrush.Light.SHOCK, ground.x, ground.y + 0.08f + 0.03f * i, ground.z, reach, SILVER, 1 - open * open, seed + i);
        }
        light.facing(LightBrush.Light.STAR, new Vector3f(ground).add(0, 0.8f, 0), 5.5f, 0, SILVER, LightArt.fade(time, 0, 7), 5);
    }

    /** Where one of the arrows falls. */
    private Vec3 drop(int which) {
        RandomSource random = RandomSource.create(which * 7919L + seed);
        random.nextInt();
        double angle = Mth.TWO_PI * random.nextFloat();
        double far = fall.rain() * Math.sqrt(random.nextFloat());
        return place.add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
    }

    /** @param time since the first one left */
    private void rain(FxBrush fx, LightBrush light, float time) {
        for (int tick = Math.max(0, (int) (time - DROP - SPLASH)); tick <= time && tick < fall.rains(); tick++) {
            for (int i = 0; i < DROPS; i++) {
                float own = time - tick - (float) i / DROPS;
                if (own > 0 && own < DROP + SPLASH) {
                    drop(fx, light, tick * DROPS + i, own);
                }
            }
        }
    }

    private void drop(FxBrush fx, LightBrush light, int which, float time) {
        Vector3f foot = fx.local(drop(which));
        Vector3f slant = new Vector3f(0.10f * Mth.sin(which), 1, 0.10f * Mth.cos(which)).mul(DROP_HIGH);
        boolean falls = time < DROP;
        float strength = falls ? 1 : 1 - (time - DROP) / SPLASH;
        float head = falls ? 1 - time / DROP : 0;
        float tail = falls ? Math.min(1, head + 0.42f) : 0.10f * strength;
        Vector3f from = new Vector3f(foot).fma(tail, slant);
        Vector3f to = new Vector3f(foot).fma(head, slant);
        light.line(LightBrush.Light.CUT, from, to, 0.13f, MOON, strength, which);
        light.line(LightBrush.Light.CUT, from, to, 0.05f, SILVER, strength, which);
        if (!falls) {
            light.facing(LightBrush.Light.STAR, new Vector3f(foot).add(0, 0.1f, 0), 0.7f, which, SILVER, strength * strength, which);
            light.ground(LightBrush.Light.SHOCK, foot.x, foot.y + 0.05f, foot.z, 0.35f + 0.9f * (1 - strength), MOON, strength, which);
        }
    }

    @Override
    public float shake(float partialTick) {
        float time = age + partialTick - fall.left();
        return time < 0 ? 0 : Math.max(LightArt.fade(time, 0, 14), time < fall.rains() ? 0.12f : 0);
    }

    @Override
    public float flash(float partialTick) {
        return 0.55f * LightArt.fade(age + partialTick, fall.left(), 5);
    }

    @Override
    public float gloom(float partialTick) {
        float time = age + partialTick;
        return 0.92f * LightArt.ramp(time, 3, OPENS) * left(time);
    }

    @Override
    public Vec3 center() {
        return place;
    }

    @Override
    public double reach() {
        return 160;
    }
}
