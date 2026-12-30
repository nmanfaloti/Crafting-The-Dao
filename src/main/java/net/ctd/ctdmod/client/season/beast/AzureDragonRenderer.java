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

    /** How far its jaws are open, and when they were last seen. */
    private final Map<AzureDragon, float[]> jaws = new WeakHashMap<>();

    public AzureDragonRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private float open(AzureDragon dragon, float now) {
        float[] state = jaws.computeIfAbsent(dragon, first -> new float[] {0, now});
        state[0] = Mth.approach(state[0], dragon.isRoaring() ? 1 : 0, Math.max(0, now - state[1]) / OPENS);
        state[1] = now;
        return state[0];
    }

    @Override
    public void render(AzureDragon dragon, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 origin = dragon.getPosition(partialTick);
        List<Vec3> body = dragon.body(partialTick).stream().map(link -> link.subtract(origin)).toList();
        float now = dragon.tickCount + partialTick;
        int lit = LightTexture.pack(Math.max(OWN_LIGHT, LightTexture.block(light)), LightTexture.sky(light));
        new DragonPainter(pose, buffers, lit, LivingEntityRenderer.getOverlayCoords(dragon, 0))
                .dragon(dragon.head(partialTick).subtract(origin), dragon.getViewVector(partialTick), body, open(dragon, now), now,
                        entityRenderDispatcher.camera.getPosition().subtract(origin));
        super.render(dragon, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(AzureDragon dragon) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
