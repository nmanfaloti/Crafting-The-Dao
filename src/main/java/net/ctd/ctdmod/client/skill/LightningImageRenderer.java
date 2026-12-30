package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.vfx.LateScene;
import net.ctd.ctdmod.skill.effect.LightningImage;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** An image looks like its owner when they left it. It has no name. */
public final class LightningImageRenderer extends EntityRenderer<LightningImage> {
    /** Of a player. */
    private static final float SHADOW = 0.5f;
    /** Its author still stands in it when nearer than this, in blocks: it would hide everything from them. */
    private static final double INSIDE = 0.9;
    /** Ticks a double of ink takes to rise, stays so, and takes to look like its author. */
    private static final float RISES = 6;
    private static final float STAYS = 3;
    private static final float RUNS = 10;
    /** How much its author sees of what tells it from them. */
    private static final float OWN = 0.18f;

    public LightningImageRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = SHADOW;
    }

    @Override
    public void render(LightningImage image, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        if (LikenessKeeper.isOwn(image) && image.position().subtract(entityRenderDispatcher.camera.getPosition()).horizontalDistance() < INSIDE) {
            return;
        }
        Likeness likeness = LikenessKeeper.of(image, partialTick);
        if (likeness == null) {
            return;
        }
        if (!image.isShadow()) {
            likeness.draw(stack.last(), buffers, light);
            return;
        }
        float age = image.tickCount + partialTick - LikenessKeeper.STANDS_UP - 1;
        float rises = Mth.clamp(age / RISES, 0, 1);
        if (rises >= 1) {
            likeness.draw(stack.last(), buffers, light);
        }
        LateScene.add(stack, (pose, any) -> ink(image, likeness, pose, age, rises, partialTick));
    }

    /** It rises as ink, the ink runs down, and comes back where it is struck. Its author alone sees a rim that tells it from them. */
    private static void ink(LightningImage image, Likeness likeness, PoseStack pose, float age, float rises, float partialTick) {
        float struck = image.hurtTime <= 0 ? 0 : Mth.clamp((image.hurtTime - partialTick) / Math.max(1, image.hurtDuration), 0, 1);
        float runs = Mth.clamp((age - RISES - STAYS) / RUNS, 0, 1);
        if (runs < 1) {
            BodyLight.on(likeness, pose, image.getBbHeight(), BodyLight.Skin.INK, rises * (1 - runs), 0, 1);
        } else if (struck > 0) {
            BodyLight.on(likeness, pose, image.getBbHeight(), BodyLight.Skin.INK, 1, 1 - 0.55f * struck, 1);
        } else if (LikenessKeeper.isOwn(image)) {
            BodyLight.on(likeness, pose, image.getBbHeight(), BodyLight.Skin.RIM, 1, 0, OWN);
        }
    }

    /** It has those of its owner. */
    @Override
    public ResourceLocation getTextureLocation(LightningImage image) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
