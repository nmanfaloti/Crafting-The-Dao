package net.ctd.ctdmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.client.alchemy.CrackRenderer;
import net.ctd.ctdmod.client.alchemy.FusionCircle;
import net.ctd.ctdmod.client.alchemy.LidMotion;
import net.ctd.ctdmod.client.alchemy.fx.AlchemyFx;
import net.ctd.ctdmod.client.alchemy.fx.BrewFx;
import net.ctd.ctdmod.client.animation.CraftingAnimation;
import net.ctd.ctdmod.client.animation.CraftingAnimations;
import net.ctd.ctdmod.client.mesh.Heat;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.ctd.ctdmod.client.render.ItemPileRenderer.PileStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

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
    private static final float GLOW_STRENGTH = 1.3f;
    /** Height, from the ground, where the glow of the hot metal ends. */
    private static final float GLOW_HEIGHT = 2.3f;

    public AlchemyCauldronRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(AlchemyCauldronEntity be, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        renderStructure(be, partialTick, poseStack, buffers, light, overlay);
        renderHotBlock(be, partialTick, poseStack, buffers);
        CrackRenderer.render(be, partialTick, poseStack, buffers);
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
        if (!AlchemyFx.showsPill(be.getBlockPos())) {
            ItemPileRenderer.renderFloating(be.getLevel(), be.getInventory().firstOutput(), OUTPUT_HEIGHT, OUTPUT_SCALE,
                    partialTick, poseStack, buffers, light);
        }
    }

    /** The body and lid of a formed structure, glowing and rattling while it refines; meshes stand one block under the core. */
    private static void renderStructure(AlchemyCauldronEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int light, int overlay) {
        if (be.structure() == null || !be.structure().isFormed()) {
            return;
        }
        be.tier().formedModel().ifPresent(formed -> {
            boolean far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                    .distanceToSqr(be.getBlockPos().getCenter()) > FAR * FAR;
            BrewFx brew = AlchemyFx.brew(be.getBlockPos());
            float heat = brew == null ? 0 : brew.heat(partialTick);
            float rattle = brew == null ? 0 : brew.rattle();
            double beat = ItemPileRenderer.time(be.getLevel(), partialTick) * 3.1;

            poseStack.pushPose();
            poseStack.translate(0.5 + rattle * 0.4 * Math.sin(beat), -1, 0.5 + rattle * 0.4 * Math.cos(beat * 1.2));
            Meshes.renderKept(formed.body(), far, new Heat(BrewFx.heatColor(heat), heat * GLOW_STRENGTH, GLOW_HEIGHT), poseStack, buffers,
                    light, overlay);
            formed.lid().filter(lid -> !AlchemyFx.isLidFlying(be.getBlockPos())).ifPresent(lid -> {
                LidMotion.place(be, lid, rattle, partialTick, poseStack);
                Meshes.renderKept(lid.mesh(), far, Heat.NONE, poseStack, buffers, light, overlay);
            });
            poseStack.popPose();
        });
    }

    /** A cauldron that is a single block is drawn with the terrain: only its glow is added here. */
    private static void renderHotBlock(AlchemyCauldronEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        BrewFx brew = be.structure() == null ? AlchemyFx.brew(be.getBlockPos()) : null;
        if (brew == null) {
            return;
        }
        float heat = brew.heat(partialTick) * GLOW_STRENGTH;
        int color = BrewFx.heatColor(brew.heat(partialTick));
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        RenderType glow = RenderType.eyes(InventoryMenu.BLOCK_ATLAS);
        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.scale(1.004f, 1.004f, 1.004f); // just over the block itself
        poseStack.translate(-0.5, -0.5, -0.5);
        blocks.getModelRenderer().renderModel(poseStack.last(), buffers.getBuffer(glow), be.getBlockState(),
                blocks.getBlockModel(be.getBlockState()), heat * (color >> 16 & 0xFF) / 255, heat * (color >> 8 & 0xFF) / 255,
                heat * (color & 0xFF) / 255, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        poseStack.popPose();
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
