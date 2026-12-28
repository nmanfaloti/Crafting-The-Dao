package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Paupières closes, en méditation et pendant une transition. Première des couches du joueur : tracées après un verre porté
 * devant les yeux, comme celui du Lorgnon, elles seraient cachées par lui et l'œil se verrait ouvert à travers.
 */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CouchePaupieres extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private CouchePaupieres(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @SubscribeEvent
    public static void ajouter(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model forme : event.getSkins()) {
            if (event.getSkin(forme) instanceof PlayerRenderer rendu) {
                rendu.layers.addFirst(new CouchePaupieres(rendu));
            }
        }
    }

    @Override
    public void render(PoseStack pile, MultiBufferSource source, int lumiere, AbstractClientPlayer joueur, float limbSwing,
                       float limbSwingAmount, float partiel, float age, float lacetTete, float tangageTete) {
        float fermeture = Math.max(PoseMeditation.paupieres(MeditationClient.assise(joueur)), PerceeClient.paupieres(joueur));
        if (fermeture <= 0 || joueur.isInvisible()) {
            return;
        }
        ResourceLocation texture = joueur.getSkin().texture();
        Corps.paupieres(getParentModel().head, Yeux.de(texture), pile.last(), source.getBuffer(RenderType.entityCutoutNoCull(texture)),
            lumiere, LivingEntityRenderer.getOverlayCoords(joueur, 0), fermeture);
    }
}
