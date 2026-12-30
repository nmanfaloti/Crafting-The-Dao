package net.ctd.ctdmod.client.garden;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.model.BeeModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Bee;

/** The bee of the game, whose stripes and wings shine like jade. */
public class SpiritBeeRenderer extends BeeRenderer {
    private static final RenderType JADE =
            RenderType.entityTranslucentEmissive(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/entity/spirit_bee_jade.png"));

    public SpiritBeeRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new Jade(this));
    }

    private static class Jade extends EyesLayer<Bee, BeeModel<Bee>> {
        Jade(RenderLayerParent<Bee, BeeModel<Bee>> bee) {
            super(bee);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Bee bee, float walk, float pace, float partialTick, float age, float yaw, float pitch) {
            if (!bee.isInvisible()) {
                super.render(pose, buffers, light, bee, walk, pace, partialTick, age, yaw, pitch);
            }
        }

        @Override
        public RenderType renderType() {
            return JADE;
        }
    }
}
