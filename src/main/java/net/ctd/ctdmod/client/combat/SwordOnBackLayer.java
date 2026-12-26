package net.ctd.ctdmod.client.combat;

import java.util.Map;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.CombatBodyLayer;
import net.ctd.ctdmod.client.forge.weapon.Scabbard;
import net.ctd.ctdmod.combat.SwordOnBack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws the sword of {@link SwordOnBack}: across the back, its handle over the right shoulder. */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SwordOnBackLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** Where a hand would take the handle, in the frame of the chest, in blocks: y goes down, z to the back. */
    private static final Vector3f HANDLE = new Vector3f(-0.30f, -0.17f, 0.175f);
    private static final Vector3f BLADE = new Vector3f(0.58f, 0.81f, 0).normalize();
    /** How much thicker a chestplate is. */
    private static final float ARMOUR = 0.0625f;
    private static final float SIZE = 0.85f;

    private static final Map<Entity, ItemStack> WORN = new WeakHashMap<>();

    private SwordOnBackLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @SubscribeEvent
    static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model shape : event.getSkins()) {
            if (event.getSkin(shape) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new SwordOnBackLayer(renderer));
            }
        }
    }

    /** What the server tells of another player. */
    public static void wear(@Nullable Entity player, ItemStack sword) {
        if (player != null) {
            WORN.put(player, sword);
        }
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
            float partialTick, float age, float headYaw, float headPitch) {
        ItemStack sword = player instanceof LocalPlayer ? SwordOnBack.of(player) : WORN.getOrDefault(player, ItemStack.EMPTY);
        if (sword.isEmpty() || player.isInvisible()) {
            return;
        }
        Vector3f flat = new Vector3f(0, 0, 1);
        Matrix3f turn = new Matrix3f(new Vector3f(BLADE).cross(flat), BLADE, flat);
        float out = player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 0 : ARMOUR;
        stack.pushPose();
        getParentModel().body.translateAndRotate(stack);
        stack.mulPose(new Matrix4f().translation(HANDLE.x, HANDLE.y, HANDLE.z + out).rotate(new Quaternionf().setFromNormalized(turn)).scale(SIZE));
        if (Scabbard.has(sword)) {
            Scabbard.around(stack.last().pose(), sword, light);
        }
        stack.mulPose(CombatBodyLayer.fromFist(player, sword));
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, sword, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false,
                stack, buffers, light);
        stack.popPose();
    }
}
