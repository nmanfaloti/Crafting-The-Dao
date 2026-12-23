package net.ctd.ctdmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.client.alchemy.FusionCircle;
import net.ctd.ctdmod.client.animation.CraftingAnimation;
import net.ctd.ctdmod.client.animation.CraftingAnimations;
import net.ctd.ctdmod.client.render.ItemPileRenderer.PileStyle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.ctd.ctdmod.client.mesh.Meshes;
import com.mojang.math.Axis;
import net.ctd.ctdmod.alchemy.CauldronTier;

/**
 * Renders the content of the alchemy cauldron with {@link ItemPileRenderer}: the inputs as piles
 * at the bottom, the output floating above. While a recipe matches, its animation (see
 * {@link CraftingAnimations}) replaces the input piles. A formed multiblock cauldron also draws
 * the model of its whole structure (see {@link Meshes}).
 */
public class AlchemyCauldronRenderer implements BlockEntityRenderer<AlchemyCauldronEntity> {
    /** Radius of the circle the piles are spread on. */
    public static final double CIRCLE_RADIUS = 0.2;
    private static final double OUTPUT_HEIGHT = 0.8;
    private static final float OUTPUT_SCALE = 0.3f;
    /** Blocks around the core that a formed structure can cover (the dragon cauldron is 5 wide). */
    private static final double STRUCTURE_REACH = 3;
    /** Distance, in blocks, from which the lighter meshes are drawn. */
    private static final double FAR = 14;

    public AlchemyCauldronRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(AlchemyCauldronEntity be, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        renderStructure(be, poseStack, buffers, light, overlay);
        var recipe = be.getCurrentRecipe();
        CraftingAnimation<AlchemyCauldronEntity> animation = recipe == null ? null
                : CraftingAnimations.get(recipe.value().animation(), AlchemyCauldronEntity.class);

        if (be.floatingIngredients() != null) {
            FusionCircle.render(be, be.floatingIngredients(), partialTick, poseStack, buffers); // They left the pot
        } else if (animation != null) {
            animation.render(be, partialTick, poseStack, buffers, light, overlay);
        } else {
            renderInputs(be, CIRCLE_RADIUS, partialTick, poseStack, buffers, light);
        }
        ItemPileRenderer.renderFloating(be.getLevel(), be.getInventory().firstOutput(), OUTPUT_HEIGHT, OUTPUT_SCALE,
                partialTick, poseStack, buffers, light);
    }

    /** The body and lid of a formed structure; meshes stand one block under the core. */
    private static void renderStructure(AlchemyCauldronEntity be, PoseStack poseStack, MultiBufferSource buffers,
            int light, int overlay) {
        if (be.structure() == null || !be.structure().isFormed()) {
            return;
        }
        be.tier().formedModel().ifPresent(formed -> {
            boolean far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                    .distanceToSqr(be.getBlockPos().getCenter()) > FAR * FAR;
            poseStack.pushPose();
            poseStack.translate(0.5, -1, 0.5);
            Meshes.render(formed.body(), far, poseStack, buffers, light, overlay);
            formed.lid().ifPresent(lid -> renderLid(lid, be.isLidClosed(), far, poseStack, buffers, light, overlay));
            poseStack.popPose();
        });
    }

    /**
     * The lid is on the pot while refining and leans against it otherwise, so that the ingredients show.
     * (An animation between both places is planned.)
     */
    private static void renderLid(CauldronTier.Lid lid, boolean closed, boolean far, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        Vec3 place = closed ? lid.closed() : lid.open();
        poseStack.translate(place.x, place.y, place.z);
        if (!closed) {
            poseStack.mulPose(Axis.XP.rotationDegrees(lid.tilt()));
        }
        Meshes.render(lid.mesh(), far, poseStack, buffers, light, overlay);
    }

    @Override
    public AABB getRenderBoundingBox(AlchemyCauldronEntity be) {
        return new AABB(be.getBlockPos()).inflate(STRUCTURE_REACH);
    }

    /** Renders the inputs as piles on a circle of the given radius; used by the animations too. */
    public static void renderInputs(AlchemyCauldronEntity be, double radius, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light) {
        ItemPileRenderer.renderPileCircle(be.getLevel(), be.getInventory().inputList(), radius, PileStyle.DEFAULT,
                partialTick, poseStack, buffers, light);
    }
}
