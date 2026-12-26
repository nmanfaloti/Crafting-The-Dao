package net.ctd.ctdmod.client.combat;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.anim.CombatBodyLayer;
import net.ctd.ctdmod.client.forge.weapon.Scabbard;
import net.ctd.ctdmod.client.forge.weapon.WeaponHold;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The {@link Scabbard} of someone who has their weapon in hand: at their hip, or around the blade when their movement puts it away. */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ScabbardLayer<T extends LivingEntity> extends RenderLayer<T, PlayerModel<T>> {
    private final boolean slim;

    public ScabbardLayer(RenderLayerParent<T, PlayerModel<T>> parent, boolean slim) {
        super(parent);
        this.slim = slim;
    }

    @SubscribeEvent
    static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model shape : event.getSkins()) {
            if (event.getSkin(shape) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new ScabbardLayer<AbstractClientPlayer>(renderer, shape == PlayerSkin.Model.SLIM));
            }
        }
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount, float partialTick, float age,
            float headYaw, float headPitch) {
        ItemStack held = entity.getMainHandItem();
        if (!Scabbard.has(held) || entity.isInvisible()) {
            return;
        }
        BodyPose pose = CombatAnimator.shown(entity);
        Matrix4f model = new Matrix4f(stack.last().pose());
        stack.pushPose();
        getParentModel().body.translateAndRotate(stack);
        Matrix4f chest = new Matrix4f(stack.last().pose());
        stack.popPose();
        if (pose == null) {
            Scabbard.empty(chest, held, light);
        } else {
            Scabbard.draw(entity, false, chest, WeaponHold.drawn(model.mul(pose.held(slim)).mul(CombatBodyLayer.fromFist(entity, held)), entity, held), held, pose.sheath(), pose.draws(), light);
        }
    }
}
