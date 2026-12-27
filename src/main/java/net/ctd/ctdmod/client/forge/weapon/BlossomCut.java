package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.network.BlossomPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Petals that were someone cross whom they strike in one line of light. */
public final class BlossomCut implements WorldEffect {
    private static final int LENGTH = 8;
    private static final int PETALS = 26;
    private static final float WIDE = 0.42f;

    private final Vec3 from;
    private final Vec3 to;
    private final Petals petals = new Petals(BlossomShock.PLUM, LightBrush.Light.PETAL);
    private int age;

    private BlossomCut(Vec3 from, Vec3 to) {
        this.from = from;
        this.to = to;
    }

    public static void show(BlossomPayload told) {
        Vec3 way = told.heart().subtract(told.from());
        WorldEffects.add(new BlossomCut(told.from(), told.heart().add(way)));
        WorldEffects.add(new BlossomShock(told.heart(), way.normalize(), told.last() ? 2.6f : 0.9f));
        WorldEffects.sound(told.heart(), SoundEvents.PLAYER_ATTACK_SWEEP, 1, told.last() ? 0.7f : 1.5f);
    }

    @Override
    public void tick() {
        if (age++ == 0) {
            Vec3 way = to.subtract(from);
            for (int i = 0; i < PETALS; i++) {
                petals.fling(from.add(way.scale((double) i / PETALS)), way.scale(0.05), 0.12);
            }
        }
        petals.tick();
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH && petals.isEmpty();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        LightBrush light = new LightBrush(new Matrix4f());
        float time = Math.min(1, (age + partialTick) / LENGTH);
        if (time < 1) {
            float head = Mth.clamp(time * 4, 0, 1);
            float tail = Mth.clamp(time * 2.5f - 0.6f, 0, 1);
            Vector3f start = fx.local(from.lerp(to, tail));
            Vector3f end = fx.local(from.lerp(to, head));
            Vector3f along = new Vector3f(end).sub(start).mul(0.5f);
            Vector3f middle = new Vector3f(start).add(end).mul(0.5f);
            if (along.lengthSquared() > 1e-4f) {
                Vector3f across = new Vector3f(along).cross(middle).normalize(WIDE * (1 - time));
                light.quad(LightBrush.Light.CUT, middle, across, along, BlossomShock.PLUM.deep(), 1, 0);
                light.quad(LightBrush.Light.CUT, middle, new Vector3f(across).mul(0.4f), along, BlossomShock.PLUM.bright(), 1, 1);
            }
        }
        petals.draw(fx, light, partialTick);
        light.paint();
    }

    @Override
    public Vec3 center() {
        return from.lerp(to, 0.5);
    }

    @Override
    public double reach() {
        return 64;
    }
}
