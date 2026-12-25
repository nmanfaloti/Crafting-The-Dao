package net.ctd.ctdmod.client.combat;

import java.util.Locale;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.TrainingDummy;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A body of straw that moves as the players do. What it has just received is written over it. */
public final class TrainingDummyRenderer extends FighterRenderer<TrainingDummy> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/entity/combat/training_dummy.png");
    /** From how far its name is read, in blocks. */
    private static final double READ = 12;

    public TrainingDummyRenderer(EntityRendererProvider.Context context) {
        super(context, dummy -> TEXTURE);
    }

    @Override
    protected boolean shouldShowName(TrainingDummy dummy) {
        return dummy.lastDamage() > 0 && entityRenderDispatcher.distanceToSqr(dummy) < READ * READ;
    }

    @Override
    protected void renderNameTag(TrainingDummy dummy, Component name, PoseStack stack, MultiBufferSource buffers, int light, float partialTick) {
        Component text = Component.translatable("combat.ctdmod.dummy.damage", String.format(Locale.ROOT, "%.1f", dummy.lastDamage()));
        super.renderNameTag(dummy, text, stack, buffers, light, partialTick);
    }
}
