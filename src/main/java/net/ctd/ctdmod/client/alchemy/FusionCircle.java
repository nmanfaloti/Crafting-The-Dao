package net.ctd.ctdmod.client.alchemy;

import java.util.Optional;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.FusionOrder.Floating;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.blockentity.alchemy.FloatingIngredients;
import net.ctd.ctdmod.blockentity.alchemy.FloatingIngredients.Falling;
import net.ctd.ctdmod.client.alchemy.fx.AlchemyFx;
import net.ctd.ctdmod.client.alchemy.fx.BrewFx;
import net.ctd.ctdmod.client.render.ItemPileRenderer;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The ingredients turning in a circle over the pot during the Fusion: where each one is, which one the player aims at,
 * and how they are drawn. Drawing and aiming share the same positions.
 */
public final class FusionCircle {
    /** Ticks the ingredients take to come out of the pot. */
    private static final float RISE_TIME = 15;
    private static final float TURN_SPEED = 0.018f;
    /** Height over the top of the pot. */
    private static final double HOVER = 0.5;
    private static final double INSIDE = 0.4;
    /** Room for each ingredient along the circle. */
    private static final double SPACING = 1.4;
    private static final double MIN_RADIUS = 0.55;
    private static final double MAX_RADIUS = 1.2;
    private static final float ITEM_SCALE = 0.5f;
    private static final float AIMED_SCALE = 1.35f;
    /** Half the side of the box to aim at. */
    private static final double AIM_SIZE = 0.24;
    private static final double AIM_DISTANCE = 6;
    /** Half the width of the cloud under an ingredient, and how far under its middle it is. */
    private static final float CLOUD_SIZE = 0.44f;
    private static final double CLOUD_DROP = 0.10;
    private static final int PUFFS = 5;
    /** Ticks between two puffs left behind. */
    private static final float PUFF_STEP = 8;

    private FusionCircle() {
    }

    /** The ingredient the player aims at over this cauldron, if any. */
    public static Optional<Floating> aimed(BlockPos cauldronPos, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null
                || !(minecraft.level.getBlockEntity(cauldronPos) instanceof AlchemyCauldronEntity cauldron)) {
            return Optional.empty();
        }
        return Optional.ofNullable(aimed(cauldron, minecraft.player, partialTick));
    }

    @Nullable
    private static Floating aimed(AlchemyCauldronEntity cauldron, Player player, float partialTick) {
        FloatingIngredients floating = cauldron.floatingIngredients();
        if (floating == null) {
            return null;
        }
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 look = player.getViewVector(partialTick);
        Vec3 end = eye.add(look.scale(AIM_DISTANCE));
        Floating best = null;
        double straightest = -1;
        for (Floating item : floating.items()) {
            Vec3 at = position(cauldron, floating, item.place(), partialTick).add(Vec3.atLowerCornerOf(cauldron.getBlockPos()));
            // Of those under the crosshair, the best centred: one in front must not hide another
            double straight = at.subtract(eye).normalize().dot(look);
            if (straight > straightest && AABB.ofSize(at, AIM_SIZE * 2, AIM_SIZE * 2, AIM_SIZE * 2).clip(eye, end).isPresent()) {
                straightest = straight;
                best = item;
            }
        }
        return best;
    }

    /** Where an ingredient floats, from the corner of the core block. */
    private static Vec3 position(AlchemyCauldronEntity cauldron, FloatingIngredients floating, int place, float partialTick) {
        PotGeometry pot = PotGeometry.of(cauldron);
        float time = cauldron.getLevel().getGameTime() - floating.since() + partialTick;
        float out = easeOut(Mth.clamp(time / RISE_TIME, 0, 1)); // also for the past, where the puffs are
        double angle = 2 * Math.PI * place / floating.places() + time * TURN_SPEED;
        double radius = radius(pot, floating.places()) * out;
        double height = Mth.lerp(out, INSIDE, pot.top() + HOVER) + 0.05 * Mth.sin(time * 0.12f + place * 2);
        return new Vec3(0.5 + Math.cos(angle) * radius, height, 0.5 + Math.sin(angle) * radius);
    }

    /** Wide enough for the pot, and for the ingredients not to crowd. */
    private static double radius(PotGeometry pot, int places) {
        return Mth.clamp(Math.max(pot.radius() * 0.7, places * SPACING / (2 * Math.PI)), MIN_RADIUS, MAX_RADIUS);
    }

    private static float easeOut(float t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    // DRAWING

    public static void render(AlchemyCauldronEntity cauldron, FloatingIngredients floating, float partialTick, PoseStack pose,
            MultiBufferSource buffers) {
        Player player = Minecraft.getInstance().player;
        Floating aimed = player == null ? null : aimed(cauldron, player, partialTick);
        BrewFx brew = AlchemyFx.brew(cauldron.getBlockPos());
        int qi = brew == null ? AlchemyFx.QI : brew.qiColor();
        for (Floating item : floating.items()) {
            Vec3 at = position(cauldron, floating, item.place(), partialTick);
            drawCloud(cauldron, floating, item.place(), qi, item == aimed, partialTick, pose, buffers);
            drawItem(cauldron, item, at, item == aimed ? AIMED_SCALE : 1, partialTick, pose, buffers);
        }
        for (Falling fall : floating.falling()) {
            float t = (cauldron.getLevel().getGameTime() - fall.since() + partialTick) / FloatingIngredients.FALL_TIME;
            if (t < 1) {
                Vec3 from = position(cauldron, floating, fall.item().place(), partialTick);
                Vec3 into = new Vec3(0.5, INSIDE, 0.5);
                Vec3 at = new Vec3(Mth.lerp(t, from.x, into.x), Mth.lerp(t * t, from.y, into.y), Mth.lerp(t, from.z, into.z));
                // its cloud lets go of it and melts away
                cushion(from, CLOUD_DROP, CLOUD_SIZE * (1 + 0.7f * t), 0, qi, (1 - t) * (1 - t), fall.item().place() * 8, pose, buffers);
                Aura.draw(Effect.GLOW, pose, buffers, (float) at.x, (float) at.y, (float) at.z, 0.5f, -0.05f, qi, 0.6f * (1 - t), 9);
                drawItem(cauldron, fall.item(), at, 1 - 0.6f * t, partialTick, pose, buffers);
            }
        }
    }

    /** The small cloud of Qi that carries an ingredient, and the puffs it leaves behind. */
    private static void drawCloud(AlchemyCauldronEntity cauldron, FloatingIngredients floating, int place, int qi, boolean aimed,
            float partialTick, PoseStack pose, MultiBufferSource buffers) {
        float time = cauldron.getLevel().getGameTime() - floating.since() + partialTick;
        float shown = Mth.clamp(time / RISE_TIME, 0, 1);
        float scale = aimed ? AIMED_SCALE : 1;
        int newest = Mth.floor(time / PUFF_STEP);
        for (int puff = Math.max(0, newest - PUFFS + 1); puff <= newest; puff++) {       // each stays where it was left, spreads and fades
            float age = time - puff * PUFF_STEP;
            float life = age / (PUFFS * PUFF_STEP);
            cushion(position(cauldron, floating, place, partialTick - age), CLOUD_DROP + 0.04 + 0.12 * life, CLOUD_SIZE * (0.45f + 0.45f * life),
                    -0.12f, qi, 0.7f * shown * Mth.sin(Mth.PI * Mth.sqrt(life)), place * 8 + puff % 6, pose, buffers);
        }
        Vec3 at = position(cauldron, floating, place, partialTick);
        cushion(at, CLOUD_DROP * scale, CLOUD_SIZE * scale, -0.08f, qi, shown, place * 8, pose, buffers);
        // a little of it comes up in front: the ingredient sits in the cloud
        cushion(at, (CLOUD_DROP + 0.07) * scale, CLOUD_SIZE * 0.78f * scale, 0.16f, qi, shown, place * 8 + 7, pose, buffers);
        Aura.draw(Effect.SPARKS, pose, buffers, (float) at.x, (float) at.y, (float) at.z, 0.5f, 0.25f, qi, aimed ? shown : 0.4f * shown, 60 + place);
    }

    private static void cushion(Vec3 at, double drop, float size, float toViewer, int qi, float strength, int seed, PoseStack pose,
            MultiBufferSource buffers) {
        Aura.draw(Effect.CUSHION, pose, buffers, (float) at.x, (float) (at.y - drop), (float) at.z, size, toViewer, qi, strength, seed);
    }

    private static void drawItem(AlchemyCauldronEntity cauldron, Floating item, Vec3 at, float scale, float partialTick,
            PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.scale(ITEM_SCALE * scale, ITEM_SCALE * scale, ITEM_SCALE * scale);
        ItemPileRenderer.renderItem(cauldron.getLevel(), item.stack(), pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
