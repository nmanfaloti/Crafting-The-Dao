package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.ctd.ctdmod.season.beast.DivineBeast;
import net.ctd.ctdmod.season.beast.VermilionBird;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The Vermilion Bird. How it beats its wings comes from how it moves; it lights itself. */
public class VermilionBirdRenderer extends EntityRenderer<VermilionBird> {
    private static final float WAKES = 120;

    /** What is kept from one image to the next. */
    private static final class Manner {
        private float seen = Float.NaN;
        private float beat;
        private float roll;
        private float upright;
        private float folded;
        private float bowed;
        private float force = 12;
        private Vec3[] tips = {};
    }

    private static final Map<VermilionBird, Manner> MANNERS = new WeakHashMap<>();

    public VermilionBirdRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** Where the ends of its wings and of its tail were last drawn; nothing if it was not. */
    static Vec3[] tips(VermilionBird bird) {
        Manner manner = MANNERS.get(bird);
        return manner == null || bird.isEgg() ? new Vec3[0] : manner.tips;
    }

    private static Manner manner(VermilionBird bird, float now) {
        Manner manner = MANNERS.computeIfAbsent(bird, first -> new Manner());
        float passed = Float.isNaN(manner.seen) ? 0 : Mth.clamp(now - manner.seen, 0, 4);
        manner.seen = now;
        Vec3 moved = bird.position().subtract(bird.xo, bird.yo, bird.zo);
        boolean isDiving = bird.isRoaring();
        float still = isDiving ? 0 : 1 - Mth.clamp((float) moved.length() / 0.35f, 0, 1);
        float eases = 1 - (float) Math.pow(0.9, passed);
        manner.upright += (still - manner.upright) * eases;
        manner.folded += ((isDiving ? 0.85f : 0) - manner.folded) * eases * 1.5f;
        boolean isBowing = still > 0.3f && bird.mode() != DivineBeast.Mode.FIGHTS;
        manner.bowed += ((isBowing ? 1 : 0) - manner.bowed) * eases * 0.7f;
        manner.roll += (Mth.clamp(Mth.wrapDegrees(bird.getYRot() - bird.yRotO) * 9, -42, 42) - manner.roll) * eases;
        // now and then it only glides
        float glides = Mth.clamp(1.4f * Mth.sin(now * 0.035f) + 0.6f, 0, 1);
        float wanted = Mth.lerp(manner.upright, 9 + 27 * glides + (float) Mth.clamp(moved.y * 40, 0, 12), 40 - 14 * manner.bowed);
        manner.force += (wanted - manner.force) * eases * 0.6f;
        manner.beat += passed * Mth.lerp(manner.upright, 0.26f, 0.34f);
        return manner;
    }

    @Override
    public void render(VermilionBird bird, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float now = bird.tickCount + partialTick;
        BirdPainter painter = new BirdPainter(pose, buffers, LightTexture.FULL_BRIGHT, LivingEntityRenderer.getOverlayCoords(bird, 0));
        if (bird.isEgg()) {
            painter.egg(BirdArtEffect.wakes(bird, WAKES, partialTick), now, bird.getId() * 77 % 360);
        } else {
            Manner manner = manner(bird, now);
            Vec3 middle = bird.head(partialTick).subtract(bird.getPosition(partialTick));
            Vec3 eye = entityRenderDispatcher.camera.getPosition();
            pose.pushPose();
            pose.translate(middle.x, middle.y, middle.z);
            Vector3f[] tips = painter.bird(new BirdPainter.Flight(bird.getViewYRot(partialTick), bird.getViewXRot(partialTick), manner.roll, manner.upright, manner.bowed, manner.folded,
                    manner.beat, manner.force), now);
            pose.popPose();
            manner.tips = new Vec3[tips.length];
            for (int i = 0; i < tips.length; i++) {
                manner.tips[i] = new Vec3(tips[i]).add(eye);
            }
        }
        super.render(bird, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(VermilionBird bird) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
