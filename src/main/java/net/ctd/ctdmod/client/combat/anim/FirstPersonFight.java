package net.ctd.ctdmod.client.combat.anim;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.WeaponHold;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/** The fight through the eyes of the player: the very movement that others see, at the same instant. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class FirstPersonFight {
    private static final float MODEL_SCALE = 0.9375f;
    /** Height of the eyes in the model, in blocks: it goes down from the neck. */
    private static final float EYES = -0.227f;
    /** The arms are shown a little higher and further than they are, or most of the movement would be under the screen. Blocks. */
    private static final Vector3f SHOWN = new Vector3f(0.08f, 0.2f, -0.78f);
    /** Under the right corner of the screen. */
    private static final Vector3f SHOULDER = new Vector3f(0.62f, -0.85f, -0.25f);
    /** Where the game holds an item before the eyes. */
    private static final Vector3f IDLE = new Vector3f(0.56f, -0.52f, -0.72f);
    /** Share of the turns of the chest that is not shown. */
    private static final float STEADY = 0.5f;
    /** How far under the screen the arms come from. */
    private static final float BELOW = 0.7f;

    private static final BodyPose FRAMED = new BodyPose();

    private FirstPersonFight() {
    }

    /** From the model of the player to what they see. */
    public static Matrix4f view() {
        return new Matrix4f().translate(SHOWN).scale(-MODEL_SCALE, -MODEL_SCALE, MODEL_SCALE).translate(0, -EYES, 0);
    }

    /** The movement as it is shown to the one who makes it. */
    public static BodyPose framed(BodyPose pose) {
        FRAMED.set(pose);
        return FRAMED.facing(STEADY);
    }

    @SubscribeEvent
    static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getHand() != InteractionHand.MAIN_HAND || player == null) {
            return;
        }
        float amount = CombatAnimator.amount(player, event.getPartialTick());
        BodyPose pose = amount > 0 ? CombatAnimator.sampled(player, event.getPartialTick()) : null;
        if (pose == null) {
            return;
        }
        event.setCanceled(true);
        pose = framed(pose);
        PoseStack stack = event.getPoseStack();
        ItemStack held = event.getItemStack();
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        Matrix4f fist = WeaponHold.inFist(player, held);
        Matrix4f idle = new Matrix4f().translation(IDLE).mul(WeaponHold.beforeEyes(player, held)).mul(new Matrix4f(fist).invert());
        Matrix4f fight = view().mul(CombatBodyLayer.rightHand(player, pose, held, slim));
        if (!player.isInvisible()) {
            Vector3f hand = view().mul(pose.weapon(slim)).getTranslation(new Vector3f()).sub(0, BELOW * (1 - amount), 0);
            CombatBodyLayer.drawArm(stack, event.getMultiBufferSource(), event.getPackedLight(), player, SHOULDER, hand);
        }
        stack.pushPose();
        stack.mulPose(between(idle, fight, amount));
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, held, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false,
                stack, event.getMultiBufferSource(), event.getPackedLight());
        stack.popPose();
    }

    private static Matrix4f between(Matrix4f from, Matrix4f to, float amount) {
        Quaternionf turn = from.getNormalizedRotation(new Quaternionf()).slerp(to.getNormalizedRotation(new Quaternionf()), amount);
        return new Matrix4f().translation(from.getTranslation(new Vector3f()).lerp(to.getTranslation(new Vector3f()), amount)).rotate(turn)
                .scale(from.getScale(new Vector3f()).lerp(to.getScale(new Vector3f()), amount));
    }
}
