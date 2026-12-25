package net.ctd.ctdmod.client.combat.anim;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.combat.CombatCue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The two fists of someone who wears their weapon, through their own eyes. A {@link Grip} tells of each: its blade is where the thumb is. */
final class FirstPersonGloves {
    /** Out of a fight: at the two corners of the screen. */
    private static final Hands RELAXED = new Hands(corner(1), corner(-1));
    private static final Hands READY = new Hands(raised(0.30f, -0.40f, -0.72f, 1), raised(-0.24f, -0.30f, -1.02f, -1));
    /** The forearms upright at each side, their backs to the enemy: the middle stays free to see them. */
    private static final Hands GUARD = new Hands(upright(1), upright(-1));
    /** An arm comes from its elbow, and this much of the way from under the screen. */
    private static final float UNSEEN = 0.45f;
    private static final Vector3f SHOULDER = new Vector3f(0.55f, -0.95f, -0.15f);
    private static final Vector3f THUMB = new Vector3f(-0.6f, 1, 0);

    private record Hands(Grip right, Grip left) {
        Hands towards(Hands other, float amount) {
            return new Hands(right.towards(other.right, amount), left.towards(other.left, amount));
        }
    }

    private FirstPersonGloves() {
    }

    private static Grip corner(int side) {
        return new Grip(new Vector3f(side * 0.52f, -0.60f, -0.84f), new Vector3f(-side * 0.4f, 1, 0), new Vector3f(), new Vector3f(side * 0.70f, -1.05f, -0.30f), 0, 0);
    }

    private static Grip raised(float x, float y, float z, int side) {
        return new Grip(new Vector3f(x, y, z), new Vector3f(-side * 0.6f, 1, 0), new Vector3f(), new Vector3f(side * 0.62f, -0.90f, -0.35f), 0, 0);
    }

    private static Grip upright(int side) {
        return new Grip(new Vector3f(side * 0.24f, -0.12f, -0.80f), new Vector3f(side, 0, 0.5f), new Vector3f(), new Vector3f(side * 0.34f, -0.72f, -0.66f), 0, 0);
    }

    /** @param pose the movement under way, or nothing out of a fight, and {@code blow} how much of it is a blow */
    static void render(PoseStack stack, MultiBufferSource buffers, int light, LocalPlayer player, ItemStack gloves, @Nullable BodyPose pose, float amount, float blow, float partialTick) {
        Hands hands = RELAXED.towards(told(player, CombatCue.STANCE, READY).towards(told(player, CombatCue.GUARD, GUARD), CombatAnimator.guard(player, partialTick)), amount);
        BodyPose seen = blow > 0 && pose != null ? FirstPersonFight.framed(pose) : null;
        for (int side : new int[] {FirstPersonFight.RIGHT, FirstPersonFight.LEFT}) {
            Grip grip = side < 0 ? hands.right : hands.left;
            Vector3f hand = new Vector3f(grip.hand());
            Vector3f elbow = new Vector3f(grip.elbow());
            Vector3f thumb = new Vector3f(grip.blade());
            if (seen != null) {
                boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
                hand.lerp(FirstPersonFight.view().transformPosition(seen.fistAt(side, slim)), blow);
                elbow.lerp(FirstPersonFight.view().transformPosition(seen.elbowAt(side, slim)).lerp(new Vector3f(-side * SHOULDER.x, SHOULDER.y, SHOULDER.z), UNSEEN), blow);
                thumb.lerp(new Vector3f(-side * THUMB.x, THUMB.y, THUMB.z), blow);
            }
            FirstPersonFight.see(hand, new Vector3f(hand).sub(elbow), true);
            if (!player.isInvisible()) {
                CombatBodyLayer.drawArm(stack, buffers, light, player, side, elbow, hand, thumb);
            }
            stack.pushPose();
            CombatBodyLayer.toHand(stack, elbow, hand, thumb);
            stack.mulPose(BodyPose.wornAtFist());
            draw(stack, buffers, light, player, gloves, side);
            stack.popPose();
        }
    }

    private static Hands told(AbstractClientPlayer player, String movement, Hands usual) {
        CombatAnimation pose = CombatAnimator.movement(player, movement);
        return pose == null || pose.grip() == null || pose.left() == null ? usual : new Hands(pose.grip(), pose.left());
    }

    /** From where the game holds things in a hand. @param side -1 for the right one, 1 for the left one */
    static void draw(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity wearer, ItemStack gloves, int side) {
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(wearer, gloves,
                side < 0 ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND, side > 0, stack, buffers, light);
    }
}
