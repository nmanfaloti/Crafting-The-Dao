package net.ctd.ctdmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.block.decor.DecorBlock;
import net.ctd.ctdmod.block.decor.SwordRackEntity;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** Lays the weapons in the cradles of a sword rack, the handle to the left. The stand itself is baked in the chunk. */
public class SwordRackRenderer implements BlockEntityRenderer<SwordRackEntity> {
    /** Middle of the weapon on the lower tier, in blocks from the middle of the bottom of the rack. */
    private static final float LOW = 6.6f / 16;
    private static final float TIER = 6 / 16f;
    private static final float FORWARD = 2.5f / 16;
    /** Every item is drawn along the diagonal of its picture. */
    private static final float DIAGONAL = -45;
    /** The forged weapons lie on the ground at 0.6: here they have the size they have in the hand. */
    private static final float FORGED = 1.2f / 0.6f;
    private static final float DRAWN = 0.85f;

    public SwordRackRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SwordRackEntity rack, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        for (int tier = 0; tier < SwordRackEntity.TIERS; tier++) {
            ItemStack weapon = rack.get(tier);
            if (weapon.isEmpty()) {
                continue;
            }
            boolean forged = weapon.getItem() instanceof SpiritWeaponItem;
            float size = forged ? FORGED : DRAWN;
            pose.pushPose();
            pose.translate(0.5f, LOW + tier * TIER, 0.5f);
            pose.mulPose(Axis.YP.rotationDegrees(-rack.getBlockState().getValue(DecorBlock.FACING).toYRot()));
            pose.translate(0, 0, FORWARD);
            pose.mulPose(Axis.ZP.rotationDegrees(DIAGONAL));
            pose.scale(size, size, size);
            Minecraft.getInstance().getItemRenderer().renderStatic(weapon, forged ? ItemDisplayContext.GROUND : ItemDisplayContext.NONE,
                    light, OverlayTexture.NO_OVERLAY, pose, buffers, rack.getLevel(), 0);
            pose.popPose();
        }
    }

    /** Long blades stick out of the block. */
    @Override
    public AABB getRenderBoundingBox(SwordRackEntity rack) {
        return new AABB(rack.getBlockPos()).inflate(1);
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
