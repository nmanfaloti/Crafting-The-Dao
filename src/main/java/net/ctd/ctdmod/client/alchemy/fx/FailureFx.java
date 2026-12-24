package net.ctd.ctdmod.client.alchemy.fx;

import java.util.List;
import java.util.Optional;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.alchemy.CauldronTier;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.client.alchemy.PotGeometry;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.network.RefiningFailurePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A refining goes wrong. Sludge: the Qi goes out and a black smoke falls down the sides of the pot. Explosion: the Qi
 * collapses into the pot, then everything bursts and the lid is blown away.
 */
public final class FailureFx implements WorldEffect {
    private static final int SOOT = 0x15121A;
    private static final int ROT = 0x4E6B1E;
    private static final int BLAST = 0xFF7A1E;
    private static final int SLUDGE_TIME = 70;
    private static final int BLAST_TIME = 85;
    private static final double LID_SPEED = 0.46;
    private static final double GRAVITY = 0.028;

    private final RefiningFailurePayload failure;
    private final PotGeometry pot;
    private final Vec3 mouth;
    private final Vec3 foot;
    private final Optional<CauldronTier.Lid> lid;
    private int age;

    FailureFx(RefiningFailurePayload failure) {
        this.failure = failure;
        this.pot = PotGeometry.at(failure.pos());
        this.mouth = pot.mouthAt(failure.pos());
        this.foot = pot.footAt(failure.pos());
        this.lid = failure.exploded() && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getBlockEntity(failure.pos()) instanceof AlchemyCauldronEntity cauldron
                && cauldron.isAssembled() ? cauldron.tier().formedModel().flatMap(CauldronTier.FormedModel::lid) : Optional.empty();
    }

    @Override
    public void tick() {
        age++;
        if (failure.exploded()) {
            if (age == 1) {
                WorldEffects.sound(mouth, SoundEvents.BEACON_DEACTIVATE, 1.5f, 1.6f);
                WorldEffects.sound(mouth, SoundEvents.WARDEN_SONIC_CHARGE, 0.7f, 1.8f);
            } else if (age == RefiningFailurePayload.FUSE) {
                WorldEffects.sound(mouth, SoundEvents.DRAGON_FIREBALL_EXPLODE, 2, 0.8f);
                lid.ifPresent(thrown -> WorldEffects.sound(mouth, SoundEvents.BELL_BLOCK, 2, 0.6f));
            } else if (age == landing() && lid.isPresent()) {
                WorldEffects.sound(lidAt(age), SoundEvents.ANVIL_LAND, 0.8f, 0.7f);
            }
        } else if (age == 1) {
            WorldEffects.sound(mouth, SoundEvents.FIRE_EXTINGUISH, 1.2f, 0.6f);
            WorldEffects.sound(mouth, SoundEvents.BEACON_DEACTIVATE, 0.8f, 0.7f);
        } else if (age == 12 || age == 26) {
            WorldEffects.sound(mouth, SoundEvents.SLIME_BLOCK_PLACE, 1, 0.5f);
        }
    }

    @Override
    public boolean isOver() {
        return age >= (failure.exploded() ? BLAST_TIME : SLUDGE_TIME);
    }

    @Override
    public Vec3 center() {
        return mouth;
    }

    @Override
    public double reach() {
        return RefiningFailurePayload.RADIUS;
    }

    @Override
    public float shake(float partialTick) {
        return failure.exploded() ? FxMath.hit(age + partialTick, RefiningFailurePayload.FUSE, 24) : 0;
    }

    @Override
    public float flash(float partialTick) {
        return failure.exploded() ? 0.3f * FxMath.hit(age + partialTick, RefiningFailurePayload.FUSE, 7) : 0;
    }

    boolean isLidFlying() {
        return lid.isPresent() && age >= RefiningFailurePayload.FUSE;
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float time = age + partialTick;
        if (!failure.exploded()) {
            sludge(brush, time);
        } else if (time < RefiningFailurePayload.FUSE) {
            collapse(brush, time / RefiningFailurePayload.FUSE);
        } else {
            blast(brush, time - RefiningFailurePayload.FUSE);
            lid.ifPresent(thrown -> drawLid(brush, thrown, time));
        }
    }

    private void sludge(FxBrush brush, float time) {
        float shown = FxMath.window(time, 0, 8, SLUDGE_TIME - 30, SLUDGE_TIME);
        brush.facing(Effect.GLOW, mouth, 1.6f, failure.color(), FxMath.hit(time, 0, 14), 1);    // the last of the Qi
        for (int i = 0; i < 9; i++) {
            float t = Mth.clamp((time - 2 * i) / 46, 0, 1);
            double angle = i * 2.4;
            double out = pot.radius() * (0.2 + 1.3 * t);
            double y = 0.5 * Math.sin(t * Math.PI) - (mouth.y - foot.y) * t * t;
            brush.facing(Effect.MIST, mouth.add(Math.cos(angle) * out, y + 0.2, Math.sin(angle) * out), 0.7f + 0.9f * t,
                    i % 3 == 0 ? ROT : SOOT, shown * (1 - t * 0.6f), 2 + i);
        }
        float spread = FxMath.ramp(time, 14, 50);
        for (int i = 0; i < 7; i++) {                                                            // it crawls on the ground
            double angle = i * Math.PI * 2 / 7;
            double out = pot.radius() * (0.8 + 1.4 * spread);
            brush.facing(Effect.MIST, foot.add(Math.cos(angle) * out, 0.25, Math.sin(angle) * out), 0.5f + 0.5f * spread,
                    i % 2 == 0 ? ROT : SOOT, 0.7f * spread * shown, 12 + i);
        }
    }

    private void collapse(FxBrush brush, float t) {
        for (int i = 0; i < 16; i++) {
            double angle = i * 2.4;
            double far = 5 + 2 * FxMath.random(i, 1);
            double height = 3 * FxMath.random(i, 2) - 0.5;
            List<Vec3> points = FxMath.path(u -> mouth.add(Math.cos(angle + u) * far * (1 - u), height * (1 - u), Math.sin(angle + u) * far * (1 - u)),
                    Math.max(0, t - 0.4), t, 10);
            brush.ribbon(Effect.RIBBON, points, along -> 0.05f + 0.1f * along, FxMath.mix(t, failure.color(), 0xFFFFFF), along -> along, i);
        }
        brush.facing(Effect.WAVE, mouth, 4.5f * (1 - t) + 0.2f, failure.color(), t, 17);
        brush.facing(Effect.GLOW, mouth, 3 - 2 * t, 0xFFFFFF, t, 18);
    }

    private void blast(FxBrush brush, float time) {
        float fire = FxMath.hit(time, 0, 18);
        float wave = FxMath.hit(time, 0, 26);
        brush.facing(Effect.FIREBALL, mouth, 0.8f + 2.2f * (1 - fire), BLAST, fire, 20);
        brush.facing(Effect.GLOW, mouth, 6, BLAST, fire, 21);
        brush.facing(Effect.RAYS, mouth, 5, 0xFFC87A, fire, 22);
        brush.flat(Effect.WAVE, foot.add(0, 0.08, 0), 1 + 11 * (1 - wave), BLAST, wave, 23);
        brush.facing(Effect.WAVE, mouth, 0.6f + 5 * (1 - wave), 0xFFE0B0, wave, 24);
        float smoke = FxMath.window(time, 2, 10, 34, BLAST_TIME - RefiningFailurePayload.FUSE);
        for (int i = 0; i < 8; i++) {
            double angle = i * 2.4;
            double out = 0.5 + 0.035 * time * (0.6 + 0.6 * FxMath.random(i, 3));
            brush.facing(Effect.MIST, mouth.add(Math.cos(angle) * out, 0.3 + 0.03 * time * (0.5 + FxMath.random(i, 4)), Math.sin(angle) * out),
                    1.1f + 0.02f * time, SOOT, smoke, 25 + i);
        }
        brush.facing(Effect.SPARKS, mouth, 3, BLAST, smoke, 34);
    }

    // THE LID

    private double heading() {
        return FxMath.random(failure.pos().hashCode(), 5) * Math.PI * 2;
    }

    /** Tick when the lid is back at the height of the ground. */
    private int landing() {
        double drop = mouth.y - foot.y;
        return RefiningFailurePayload.FUSE + (int) ((LID_SPEED + Math.sqrt(LID_SPEED * LID_SPEED + 2 * GRAVITY * drop)) / GRAVITY);
    }

    private Vec3 lidAt(float time) {
        float t = Math.min(time, landing()) - RefiningFailurePayload.FUSE;
        return mouth.add(Math.cos(heading()) * 0.09 * t, LID_SPEED * t - GRAVITY * t * t / 2, Math.sin(heading()) * 0.09 * t);
    }

    private void drawLid(FxBrush brush, CauldronTier.Lid thrown, float time) {
        float t = Math.min(time, landing()) - RefiningFailurePayload.FUSE;
        Vector3f local = brush.local(lidAt(time));
        PoseStack pose = brush.pose();
        pose.pushPose();
        pose.translate(local.x, local.y, local.z);
        pose.mulPose(Axis.YP.rotationDegrees(t * 9));
        pose.mulPose(Axis.XP.rotationDegrees(time < landing() ? t * 17 : 180));
        Meshes.render(thrown.mesh(), false, pose, brush.buffers(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
