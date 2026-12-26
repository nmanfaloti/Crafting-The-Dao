package net.ctd.ctdmod.client.combat.anim;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.combat.CombatCue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The bow before the eyes of who shoots: in the left hand and leaning that way, so that nothing hides the aim, while the right one draws. */
public final class FirstPersonBow {
    /** The room the hand of the bow has on the screen during a blow. */
    static final Vector3f SEEN_LOW = new Vector3f(-0.86f, 0, -1.34f);
    static final Vector3f SEEN_HIGH = new Vector3f(-0.26f, 0, -1.00f);
    /** So high at most, under what they aim at; and from where on it is slowed down. */
    private static final float HIGHEST = -0.24f;
    private static final float FREE = -0.40f;
    /** Out of a fight: low at the side, the upper limb ahead. */
    private static final Grip RELAXED = new Grip(new Vector3f(-0.60f, -0.62f, -0.86f), new Vector3f(-0.10f, 0.62f, -0.78f), new Vector3f(0.05f, -0.78f, -0.62f), new Vector3f(-0.80f, -1.05f, -0.10f), 0, 0);
    private static final Grip READY = new Grip(new Vector3f(-0.34f, -0.50f, -1.00f), new Vector3f(-0.62f, 0.78f, 0.02f), new Vector3f(0.10f, 0.10f, -1), new Vector3f(-0.72f, -0.95f, -0.20f), 0, 0);
    /** Across the view, its belly to the blows. */
    private static final Grip GUARD = new Grip(new Vector3f(-0.16f, -0.56f, -1.02f), new Vector3f(0.93f, 0.34f, -0.12f), new Vector3f(0, 0, -1), new Vector3f(-0.66f, -0.95f, -0.20f), 0, 0);
    /** Under the corners of the screen, and how much of the way an arm comes from there. */
    private static final Vector3f SHOULDER = new Vector3f(0.52f, -0.85f, -0.10f);
    private static final float UNSEEN = 0.55f;
    /** A right hand that holds nothing is out of the way. */
    private static final Vector3f AWAY = new Vector3f(0.70f, -1.25f, -0.50f);
    /** Where a hand on guard pushes the upper limb, in blocks of the bow. */
    private static final float SUPPORT = 0.34f;
    /** Behind the grip, in blocks of the bow, for each quarter of the pull: see PlainBow. */
    private static final float[] STRING = {0.161f, 0.437f, 0.616f, 0.776f, 0.921f};
    private static final float SIZE = 1.2f;
    /** The hand is a little around the string. */
    private static final float FINGERS = 0.03f;
    private static final float FAR = 8;
    /** The point of an arrow on the string, before the grip, in blocks. */
    private static final float POINT = 0.32f;
    /** Ticks for the hand to come to the string, or to leave it. */
    private static final float COMES = 5;

    private static float holds;
    private static float last;
    private static final Vector3f TIP = new Vector3f();

    private FirstPersonBow() {
    }

    /** @param pose the movement under way, or nothing out of a fight, @param amount how much they fight and {@code blow} how much of it is a blow */
    static void render(PoseStack stack, MultiBufferSource buffers, int light, LocalPlayer player, ItemStack bow, @Nullable BodyPose pose, float amount, float blow, float partialTick) {
        float guard = CombatAnimator.guard(player, partialTick);
        Grip grip = RELAXED.towards(told(player, CombatCue.STANCE, READY).towards(told(player, CombatCue.GUARD, GUARD), guard), amount);
        BowString.State string = pose == null ? BowString.LOOSE : pose.string();
        Matrix4f place = grip.place();
        Vector3f elbow = new Vector3f(grip.elbow());
        Vector3f other = new Vector3f(AWAY);
        Vector3f otherElbow = new Vector3f(SHOULDER.x, SHOULDER.y - 0.4f, SHOULDER.z);
        if (blow > 0) {
            boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
            BodyPose seen = FirstPersonFight.framed(pose);
            Matrix4f view = FirstPersonFight.view();
            place = FirstPersonFight.between(place, new Matrix4f(view).mul(seen.held(slim)), blow);
            elbow.lerp(view.transformPosition(seen.elbowAt(FirstPersonFight.LEFT, slim)).lerp(new Vector3f(-SHOULDER.x, SHOULDER.y, SHOULDER.z), UNSEEN), blow);
        }
        aim(place, string);
        place.transformPosition(TIP.set(POINT, 0, 0));
        Vector3f hand = place.getTranslation(new Vector3f());
        Vector3f limb = place.transformDirection(new Vector3f(0, 1, 0)).normalize();
        float drawn = follow(string != null && string.pull() >= 0, partialTick) * amount;
        other.lerp(place.transformPosition(new Vector3f(-SIZE * (behind(string == null ? 0 : Math.max(0, string.pull())) + FINGERS), 0, 0)), drawn);
        otherElbow.lerp(SHOULDER, drawn);
        float pushes = guard * amount * (1 - blow) * (1 - drawn);
        other.lerp(place.transformPosition(new Vector3f(-0.06f, SIZE * SUPPORT, 0)), pushes);
        FirstPersonFight.see(hand, limb, false);
        if (!player.isInvisible()) {
            CombatBodyLayer.drawArm(stack, buffers, light, player, FirstPersonFight.LEFT, elbow, hand, limb);
            if (amount > 0) {
                CombatBodyLayer.drawArm(stack, buffers, light, player, FirstPersonFight.RIGHT, otherElbow, other, limb);
            }
        }
        BowString.show(string);
        stack.mulPose(place.mul(CombatBodyLayer.fromFist(player, bow)));
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, bow, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, stack, buffers, light);
    }

    static float under(float high) {
        float room = HIGHEST - FREE;
        return high <= FREE ? high : FREE + room * (float) Math.tanh((high - FREE) / room);
    }

    /** Where the point of the arrow was last drawn, from the eyes. */
    public static Vector3f point() {
        return new Vector3f(TIP);
    }

    private static Grip told(LocalPlayer player, String movement, Grip usual) {
        CombatAnimation pose = CombatAnimator.movement(player, movement);
        return pose == null || pose.grip() == null ? usual : pose.grip();
    }

    /** The more the string is drawn, the straighter the arrow goes to the middle of the view. */
    private static void aim(Matrix4f place, @Nullable BowString.State string) {
        Vector3f way = place.transformDirection(new Vector3f(1, 0, 0)).normalize();
        if (string == null || string.pull() <= 0 || way.z > -0.5f) {
            return;
        }
        Vector3f hand = place.getTranslation(new Vector3f());
        Vector3f wanted = new Vector3f(0, 0, -FAR).sub(hand).normalize();
        Quaternionf turn = new Quaternionf().slerp(new Quaternionf().rotationTo(way, wanted), Math.min(1, 2 * string.pull()));
        place.set(new Matrix4f().translate(hand).rotate(turn).translate(hand.negate()).mul(place));
    }

    private static float behind(float pull) {
        float at = Mth.clamp(pull, 0, 1) * (STRING.length - 1);
        int i = Math.min(STRING.length - 2, (int) at);
        return Mth.lerp(at - i, STRING[i], STRING[i + 1]);
    }

    /** From nothing, 0, to a hand on the string, 1. It leaves at once. */
    private static float follow(boolean holding, float partialTick) {
        float now = Minecraft.getInstance().player.tickCount + partialTick;
        float step = Mth.clamp(now - last, 0, 1);
        last = now;
        holds = Mth.clamp(holds + (holding ? step / COMES : -step), 0, 1);
        return (float) Mth.smoothstep(holds);
    }
}
