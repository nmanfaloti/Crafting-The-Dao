package net.ctd.ctdmod.client.alchemy;

import java.util.Optional;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.FusionOrder.Floating;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.blockentity.alchemy.FloatingIngredients;
import net.ctd.ctdmod.blockentity.alchemy.FloatingIngredients.Falling;
import net.ctd.ctdmod.client.render.ItemPileRenderer;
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
    private static final double HOVER = 0.35;
    private static final double CLAY_TOP = 0.875;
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
        float time = cauldron.getLevel().getGameTime() - floating.since() + partialTick;
        float out = easeOut(Mth.clamp(time / RISE_TIME, 0, 1));
        double angle = 2 * Math.PI * place / floating.places() + time * TURN_SPEED;
        double radius = radius(cauldron, floating.places()) * out;
        double height = Mth.lerp(out, INSIDE, top(cauldron) + HOVER) + 0.05 * Mth.sin(time * 0.12f + place * 2);
        return new Vec3(0.5 + Math.cos(angle) * radius, height, 0.5 + Math.sin(angle) * radius);
    }

    /** Top of the whole pot, handles included: the ingredients must turn clear of it. */
    private static double top(AlchemyCauldronEntity cauldron) {
        return cauldron.tier().collision().body().stream().mapToDouble(box -> box.maxY).max().orElse(CLAY_TOP);
    }

    /** Wide enough for the pot, and for the ingredients not to crowd. */
    private static double radius(AlchemyCauldronEntity cauldron, int places) {
        double half = cauldron.tier().collision().body().stream().mapToDouble(box -> box.maxZ - 0.5).max().orElse(0);
        return Mth.clamp(Math.max(half * 0.7, places * SPACING / (2 * Math.PI)), MIN_RADIUS, MAX_RADIUS);
    }

    private static float easeOut(float t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    // DRAWING

    public static void render(AlchemyCauldronEntity cauldron, FloatingIngredients floating, float partialTick, PoseStack pose,
            MultiBufferSource buffers) {
        Player player = Minecraft.getInstance().player;
        Floating aimed = player == null ? null : aimed(cauldron, player, partialTick);
        for (Floating item : floating.items()) {
            Vec3 at = position(cauldron, floating, item.place(), partialTick);
            drawItem(cauldron, item, at, item == aimed ? AIMED_SCALE : 1, partialTick, pose, buffers);
        }
        for (Falling fall : floating.falling()) {
            float t = (cauldron.getLevel().getGameTime() - fall.since() + partialTick) / FloatingIngredients.FALL_TIME;
            if (t < 1) {
                Vec3 from = position(cauldron, floating, fall.item().place(), partialTick);
                Vec3 into = new Vec3(0.5, INSIDE, 0.5);
                Vec3 at = new Vec3(Mth.lerp(t, from.x, into.x), Mth.lerp(t * t, from.y, into.y), Mth.lerp(t, from.z, into.z));
                drawItem(cauldron, fall.item(), at, 1 - 0.6f * t, partialTick, pose, buffers);
            }
        }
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
