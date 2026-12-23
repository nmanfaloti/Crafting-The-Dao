package net.ctd.ctdmod.blockentity.entity.alchemy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.client.animation.CraftingAnimation;
import net.ctd.ctdmod.client.animation.CraftingAnimations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Client only. Renders the content of the cauldron:
 * <ul>
 * <li>each input stack lies flat at the bottom of the cauldron as a small pile, with more copies
 * the bigger the stack, the piles being spread on a circle;</li>
 * <li>the output floats above the cauldron.</li>
 * </ul>
 * While crafting, the recipe's animation (see {@link CraftingAnimations}) replaces the input piles.
 */
public class AlchemyCauldronRenderer implements BlockEntityRenderer<AlchemyCauldronEntity> {
    /** Radius of the circle the piles are spread on. */
    public static final double CIRCLE_RADIUS = 0.2;
    /** Height of the bottom of the piles, just above the cauldron floor. */
    private static final double FLOOR_HEIGHT = 0.28;
    /** Height step between two copies of a pile. */
    private static final double LAYER_HEIGHT = 0.03;
    /** Random horizontal spread of the copies of a pile. */
    private static final double PILE_SPREAD = 0.1;
    private static final float PILE_SCALE = 0.3f;
    private static final float OUTPUT_SCALE = 0.3f;
    /** Rotation speed, in degrees per tick. */
    private static final float ROTATION_SPEED = 1.5f;

    public AlchemyCauldronRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(AlchemyCauldronEntity be, float partialTick, PoseStack poseStack,
            MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        var recipe = be.getCurrentRecipe();
        CraftingAnimation<AlchemyCauldronEntity> animation = recipe == null ? null
                : CraftingAnimations.get(recipe.value().animation(), AlchemyCauldronEntity.class);

        if (animation != null) {
            animation.render(be, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
        } else {
            renderItemCircle(be, CIRCLE_RADIUS, partialTick, poseStack, bufferSource, packedLight);
        }
        renderOutput(be, partialTick, poseStack, bufferSource, packedLight);
    }

    /** Game time in ticks, including the partial tick. */
    private static float time(AlchemyCauldronEntity be, float partialTick) {
        long time = be.getLevel() != null ? be.getLevel().getGameTime() : 0;
        return (time % 24000L) + partialTick;
    }

    /** Rotation angle based on game time, so that the speed does not depend on the frame rate. */
    public static float rotation(AlchemyCauldronEntity be, float partialTick) {
        long time = be.getLevel() != null ? be.getLevel().getGameTime() : 0;
        long period = (long) (360f / ROTATION_SPEED); // ticks per full turn, keeps the angle continuous
        return ((time % period) + partialTick) * ROTATION_SPEED;
    }

    /**
     * Number of item models drawn for a stack: 1 for a single item, up to 5 for a big stack.
     */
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
     * Renders the input stacks as piles at the bottom of the cauldron, spread on a circle of the
     * given radius (a single stack lies in the centre). Animations shrink the radius to gather them.
     */
    public static void renderItemCircle(AlchemyCauldronEntity be, double radius, float partialTick,
            PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        int last = be.getLastNonEmptySlot();
        if (last < 0) {
            return;
        }
        int slots = last + 1;
        float time = time(be, partialTick);
        // The whole circle turns slowly, like a stirred brew
        double circleAngle = rotation(be, partialTick) * Mth.DEG_TO_RAD * 0.25;

        for (int i = 0; i < slots; i++) {
            ItemStack stack = be.inventory.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            double x = 0;
            double z = 0;
            if (slots > 1) {
                double angle = (2 * Math.PI / slots) * i + circleAngle;
                x = Math.cos(angle) * radius;
                z = Math.sin(angle) * radius;
            }
            renderPile(be, stack, 0.5 + x, 0.5 + z, i, time, poseStack, bufferSource, packedLight);
        }
    }

    /** Renders one stack as a small pile of flat items, bobbing gently. */
    private static void renderPile(AlchemyCauldronEntity be, ItemStack stack, double x, double z, int slot,
            float time, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        // Same seed for a given slot and item, so the pile keeps its shape from frame to frame
        RandomSource random = RandomSource.create(31L * slot + BuiltInRegistries.ITEM.getId(stack.getItem()));
        int copies = copiesFor(stack.getCount());
        double bob = Mth.sin((time + slot * 13) / 12f) * 0.012;

        for (int copy = 0; copy < copies; copy++) {
            double dx = copy == 0 ? 0 : (random.nextDouble() - 0.5) * PILE_SPREAD;
            double dz = copy == 0 ? 0 : (random.nextDouble() - 0.5) * PILE_SPREAD;
            float yaw = random.nextFloat() * 360f;

            poseStack.pushPose();
            poseStack.translate(x + dx, FLOOR_HEIGHT + copy * LAYER_HEIGHT + bob, z + dz);
            poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(90)); // lie flat
            poseStack.scale(PILE_SCALE, PILE_SCALE, PILE_SCALE);
            renderItem(be, stack, poseStack, bufferSource, packedLight);
            poseStack.popPose();
        }
    }

    /** Renders the output floating and turning above the cauldron, with one model per few items. */
    private static void renderOutput(AlchemyCauldronEntity be, float partialTick, PoseStack poseStack,
            MultiBufferSource bufferSource, int packedLight) {
        ItemStack stack = be.getOutput();
        if (stack.isEmpty()) {
            return;
        }
        float rotation = rotation(be, partialTick);
        float bob = Mth.sin(rotation * Mth.DEG_TO_RAD * 2) * 0.03f;
        int copies = copiesFor(stack.getCount());

        for (int copy = 0; copy < copies; copy++) {
            // Extra copies sit slightly behind and around the first one, as in a dropped item stack
            double angle = copy * 2.4; // golden angle, spreads the copies evenly
            double offset = copy == 0 ? 0 : 0.06;
            poseStack.pushPose();
            poseStack.translate(0.5, 0.8 + bob, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(-rotation));
            poseStack.translate(Math.cos(angle) * offset, copy * 0.02, Math.sin(angle) * offset);
            poseStack.scale(OUTPUT_SCALE, OUTPUT_SCALE, OUTPUT_SCALE);
            renderItem(be, stack, poseStack, bufferSource, packedLight);
            poseStack.popPose();
        }
    }

    private static void renderItem(AlchemyCauldronEntity be, ItemStack stack, PoseStack poseStack,
            MultiBufferSource bufferSource, int packedLight) {
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, packedLight,
                OverlayTexture.NO_OVERLAY, poseStack, bufferSource, be.getLevel(), 0);
    }
}
