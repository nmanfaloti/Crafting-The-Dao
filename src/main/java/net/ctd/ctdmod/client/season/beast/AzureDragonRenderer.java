package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.ctd.ctdmod.season.beast.AzureDragon;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Azure Dragon. It is never quite in the dark: a little of the light is its own. */
public class AzureDragonRenderer extends EntityRenderer<AzureDragon> {
    private static final int OWN_LIGHT = 9;
    private static final float OPENS = 6;
    /** Blocks for each tick. */
    private static final float FAST = 0.7f;

    /** How far its jaws are open, when it was last seen, how far its waves went, and how fast it goes. */
    private final Map<AzureDragon, float[]> states = new WeakHashMap<>();

    public AzureDragonRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private float[] state(AzureDragon dragon, float now) {
        float[] state = states.computeIfAbsent(dragon, first -> new float[] {0, now, 0, 0});
        float passed = Mth.clamp(now - state[1], 0, 4);
        float far = (float) dragon.position().distanceTo(new Vec3(dragon.xo, dragon.yo, dragon.zo));
        state[0] = Mth.approach(state[0], dragon.isRoaring() ? 1 : 0, passed / OPENS);
        state[1] = now;
        state[3] += (Math.min(1, far / FAST) - state[3]) * (1 - (float) Math.pow(0.9, passed));
        state[2] += passed * Mth.lerp(state[3], 0.07f, 0.19f);
        return state;
    }

    @Override
    public void render(AzureDragon dragon, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 origin = dragon.getPosition(partialTick);
        List<Vec3> body = dragon.body(partialTick).stream().map(link -> link.subtract(origin)).toList();
        float now = dragon.tickCount + partialTick;
        float[] state = state(dragon, now);
        int lit = LightTexture.pack(Math.max(OWN_LIGHT, LightTexture.block(light)), LightTexture.sky(light));
        new DragonPainter(pose, buffers, lit, LivingEntityRenderer.getOverlayCoords(dragon, 0))
                .dragon(dragon.head(partialTick).subtract(origin), dragon.getViewVector(partialTick), body, state[0], now, state[2], state[3],
                        entityRenderDispatcher.camera.getPosition().subtract(origin));
        super.render(dragon, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(AzureDragon dragon) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
