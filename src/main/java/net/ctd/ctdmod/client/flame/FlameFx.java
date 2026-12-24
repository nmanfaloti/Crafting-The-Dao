package net.ctd.ctdmod.client.flame;

import java.util.Optional;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.DragonStorm;
import net.ctd.ctdmod.alchemy.flame.FlameAttack;
import net.ctd.ctdmod.alchemy.flame.FlameCaster;
import net.ctd.ctdmod.alchemy.flame.StarRain;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.network.FlameBurstPayload;
import net.ctd.ctdmod.network.FlameChargePayload;
import net.ctd.ctdmod.network.FlameFallPayload;
import net.ctd.ctdmod.network.FlameGeyserPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** What players see of the attacks around them, besides those that are entities. */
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
            flame(payload.flame()).ifPresent(flame -> Charge.start(new Charge(player, flame, payload.power(), payload.growth())));
        }
    }

    public static void burst(FlameBurstPayload payload) {
        flame(payload.flame()).ifPresent(flame -> WorldEffects.add(new Burst(payload, flame)));
    }

    public static void geyser(FlameGeyserPayload payload) {
        flame(payload.flame()).ifPresent(flame -> WorldEffects.add(new Geyser(payload, flame)));
    }

    /** Something of an attack comes down from the sky. */
    public static void fall(FlameFallPayload payload) {
        flame(payload.flame()).ifPresent(flame -> flame.carried().flatMap(AlchemyFlame.Carried::attack).ifPresent(attack -> {
            if (attack instanceof DragonStorm storm) {
                WorldEffects.add(new DivingDragon(payload, flame, storm));
            } else if (attack instanceof StarRain rain) {
                WorldEffects.add(new FallingStar(payload, flame, rain));
            }
        }));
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
        private final float growth;
        /** Radius of the attack, once gathered. */
        private final float radius;
        private int age;
        private boolean over;

        private Charge(Entity player, AlchemyFlame flame, float power, float growth) {
            this.player = player;
            this.flame = flame;
            this.power = power;
            this.growth = growth;
            this.radius = flame.carried().flatMap(AlchemyFlame.Carried::attack).map(FlameAttack::radius).orElse(0f);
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
            float reach = radius * FlameAttack.size(gathered * power, growth);          // the zone, at the feet
            brush.flat(Effect.WAVE, player.getPosition(partialTick).add(0, 0.08, 0), reach, flame.color(), 0.15f + 0.35f * gathered, player.getId() & 0x7F);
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

    /** A flame that bursts: a seed that is absorbed. */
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
                brush.facing(Effect.FIRE, at, size, flame.color(), fade * 0.8f, seed + i);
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

    /** A geyser of fire bursting out of the cracked ground. */
    private static final class Geyser implements WorldEffect {
        private static final int LENGTH = 18;
        private static final float HEIGHT = 1.5f;

        private final FlameGeyserPayload geyser;
        private final AlchemyFlame flame;
        private final int seed;
        private int age;

        private Geyser(FlameGeyserPayload geyser, AlchemyFlame flame) {
            this.geyser = geyser;
            this.flame = flame;
            this.seed = geyser.at().hashCode() & 0x7F;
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
            float up = Mth.sin(Mth.PI * Math.min(1, (float) Math.pow(t, 0.45)));             // bursts at once, sinks slowly
            float size = HEIGHT * geyser.size() * up;
            float fade = Math.min(1, (1 - t) * 3);
            brush.flat(Effect.GLOW, geyser.at().add(0, 0.07, 0), 1.4f, flame.color(), fade * 0.8f, seed);
            brush.facing(Effect.FIRE, geyser.at().add(0, size * 0.8, 0), size, flame.color(), fade, seed);
            brush.facing(Effect.FIRE, geyser.at().add(0, size * 0.45, 0), size * 0.6f, FlamePainter.accent(flame), fade, seed + 2);
            brush.facing(Effect.EMBERS, geyser.at().add(0, size * 0.7, 0), size * 0.9f, FlamePainter.accent(flame), fade, seed);
        }

        @Override
        public Vec3 center() {
            return geyser.at();
        }

        @Override
        public double reach() {
            return FlameGeyserPayload.RADIUS;
        }
    }
}
