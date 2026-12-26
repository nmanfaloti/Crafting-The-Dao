package net.ctd.ctdmod.client.skill;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.combat.anim.CombatBodyLayer;
import net.ctd.ctdmod.client.forge.weapon.WeaponHold;
import net.ctd.ctdmod.skill.effect.FlyingSword;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The weapon itself, as in the hand of its owner. Those of Qi are only light: see {@code SwordWake}. */
public final class FlyingSwordRenderer extends EntityRenderer<FlyingSword> {
    public FlyingSwordRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FlyingSword sword, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        ItemStack item = sword.item();
        Minecraft minecraft = Minecraft.getInstance();
        if (item.isEmpty() || sword.isOfQi() || minecraft.player == null) {
            return;
        }
        LivingEntity holder = sword.level().getEntity(sword.owner()) instanceof LivingEntity body ? body : minecraft.player;
        boolean worn = WeaponHold.isWorn(item);
        for (FlightPose.Piece piece : FlightPose.pieces(sword, partialTick)) {
            boolean left = worn && piece.left();
            stack.pushPose();
            stack.mulPose(piece.held());
            stack.mulPose(worn ? fromGlove(left) : CombatBodyLayer.fromFist(holder, item));
            minecraft.getItemRenderer().renderStatic(holder, item, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left,
                    stack, buffers, sword.level(), light, OverlayTexture.NO_OVERLAY, 0);
            stack.popPose();
        }
    }

    /** From where the game draws what a hand wears to the glove itself, its fingers along y and its back along z. */
    private static Matrix4f fromGlove(boolean left) {
        return new Matrix4f().translation(0, -0.125f, 0.14f).rotateX(-Mth.HALF_PI).rotateY(left ? -Mth.HALF_PI : Mth.HALF_PI).invert();
    }

    /** It has those of the item. */
    @Override
    public ResourceLocation getTextureLocation(FlyingSword sword) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
