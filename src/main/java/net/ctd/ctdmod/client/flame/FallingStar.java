package net.ctd.ctdmod.client.flame;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.StarRain;
import net.ctd.ctdmod.client.flame.field.StarSkyPainter;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.network.FlameFallPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A star of violet fire that falls from the night sky, and bursts. */
final class FallingStar implements WorldEffect {
    private static final int AFTER = 16;
    private static final int TRAIL = 9;
    private static final float TRAIL_LENGTH = 0.42f;

    private final FlameFallPayload fall;
    private final AlchemyFlame flame;
    private final Vec3 from;
    /** Radius of its burst. */
    private final float splash;
    private int age;

    FallingStar(FlameFallPayload fall, AlchemyFlame flame, StarRain rain) {
        this.fall = fall;
        this.flame = flame;
        this.splash = rain.splash() * fall.size();
        double high = StarSkyPainter.height(rain.radius() * fall.size());
        double slant = (fall.from().x * 0.37 + fall.from().z * 0.71) % Mth.TWO_PI;           // all the stars of a rain fall the same way
        this.from = new Vec3(fall.to().x + Math.cos(slant) * high * 0.45, fall.from().y + high, fall.to().z + Math.sin(slant) * high * 0.45);
    }

    @Override
    public void tick() {
        if (++age == fall.ticks()) {
            Impact.dust(fall.to(), 0.8f * fall.size());
        }
    }

    @Override
    public boolean isOver() {
        return age > fall.ticks() + AFTER;
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float t = (age + partialTick) / fall.ticks();
        int accent = FlamePainter.accent(flame);
        if (t < 1) {
            float gone = t * t * 0.5f + t * 0.5f;
            Vec3 at = from.lerp(fall.to(), gone);
            List<Vec3> trail = new ArrayList<>(TRAIL);
            for (int i = 0; i < TRAIL; i++) {
                trail.add(from.lerp(fall.to(), Math.max(0, gone - TRAIL_LENGTH * i / (TRAIL - 1))));
            }
            float size = 0.55f * fall.size();
            brush.ribbon(Effect.RIBBON, trail, along -> size * 1.5f * (1 - along), accent, along -> 1 - along, fall.seed());
            brush.ribbon(Effect.RIBBON, trail, along -> size * 0.6f * (1 - along), 0xF4E6FF, along -> 1 - along, fall.seed() + 1);
            brush.facing(Effect.GLOW, at, size * 4.5f, accent, 0.9f, fall.seed());
            brush.facing(Effect.GLOW, at, size * 2, 0xF4E6FF, 1, fall.seed());
            brush.facing(Effect.BLAZE, at, size * 2.4f, accent, 1, fall.seed() * 2);
            brush.facing(Effect.RAYS, at, size * 3, 0xFFFFFF, 0.8f, fall.seed());
            brush.flat(Effect.WAVE, fall.to().add(0, 0.1, 0), splash * (1.5f - 0.5f * t), accent, 0.45f * t, fall.seed());
            return;
        }
        float blown = Mth.clamp((age + partialTick - fall.ticks()) / AFTER, 0, 1);
        float left = (1 - blown) * (1 - blown);
        float spread = 1 - left;
        Vec3 at = fall.to().add(0, 0.8, 0);
        brush.flat(Effect.WAVE, fall.to().add(0, 0.12, 0), splash * (0.4f + 1.3f * spread), accent, left, fall.seed());
        brush.facing(Effect.GLOW, at, splash * (1.1f + spread), flame.color(), left, fall.seed());
        brush.facing(Effect.RAYS, at, splash * (0.7f + 1.1f * spread), 0xE9D0FF, left, fall.seed());
        brush.facing(Effect.STARRY, at.add(0, splash * 0.35, 0), splash * (0.75f + 0.25f * spread), accent, Math.min(1, (1 - blown) * 1.7f), fall.seed());
        brush.facing(Effect.SPARKS, at, splash * (0.6f + spread), accent, left, fall.seed());
        brush.facing(Effect.EMBERS, at, splash * 0.9f, accent, 1 - blown, fall.seed());
    }

    @Override
    public Vec3 center() {
        return fall.to();
    }

    @Override
    public double reach() {
        return FlameFallPayload.RADIUS;
    }

    @Override
    public float shake(float partialTick) {
        return age < fall.ticks() ? 0 : 0.32f * fall.size() * Mth.clamp(1 - (age + partialTick - fall.ticks()) / 7, 0, 1);
    }
}
