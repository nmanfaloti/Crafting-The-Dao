package net.ctd.ctdmod.client.combat.anim;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.SleeveHand;
import net.ctd.ctdmod.client.skill.TaijiDiscs;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.skill.SkillGesture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/** The gesture of a skill through the eyes of its caster: their two bare hands, whatever they hold. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class FirstPersonSkill {
    /** Under this share of the gesture, the hands are what they usually are. */
    private static final float SHOWN = 0.35f;
    /** Under the screen, where the hands come from and go back to, in blocks. */
    private static final float BELOW = 0.7f;
    /** An arm comes from its elbow, and this much of the way from under the screen. */
    private static final float UNSEEN = 0.45f;
    /** Where the fingers that lead a sword are seen, from where they would be: low and to the right, what they show stays in view. In blocks. */
    private static final Vector3f LEADING = new Vector3f(0.46f, -0.42f, -0.06f);
    /** The same for an open hand: whom it draws stays in view. */
    private static final Vector3f OPEN = new Vector3f(0.3f, -0.1f, -0.05f);
    private static final Vector3f SHOULDER = new Vector3f(0.55f, -0.95f, -0.15f);
    private static final Vector3f THUMB = new Vector3f(-0.6f, 1, 0);

    private FirstPersonSkill() {
    }

    /** Before the weapons, that would draw themselves in these hands. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !casts(player)) {
            return;
        }
        float partialTick = event.getPartialTick();
        float shown = CombatAnimator.amount(player, partialTick) * (1 - CombatAnimator.poise(player, partialTick));
        BodyPose pose = shown > SHOWN ? CombatAnimator.sampled(player, partialTick) : null;
        if (pose == null) {
            return;
        }
        event.setCanceled(true);
        if (event.getHand() == InteractionHand.MAIN_HAND && !player.isInvisible()) {
            draw(event, player, FirstPersonFight.framed(pose), BELOW * (1 - shown) / (1 - SHOWN), partialTick);
        }
    }

    private static boolean casts(LocalPlayer player) {
        CombatAnimation stance = CombatAnimator.movement(player, CombatCue.STANCE);
        return stance != null && stance == CombatAnimations.get(SkillGesture.STYLE + "/" + CombatCue.STANCE);
    }

    private static void draw(RenderHandEvent event, LocalPlayer player, BodyPose seen, float lower, float partialTick) {
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        stack.translate(0, -lower, 0);
        if (BannerBearer.drawHands(event, player, stack, partialTick)) {
            stack.popPose();
            return;
        }
        float leads = SwordGuide.amount(player, partialTick);
        stack.translate(LEADING.x * leads, LEADING.y * leads, LEADING.z * leads);
        float opens = SkillFingers.aside(player);
        stack.translate(OPEN.x * opens, OPEN.y * opens, OPEN.z * opens);
        TaijiDiscs.drawOwn(player, stack, event.getMultiBufferSource(), FirstPersonFight.view().transformPosition(seen.fistAt(FirstPersonFight.RIGHT, slim)),
                FirstPersonFight.view().transformPosition(seen.fistAt(FirstPersonFight.LEFT, slim)), partialTick);
        boolean sleeve = SleeveHand.drawOpen(player, stack, event.getMultiBufferSource(), event.getPackedLight(), partialTick);
        for (int side : new int[] {FirstPersonFight.RIGHT, FirstPersonFight.LEFT}) {
            if (sleeve && side == FirstPersonFight.RIGHT) {
                continue;
            }
            Vector3f hand = FirstPersonFight.view().transformPosition(seen.fistAt(side, slim));
            Vector3f elbow = FirstPersonFight.view().transformPosition(seen.elbowAt(side, slim))
                    .lerp(new Vector3f(-side * SHOULDER.x, SHOULDER.y, SHOULDER.z), UNSEEN);
            if (side == FirstPersonFight.RIGHT) {
                DrawingHand.lead(player, hand, elbow, lower, partialTick);
            }
            CombatBodyLayer.drawArm(stack, event.getMultiBufferSource(), event.getPackedLight(), player, side, elbow, hand, new Vector3f(-side * THUMB.x, THUMB.y, THUMB.z));
            if (side == FirstPersonFight.RIGHT) {
                SkillFingers.see(new Vector3f(OPEN).mul(opens).add(hand).sub(0, lower, 0));
                stack.pushPose();
                CombatBodyLayer.toHand(stack, elbow, hand, new Vector3f(-side * THUMB.x, THUMB.y, THUMB.z));
                SkillFingers.draw(player, stack, event.getMultiBufferSource(), event.getPackedLight(), partialTick);
                SleeveHand.drawCuff(player, stack, event.getMultiBufferSource(), event.getPackedLight(), partialTick);
                stack.popPose();
            }
            if (side == FirstPersonFight.RIGHT && SwordGuide.points(player)) {
                stack.pushPose();
                CombatBodyLayer.toHand(stack, elbow, hand, new Vector3f(-side * THUMB.x, THUMB.y, THUMB.z));
                SwordGuide.draw(player, stack, event.getMultiBufferSource(), event.getPackedLight());
                stack.popPose();
            }
        }
        stack.popPose();
    }
}
