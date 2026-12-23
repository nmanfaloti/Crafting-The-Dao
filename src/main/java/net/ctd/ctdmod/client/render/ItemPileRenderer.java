package net.ctd.ctdmod.client.render;

import java.util.List;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Draws item stacks inside work blocks, in the style of Create's basin, for any block entity
 * renderer of the mod:
 * <ul>
 * <li>{@link #renderPileCircle}: stacks lying flat as small piles (more copies for bigger
 * stacks), spread on a slowly turning circle;</li>
 * <li>{@link #renderFloating}: a stack floating and turning, e.g. a result above the block.</li>
 * </ul>
 * Positions are in block space (0 to 1), relative to the pose stack of the block entity renderer.
 */
public final class ItemPileRenderer {
    /** Look of the piles. */
    public record PileStyle(double floorHeight, double layerHeight, double spread, float scale) {
        public static final PileStyle DEFAULT = new PileStyle(0.28, 0.03, 0.1, 0.3f);
    }

    /** Rotation speed, in degrees per tick. */
    private static final float ROTATION_SPEED = 1.5f;

    private ItemPileRenderer() {
    }

    /** Game time in ticks, including the partial tick. */
    public static float time(@Nullable Level level, float partialTick) {
        long time = level != null ? level.getGameTime() : 0;
        return (time % 24000L) + partialTick;
    }

    /** Rotation angle based on game time, so that the speed does not depend on the frame rate. */
    public static float rotation(@Nullable Level level, float partialTick) {
        long time = level != null ? level.getGameTime() : 0;
        long period = (long) (360f / ROTATION_SPEED); // ticks per full turn, keeps the angle continuous
        return ((time % period) + partialTick) * ROTATION_SPEED;
    }

    /** Number of item models drawn for a stack: 1 for a single item, up to 5 for a big stack. */
    public static int copiesFor(int count) {
        if (count > 48) {
            return 5;
        }
        if (count > 32) {
            return 4;
        }
        if (count > 16) {
            return 3;
        }
        return count > 1 ? 2 : 1;
    }

    /**
     * Renders the stacks as piles spread on a circle of the given radius around the centre of the
     * block (a single stack lies in the centre). Empty stacks are skipped but keep their place.
     * Animations shrink the radius to gather the piles.
     */
    public static void renderPileCircle(@Nullable Level level, List<ItemStack> stacks, double radius, PileStyle style,
            float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        int count = 0;
        for (int i = 0; i < stacks.size(); i++) {
            if (!stacks.get(i).isEmpty()) {
                count = i + 1;
            }
        }
        if (count == 0) {
            return;
        }
        float time = time(level, partialTick);
        // The whole circle turns slowly, like a stirred brew
        double circleAngle = rotation(level, partialTick) * Mth.DEG_TO_RAD * 0.25;

        for (int i = 0; i < count; i++) {
            ItemStack stack = stacks.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            double x = 0;
            double z = 0;
            if (count > 1) {
                double angle = (2 * Math.PI / count) * i + circleAngle;
                x = Math.cos(angle) * radius;
                z = Math.sin(angle) * radius;
            }
            renderPile(level, stack, 0.5 + x, 0.5 + z, i, time, style, poseStack, buffers, light);
        }
    }

    /** Renders one stack as a small pile of flat items, bobbing gently. */
    public static void renderPile(@Nullable Level level, ItemStack stack, double x, double z, int seed, float time,
            PileStyle style, PoseStack poseStack, MultiBufferSource buffers, int light) {
        // Same seed for a given slot and item, so the pile keeps its shape from frame to frame
        RandomSource random = RandomSource.create(31L * seed + BuiltInRegistries.ITEM.getId(stack.getItem()));
        int copies = copiesFor(stack.getCount());
        double bob = Mth.sin((time + seed * 13) / 12f) * 0.012;

        for (int copy = 0; copy < copies; copy++) {
            double dx = copy == 0 ? 0 : (random.nextDouble() - 0.5) * style.spread();
            double dz = copy == 0 ? 0 : (random.nextDouble() - 0.5) * style.spread();
            float yaw = random.nextFloat() * 360f;

            poseStack.pushPose();
            poseStack.translate(x + dx, style.floorHeight() + copy * style.layerHeight() + bob, z + dz);
            poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(90)); // lie flat
            poseStack.scale(style.scale(), style.scale(), style.scale());
            renderItem(level, stack, poseStack, buffers, light);
            poseStack.popPose();
        }
    }

    /** Renders a stack floating and turning at the given height, with one model per few items. */
    public static void renderFloating(@Nullable Level level, ItemStack stack, double height, float scale,
            float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        if (stack.isEmpty()) {
            return;
        }
        float rotation = rotation(level, partialTick);
        float bob = Mth.sin(rotation * Mth.DEG_TO_RAD * 2) * 0.03f;
        int copies = copiesFor(stack.getCount());

        for (int copy = 0; copy < copies; copy++) {
            // Extra copies sit slightly around the first one, as in a dropped item stack
            double angle = copy * 2.4; // golden angle, spreads the copies evenly
            double offset = copy == 0 ? 0 : 0.06;
            poseStack.pushPose();
            poseStack.translate(0.5, height + bob, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(-rotation));
            poseStack.translate(Math.cos(angle) * offset, copy * 0.02, Math.sin(angle) * offset);
            poseStack.scale(scale, scale, scale);
            renderItem(level, stack, poseStack, buffers, light);
            poseStack.popPose();
        }
    }

    public static void renderItem(@Nullable Level level, ItemStack stack, PoseStack poseStack, MultiBufferSource buffers,
            int light) {
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light,
                OverlayTexture.NO_OVERLAY, poseStack, buffers, level, 0);
    }
}
