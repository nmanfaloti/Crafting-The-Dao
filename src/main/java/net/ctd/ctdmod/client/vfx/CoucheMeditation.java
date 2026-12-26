package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.sect.OutfitClient;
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
import net.minecraft.world.entity.player.PlayerModelPart;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Ce que le modèle du joueur n'a pas : des bras et des jambes pliés, et des paupières closes. */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CoucheMeditation extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private final JambesPliees peau = JambesPliees.peau();
    private final JambesPliees pantalon = JambesPliees.pantalon();

    private final BrasPlies bras;
    private final BrasPlies manches;

    private CoucheMeditation(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, boolean fin) {
        super(parent);
        bras = BrasPlies.peau(fin);
        manches = BrasPlies.manches(fin);
    }

    @SubscribeEvent
    public static void ajouter(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model forme : event.getSkins()) {
            if (event.getSkin(forme) instanceof PlayerRenderer rendu) {
                rendu.addLayer(new CoucheMeditation(rendu, forme == PlayerSkin.Model.SLIM));
            }
        }
    }

    @Override
    public void render(PoseStack pile, MultiBufferSource source, int lumiere, AbstractClientPlayer joueur, float limbSwing,
                       float limbSwingAmount, float partiel, float age, float lacetTete, float tangageTete) {
        float assise = MeditationClient.assise(joueur);
        if (assise <= 0) {
            return;
        }
        PlayerModel<AbstractClientPlayer> modele = getParentModel();
        // Le modèle sert à tous les joueurs, et Minecraft ne remet pas les échelles à zéro.
        modele.body.zScale = 1;
        modele.jacket.zScale = 1;
        if (joueur.isInvisible()) {
            return;
        }
        ResourceLocation texture = joueur.getSkin().texture();
        int superposition = LivingEntityRenderer.getOverlayCoords(joueur, 0);
        VertexConsumer tampon = source.getBuffer(RenderType.entityTranslucent(texture));
        peau.placer(modele, assise).renderToBuffer(pile, tampon, lumiere, superposition, -1);
        bras.placer(modele, assise).renderToBuffer(pile, tampon, lumiere, superposition, -1);
        manches.montrer(OutfitClient.shows(joueur, PlayerModelPart.RIGHT_SLEEVE), OutfitClient.shows(joueur, PlayerModelPart.LEFT_SLEEVE));
        manches.placer(modele, assise).renderToBuffer(pile, tampon, lumiere, superposition, -1);
        pantalon.montrer(OutfitClient.shows(joueur, PlayerModelPart.RIGHT_PANTS_LEG), OutfitClient.shows(joueur, PlayerModelPart.LEFT_PANTS_LEG));
        pantalon.placer(modele, assise).renderToBuffer(pile, tampon, lumiere, superposition, -1);

        Corps.paupieres(modele.head, Yeux.de(texture), pile.last(), source.getBuffer(RenderType.entityCutoutNoCull(texture)), lumiere, superposition,
            PoseMeditation.paupieres(assise));
    }
}
