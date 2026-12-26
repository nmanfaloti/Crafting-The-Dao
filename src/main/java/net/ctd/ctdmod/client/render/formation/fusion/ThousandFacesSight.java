package net.ctd.ctdmod.client.render.formation.fusion;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.ctd.ctdmod.formation.fusion.ThousandFacesPower;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * What a {@link ThousandFacesPower} changes in the others: a player it fools sees them all as the same shape, and the
 * confused monsters have a sign over their head.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class ThousandFacesSight {
    private static final RenderType AURA = SceneCanvas.glow("faces_aura");
    private static final RenderType BEWILDERED = SceneCanvas.glow("faces_bewilder");
    private static final int AURA_COLOR = 0xB0A0EC;
    private static final float AURA_ALPHA = 0.62f;
    private static final float AURA_BOTTOM = -0.1f;
    private static final float AURA_TOP = 2.95f;
    private static final float AURA_WIDTH = 2.3f;
    private static final float SIGN_HEIGHT = 0.42f;
    private static final float SIGN_SIZE = 0.62f;
    /** Ticks for the sign to swing once. */
    private static final float SIGN_TICKS = 10;

    private static Shape shape;

    private ThousandFacesSight() {
    }

    /** All the players look like it: no skin, no armour, no name. */
    private static final class Shape extends PlayerRenderer {
        private static final ResourceLocation SKIN =
                ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/entity/formation/faces_silhouette.png");

        Shape(EntityRendererProvider.Context context) {
            super(context, false);
            layers.clear();
        }

        @Override
        public ResourceLocation getTextureLocation(AbstractClientPlayer player) {
            return SKIN;
        }

        @Override
        protected boolean shouldShowName(AbstractClientPlayer player) {
            return false;
        }
    }

    public static void onRenderersReady(EntityRenderersEvent.AddLayers event) {
        shape = new Shape(event.getContext());
    }

    private static boolean isFooled(LocalPlayer player) {
        return FusionScenes.over(player, ThousandFacesPower.class)
                .filter(pair -> FormationFriends.isStranger(pair.first(), player)).isPresent();
    }

    @SubscribeEvent
    static void onPlayer(RenderPlayerEvent.Pre event) {
        LocalPlayer self = Minecraft.getInstance().player;
        if (event.getRenderer() == shape || event.getEntity() == self || Likeness.isDrawing() || !isFooled(self)) {
            return;
        }
        event.setCanceled(true);
        AbstractClientPlayer player = (AbstractClientPlayer) event.getEntity();
        shape.render(player, player.getViewYRot(event.getPartialTick()), event.getPartialTick(), event.getPoseStack(),
                event.getMultiBufferSource(), event.getPackedLight());
        SceneCanvas.around(player, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource())
                .standing(AURA, 0, 0, AURA_BOTTOM, AURA_TOP, AURA_WIDTH, AURA_COLOR, AURA_ALPHA);
    }

    @SubscribeEvent
    static void onMonster(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity monster = event.getEntity();
        if (!(monster instanceof Mob) || !(monster instanceof Enemy) || Likeness.isDrawing()
                || !monster.isAlive() || GravityFieldEffect.isBoss(monster)
                || FusionScenes.over(monster, ThousandFacesPower.class).isEmpty()) {
            return;
        }
        SceneCanvas canvas = SceneCanvas.around(monster, event.getPartialTick(), event.getPoseStack(),
                event.getMultiBufferSource());
        float swing = (float) Math.cos(canvas.age() / SIGN_TICKS * Math.PI);
        float bottom = monster.getBbHeight() + SIGN_HEIGHT - SIGN_SIZE / 2;
        canvas.standing(BEWILDERED, 0, 0, bottom, bottom + SIGN_SIZE, SIGN_SIZE * swing, SceneCanvas.WHITE, 1);
    }
}
