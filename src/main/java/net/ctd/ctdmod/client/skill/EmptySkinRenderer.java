package net.ctd.ctdmod.client.skill;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.skill.effect.EmptySkin;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The skin has the shape of whoever left it, as they were then. Two shreds hang from its open back. */
public final class EmptySkinRenderer extends EntityRenderer<EmptySkin> {
    private static final int PALE = 0xE4D7B8;
    private static final int DRY = 0xA88F6B;
    private static final int BENDS = 6;
    /** Of the shreds, in blocks: where they hold, to the right, up and ahead, then how wide and how long. */
    private static final float[][] SHREDS = {{0.13f, 1.22f, -0.13f, 0.11f, 0.30f}, {-0.10f, 1.66f, -0.20f, 0.09f, 0.24f}};

    public EmptySkinRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EmptySkin skin, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        Likeness likeness = LikenessKeeper.last(skin.getId());
        if (likeness == null) {
            return;
        }
        float bright = Math.max(LightTexture.getBrightness(skin.level().dimensionType(), LightTexture.block(light)),
                LightTexture.getBrightness(skin.level().dimensionType(), LightTexture.sky(light)) * (1 - skin.level().getSkyDarken() / 15f));
        float dust = skin.dust(partialTick);
        EmptySkinPaint.draw(likeness, stack, buffers, skin.yBodyRot, dust, Mth.clamp(0.12f + 0.95f * bright, 0, 1));
        if (dust <= 0) {
            stack.pushPose();
            stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-skin.yBodyRot));
            Veil veil = new Veil(stack, buffers);
            for (float[] shred : SHREDS) {
                shred(veil, shred, skin.tickCount + partialTick, bright);
            }
            stack.popPose();
        }
    }

    /** It curls out, then falls. */
    private static void shred(Veil veil, float[] shred, float now, float bright) {
        Vector3f left = null;
        Vector3f right = null;
        int paint = 0;
        for (int i = 0; i <= BENDS; i++) {
            float along = (float) i / BENDS;
            float half = shred[3] / 2 * (1 - 0.8f * along);
            Vector3f middle = new Vector3f(shred[0] + Math.signum(shred[0]) * 0.07f * along, shred[1] - shred[4] * along * along,
                    shred[2] - 0.09f * Mth.sin(2.1f * along) - 0.012f * along * Mth.sin(now * 0.12f));
            Vector3f nextLeft = new Vector3f(middle).add(0, half, 0);
            Vector3f nextRight = new Vector3f(middle).add(half * 0.6f, -half, 0);
            int nextPaint = Veil.paint(dim(Veil.mix(PALE, DRY, 0.7f * along), bright), 0.95f);
            if (left != null) {
                veil.quad(left, paint, right, paint, nextRight, nextPaint, nextLeft, nextPaint);
            }
            left = nextLeft;
            right = nextRight;
            paint = nextPaint;
        }
    }

    private static int dim(int rgb, float bright) {
        return Veil.mix(0, rgb, 0.12f + 0.95f * bright);
    }

    /** It has that of whoever left it. */
    @Override
    public ResourceLocation getTextureLocation(EmptySkin skin) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
