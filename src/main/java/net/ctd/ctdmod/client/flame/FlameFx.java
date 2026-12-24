package net.ctd.ctdmod.client.flame;

import java.util.Optional;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameCaster;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.network.FlameBurstPayload;
import net.ctd.ctdmod.network.FlameChargePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** What players see of the flames thrown around them, besides the flames in flight. */
public final class FlameFx {
    private FlameFx() {
    }

    static Optional<AlchemyFlame> flame(ResourceLocation id) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? Optional.empty()
                : minecraft.level.registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).getOptional(id);
    }

    public static void charge(FlameChargePayload payload) {
        Charge.stop(payload.player());
        Minecraft minecraft = Minecraft.getInstance();
        Entity player = minecraft.level == null ? null : minecraft.level.getEntity(payload.player());
        if (player != null && payload.power() > 0) {
            flame(payload.flame()).ifPresent(flame -> Charge.start(new Charge(player, flame, payload.power())));
        }
    }

    public static void burst(FlameBurstPayload payload) {
        flame(payload.flame()).ifPresent(flame -> WorldEffects.add(new Burst(payload, flame)));
    }

    /** A flame growing in front of the player who gathers it. */
    private static final class Charge implements WorldEffect {
        private static final java.util.Map<Integer, Charge> RUNNING = new java.util.HashMap<>();
        private static final float SMALLEST = 0.06f;
        private static final float BIGGEST = 0.17f;
        /** Place of the flame from the eyes: forwards, and down. */
        private static final double FORWARD = 0.95;
        private static final double DOWN = 0.38;

        private final Entity player;
        private final AlchemyFlame flame;
        private final float power;
        private int age;
        private boolean over;

        private Charge(Entity player, AlchemyFlame flame, float power) {
            this.player = player;
            this.flame = flame;
            this.power = power;
        }

        static void start(Charge charge) {
            RUNNING.put(charge.player.getId(), charge);
            WorldEffects.add(charge);
        }

        static void stop(int player) {
            Charge charge = RUNNING.remove(player);
            if (charge != null) {
                charge.over = true;
            }
        }

        @Override
        public void tick() {
            age++;
            if (player.isRemoved() || !player.isAlive()) {
                stop(player.getId());
            }
        }

        @Override
        public boolean isOver() {
            return over;
        }

        @Override
        public void render(FxBrush brush, float partialTick) {
            float gathered = Mth.clamp((age + partialTick) / FlameCaster.FULL_CHARGE, 0, 1);
            float full = gathered < 1 ? 0 : 0.08f * Mth.sin((age + partialTick) * 0.6f);
            Vec3 look = player.getViewVector(partialTick);
            Vec3 at = player.getEyePosition(partialTick).add(look.scale(FORWARD)).subtract(player.getUpVector(partialTick).scale(DOWN));
            PoseStack pose = brush.pose();
            pose.pushPose();
            pose.translate(at.x - brush.camera().x, at.y - brush.camera().y, at.z - brush.camera().z);
            FlamePainter.gathered(flame, pose, brush.buffers(), Mth.lerp(gathered * power, SMALLEST, BIGGEST) * (1 + full),
                    Mth.lerp(gathered, 0.5f, 1), player.getId());
            pose.popPose();
        }

        @Override
        public Vec3 center() {
            return player.position();
        }

        @Override
        public double reach() {
            return 64;
        }
    }

    /** A thrown flame that bursts, or a seed that is absorbed. */
    private static final class Burst implements WorldEffect {
        private static final int LENGTH = 16;
        private static final int TONGUES = 6;

        private final FlameBurstPayload burst;
        private final AlchemyFlame flame;
        private final int seed;
        private int age;

        private Burst(FlameBurstPayload burst, AlchemyFlame flame) {
            this.burst = burst;
            this.flame = flame;
            this.seed = burst.at().hashCode() & 0x7F;
        }

        @Override
        public void tick() {
            age++;
        }

        @Override
        public boolean isOver() {
            return age >= LENGTH;
        }

        @Override
        public void render(FxBrush brush, float partialTick) {
            float t = (age + partialTick) / LENGTH;
            float open = 1 - (1 - t) * (1 - t);
            float fade = (1 - t) * Mth.lerp(burst.power(), 0.5f, 1);
            float radius = burst.radius() * Mth.lerp(burst.power(), 0.6f, 1);
            brush.facing(Effect.GLOW, burst.at(), radius * (0.8f + open), flame.color(), fade, seed);
            brush.facing(Effect.RAYS, burst.at(), radius * (0.5f + open), flame.color(), fade * fade, seed);
            brush.facing(Effect.SPARKS, burst.at(), radius * (0.4f + open), flame.color(), fade, seed);
            brush.flat(Effect.WAVE, burst.at(), radius * 1.3f * open, flame.color(), fade * 0.8f, seed);
            for (int i = 0; i < TONGUES; i++) {
                float angle = Mth.TWO_PI * i / TONGUES + seed;
                float size = radius * 0.4f * (1 - t * 0.6f);
                Vec3 at = burst.at().add(Mth.cos(angle) * radius * 0.7 * open, size * 0.5, Mth.sin(angle) * radius * 0.7 * open);
                brush.facing(Effect.FLAME, at, size, flame.color(), fade * 0.8f, seed + i);
            }
        }

        @Override
        public Vec3 center() {
            return burst.at();
        }

        @Override
        public double reach() {
            return FlameBurstPayload.RADIUS;
        }
    }
}
