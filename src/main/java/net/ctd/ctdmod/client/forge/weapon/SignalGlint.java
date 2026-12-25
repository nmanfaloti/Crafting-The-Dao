package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.Signal;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What a blade flashes before a blow: a small white star for a plain one, a red cross for one to deflect, a golden ring for one to dodge. The shapes differ for who cannot tell the colours. */
public final class SignalGlint implements WorldEffect {
    private static final int LENGTH = 11;
    /** A plain blow comes often: its light and its sound are smaller. */
    private static final int PLAIN_LENGTH = 6;
    private static final float PLAIN_SIZE = 0.38f;
    private static final float PLAIN_VOLUME = 0.35f;
    private static final int PLAIN_COLOR = 0xFFFFFF;
    /** Along the blade, from the hand, in blocks. */
    private static final float ALONG = 0.6f;
    private static final float SIZE = 0.55f;
    private static final float THIN = 0.07f;
    private static final int SIDES = 28;

    private final LivingEntity body;
    private final Signal signal;
    private final int color;
    private final int length;
    private int age;

    public SignalGlint(LivingEntity body, Signal signal) {
        this.body = body;
        this.signal = signal;
        this.color = signal == Signal.PLAIN ? PLAIN_COLOR : ClientConfig.rgb(signal == Signal.RED ? ClientConfig.DEFLECT_COLOR : ClientConfig.DODGE_COLOR);
        this.length = signal == Signal.PLAIN ? PLAIN_LENGTH : LENGTH;
    }

    @Override
    public void tick() {
        if (age++ == 0) {
            switch (signal) {
                case RED -> WorldEffects.sound(center(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, 1.8f);
                case GOLD -> WorldEffects.sound(center(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1, 0.7f);
                default -> WorldEffects.sound(center(), SoundEvents.NOTE_BLOCK_HAT.value(), PLAIN_VOLUME, 1.6f);
            }
        }
    }

    @Override
    public boolean isOver() {
        return age > length || body.isRemoved();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        BodyPose pose = CombatAnimator.shown(body);
        if (pose == null) {
            return;
        }
        float time = (age + partialTick) / (length + 1);
        float strength = Math.min(1, time * 6) * (1 - time * time);
        float size = (signal == Signal.PLAIN ? PLAIN_SIZE : SIZE) * (0.5f + 0.5f * Math.min(1, time * 4));
        Vector3f at = BladeTrail.body(body, fx.camera(), partialTick).mul(pose.weapon(false)).transformPosition(new Vector3f(0, ALONG, 0));
        Vector3f right = new Vector3f(at).negate().cross(new Vector3f(0, 1, 0)).normalize(size);
        Vector3f up = new Vector3f(right).cross(at).normalize(size);
        LightBrush light = new LightBrush(new Matrix4f());
        if (signal == Signal.RED) {
            for (int side = -1; side <= 1; side += 2) {
                Vector3f arm = new Vector3f(right).mul(side).add(up);
                light.line(LightBrush.Light.CUT, new Vector3f(at).sub(arm), new Vector3f(at).add(arm), THIN * 1.6f, color, strength, 5);
            }
        } else if (signal == Signal.GOLD) {
            Vector3f[] ring = new Vector3f[SIDES + 1];
            for (int i = 0; i <= SIDES; i++) {
                float angle = Mth.TWO_PI * i / SIDES;
                ring[i] = new Vector3f(at).fma(Mth.cos(angle), right).fma(Mth.sin(angle), up);
            }
            light.ribbon(LightBrush.Light.SLASH, ring, k -> THIN * 1.3f, color, k -> strength, false, 5);
        }
        light.facing(LightBrush.Light.STAR, at, size * 0.7f, 0, color, strength, 3);
        light.paint();
    }

    @Override
    public Vec3 center() {
        return body.position().add(0, body.getBbHeight() * 0.7, 0);
    }

    @Override
    public double reach() {
        return 48;
    }
}
