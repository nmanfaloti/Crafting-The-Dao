package net.ctd.ctdmod.client.combat.anim;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.combat.CombatCue;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.item.ItemStack;

/** The two hands of someone who holds a weapon in each, through their own eyes, one at each side of the view. The left one holds it with the blade under the fist. */
final class FirstPersonPair {
    private static final Grip RIGHT = new Grip(new Vector3f(0.52f, -0.50f, -0.82f), new Vector3f(-0.14f, 0.80f, -0.58f), new Vector3f(-0.18f, 0, -1), new Vector3f(0.84f, -0.74f, -0.05f), 0, 0);
    private static final Grip LEFT = new Grip(new Vector3f(-0.50f, -0.50f, -0.84f), new Vector3f(-0.30f, 0.44f, -0.70f), new Vector3f(0.2f, -0.9f, -0.4f), new Vector3f(-0.74f, -1.00f, -0.20f), 0, 0);
    private static final Vector3f SHOULDER = new Vector3f(0.60f, -0.90f, -0.20f);
    /** An arm comes from its elbow, and this much of the way from under the screen. */
    private static final float UNSEEN = 0.5f;
    /** How thick both arms are seen: see {@link CombatBodyLayer#drawArm}. */
    private static final float THICK = 0.76f;

    private FirstPersonPair() {
    }

    /** @param pose the movement under way, or nothing out of a fight, and {@code blow} how much of it is a blow */
    static void render(PoseStack stack, MultiBufferSource buffers, int light, LocalPlayer player, ItemStack pair, @Nullable BodyPose pose, float amount, float blow, float partialTick) {
        float guard = CombatAnimator.guard(player, partialTick);
        hand(stack, buffers, light, player, pair, FirstPersonFight.RIGHT, RIGHT.towards(CombatAnimator.ready(player).towards(CombatAnimator.guarding(player), guard), amount), pose, blow);
        if (HeldPair.isShown(player)) {
            hand(stack, buffers, light, player, pair, FirstPersonFight.LEFT, LEFT.towards(left(player, CombatCue.STANCE).towards(left(player, CombatCue.GUARD), guard), amount), pose, blow);
        }
    }

    private static Grip left(LocalPlayer player, String movement) {
        CombatAnimation told = CombatAnimator.movement(player, movement);
        return told == null || told.left() == null ? LEFT : told.left();
    }

    private static void hand(PoseStack stack, MultiBufferSource buffers, int light, LocalPlayer player, ItemStack pair, int side, Grip grip, @Nullable BodyPose pose, float blow) {
        Vector3f hand = new Vector3f(grip.hand());
        Vector3f elbow = new Vector3f(grip.elbow());
        Matrix4f place = grip.place();
        if (blow > 0 && pose != null) {
            boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
            BodyPose seen = FirstPersonFight.framed(pose, side);
            Matrix4f held = FirstPersonFight.view().mul(seen.weapon(side, slim));
            hand.lerp(held.getTranslation(new Vector3f()), blow);
            elbow.lerp(FirstPersonFight.view().transformPosition(seen.elbowAt(side, slim)).lerp(new Vector3f(-side * SHOULDER.x, SHOULDER.y, SHOULDER.z), UNSEEN), blow);
            place = FirstPersonFight.between(place, held, blow);
        }
        Vector3f blade = place.transformDirection(new Vector3f(0, 1, 0)).normalize();
        FirstPersonFight.see(hand, blade, false);
        if (!player.isInvisible()) {
            // under the fist, the blade is on the side of the little finger
            CombatBodyLayer.drawArm(stack, buffers, light, player, side, elbow, hand, side < 0 ? blade : new Vector3f(blade).negate(), THICK);
        }
        HeldPair.draw(stack, buffers, light, player, pair, place.mul(CombatBodyLayer.fromFist(player, pair)));
    }
}
