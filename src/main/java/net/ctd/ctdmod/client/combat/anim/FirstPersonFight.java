package net.ctd.ctdmod.client.combat.anim;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.combat.WeaponTemper;
import net.ctd.ctdmod.client.forge.weapon.Scabbard;
import net.ctd.ctdmod.client.forge.weapon.TemperFire;
import net.ctd.ctdmod.client.forge.weapon.ThrownWeapon;
import net.ctd.ctdmod.client.forge.weapon.WeaponClient;
import net.ctd.ctdmod.client.forge.weapon.WeaponHold;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/** The fight through the eyes of the player: the very movement that others see, at the same instant. Between the blows, a {@link Grip}. */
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
    private static final float STEADY = 0.15f;
    /** The room the hand has on the screen during a blow. */
    private static final Vector3f SEEN_LOW = new Vector3f(-0.42f, 0, -1.10f);
    private static final Vector3f SEEN_HIGH = new Vector3f(0.52f, 0, -0.72f);
    private static final float HIGHEST = 0.02f;
    private static final float FREE = -0.32f;
    /** How much lower a high hand is seen, for each block that it is further away. */
    private static final float LOWERED = 0.5f;
    /** The same for the short blades of a pair: lower, nothing of them would be seen. */
    private static final float LOWEST_PAIR = -0.50f;
    private static final Vector3f NEAR = new Vector3f();
    private static final float PIXELS = 16;
    static final int RIGHT = -1;
    static final int LEFT = 1;
    /** Where the left palm pushes against the blade on guard, from the right fist, and how far behind the blade it is. Blocks. */
    private static final float SUPPORT = 0.46f;
    private static final float PALM = 0.07f;
    /** The part of a weapon where a second hand may be, from the first one. */
    private static final float HANDLE_END = -0.25f;
    private static final float BLADE_END = 0.8f;
    /** The same for a style of one hand: the other one, that aims along the blade, does not hold it. */
    private static final float HANDLE_ONLY = 0.1f;
    /** A second hand nearer than this to the weapon holds it, in blocks. */
    private static final float TOGETHER = 0.16f;
    /** Between a pose and another, the other hand is kept on the shaft; only the last part (1 over this) of the way to a blow gives it back to the blow. */
    private static final float LETS_GO = 4;
    /** An arm comes from its elbow, and this much of the way from under the screen: it must not cross the eyes. */
    private static final float UNSEEN = 0.55f;
    /** How far under the screen the arms come from. */
    private static final float BELOW = 0.7f;
    /** Same for a left arm that is not on the weapon, wherever it goes. */
    private static final float AWAY = 1.3f;

    private static final BodyPose FRAMED = new BodyPose();
    /** What the hands held in the last picture. */
    private static final List<Seen> SEEN = new ArrayList<>();

    /** A hand before the eyes of the player, and where what it holds goes from it. @param worn whether it is a glove */
    public record Seen(Vector3f hand, Vector3f way, boolean worn) {
    }

    private FirstPersonFight() {
    }

    public static List<Seen> seen() {
        return SEEN;
    }

    static void see(Vector3f hand, Vector3f way, boolean worn) {
        SEEN.add(new Seen(new Vector3f(hand), new Vector3f(way).normalize(), worn));
    }

    /** From the model of the player to what they see. */
    public static Matrix4f view() {
        return new Matrix4f().translate(SHOWN).scale(-MODEL_SCALE, -MODEL_SCALE, MODEL_SCALE).translate(0, -EYES, 0);
    }

    /** The movement as it is shown to the one who makes it. */
    public static BodyPose framed(BodyPose pose) {
        return framed(pose, RIGHT, false, NEAR);
    }

    /** @param further how much further than usual the hands are shown, in blocks before the eyes */
    public static BodyPose framed(BodyPose pose, Vector3f further) {
        return framed(pose, RIGHT, false, further);
    }

    /** The same, for one hand of someone who holds a weapon in each. @param side -1 for the right one, 1 for the left one */
    public static BodyPose framed(BodyPose pose, int side) {
        return framed(pose, side, true, NEAR);
    }

    private static BodyPose framed(BodyPose pose, int side, boolean pair, Vector3f further) {
        FRAMED.set(pose);
        // the eyes stay on the enemy: a somersault is not seen from inside, and a spin takes the weapon around them
        FRAMED.steady();
        FRAMED.facing(STEADY);
        FRAMED.shift().sub(0, FRAMED.seen(), 0);
        // the body bends far more than the eyes do: the hand would leave the screen
        boolean bow = FRAMED.string() != null;
        Vector3f hand = view().mul(pair ? FRAMED.weapon(side, false) : FRAMED.weapon(false)).getTranslation(new Vector3f());
        Vector3f low = bow ? FirstPersonBow.SEEN_LOW : SEEN_LOW;
        Vector3f top = bow ? FirstPersonBow.SEEN_HIGH : SEEN_HIGH;
        float y = pair ? within(hand.y, LOWEST_PAIR, HIGHEST) : bow ? FirstPersonBow.under(hand.y) : under(hand.y);
        Vector3f off = new Vector3f(-side * within(-side * hand.x, low.x, top.x), y, within(hand.z, low.z, top.z)).sub(hand).add(further)
                .mul(PIXELS / MODEL_SCALE);
        FRAMED.shift().add(-off.x, -off.y, off.z);
        // further away; and the higher the hand, the lower
        float high = Mth.clamp((hand.y + off.y * MODEL_SCALE / PIXELS - FREE) / (HIGHEST - FREE), 0, 1);
        FRAMED.shift().add(0, FRAMED.away() * LOWERED * high * PIXELS / MODEL_SCALE, -FRAMED.away() * PIXELS / MODEL_SCALE);
        FRAMED.spinAgain();
        return FRAMED;
    }

    /** Never too high; but free to go down, out of the screen, with a blade that goes down. */
    private static float under(float value) {
        return value <= FREE ? value : within(value, 2 * FREE - HIGHEST, HIGHEST);
    }

    /** Between two bounds, and slowing down when it comes near one. */
    private static float within(float value, float low, float high) {
        float middle = (low + high) / 2;
        float half = (high - low) / 2;
        return middle + half * (float) Math.tanh((value - middle) / half);
    }

    @SubscribeEvent
    static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        ItemStack held = event.getItemStack();
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            SEEN.clear();
            TemperFire.beforeHands(player);
        }
        if (event.getHand() != InteractionHand.MAIN_HAND || player == null || CombatStyles.of(held).isEmpty()) {
            return;
        }
        float partialTick = event.getPartialTick();
        float amount = CombatAnimator.amount(player, partialTick);
        BodyPose pose = amount > 0 ? CombatAnimator.sampled(player, partialTick) : null;
        if ((WeaponHold.isWorn(held) || WeaponHold.isPaired(held)) && player.getMainArm() == HumanoidArm.RIGHT) {
            event.setCanceled(true);
            PoseStack stack = event.getPoseStack();
            stack.pushPose();
            WeaponClient.raise(stack, player, partialTick);
            work(stack, event.getSwingProgress(), event.getEquipProgress(), 1 - (pose == null ? 0 : amount));
            float blows = pose == null ? 0 : amount * (1 - CombatAnimator.poise(player, partialTick));
            if (WeaponHold.isPaired(held)) {
                FirstPersonPair.render(stack, event.getMultiBufferSource(), event.getPackedLight(), player, held, pose, pose == null ? 0 : amount, blows, partialTick);
            } else {
                FirstPersonGloves.render(stack, event.getMultiBufferSource(), event.getPackedLight(), player, held, pose, pose == null ? 0 : amount, blows, partialTick);
            }
            stack.popPose();
            burn(event, player);
            return;
        }
        if (WeaponHold.isBow(held) && player.getMainArm() == HumanoidArm.RIGHT) {
            event.setCanceled(true);
            PoseStack stack = event.getPoseStack();
            stack.pushPose();
            work(stack, event.getSwingProgress(), event.getEquipProgress(), 1 - (pose == null ? 0 : amount));
            FirstPersonBow.render(stack, event.getMultiBufferSource(), event.getPackedLight(), player, held, pose, pose == null ? 0 : amount,
                    pose == null ? 0 : amount * (1 - CombatAnimator.poise(player, partialTick)), partialTick);
            stack.popPose();
            burn(event, player);
            return;
        }
        // the others keep their usual place out of a fight
        Grip carried = player.getMainArm() == HumanoidArm.RIGHT ? Grip.carried(held) : null;
        boolean gripped = carried != null;
        if (pose == null) {
            amount = 0;
            if (!gripped) {
                return;
            }
        }
        event.setCanceled(true);
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        Matrix4f fromFist = CombatBodyLayer.fromFist(player, held);
        Grip grip = CombatAnimator.ready(player).towards(CombatAnimator.guarding(player), CombatAnimator.guard(player, partialTick));
        if (gripped) {
            grip = carried.towards(grip, amount);
        }
        WeaponHold.Seen seen = WeaponHold.ownEyes(held);
        Matrix4f place = grip.place().scale(seen.size()).mul(fromFist);
        Vector3f hand = new Vector3f(grip.hand());
        Vector3f elbow = new Vector3f(grip.elbow());
        Vector3f blade = new Vector3f(grip.blade()).normalize();
        if (!gripped) {
            place = between(new Matrix4f().translation(IDLE).mul(WeaponHold.beforeEyes(player, held)).mul(WeaponHold.inFist(player, held).invert()), place, amount);
            hand.sub(0, BELOW * (1 - amount), 0);
        }
        float blow = pose == null ? 0 : amount * (1 - CombatAnimator.poise(player, partialTick));
        Vector3f shaft = null;
        if (blow > 0) {
            pose = framed(pose, WeaponHold.further(held));
            Matrix4f resting = place;
            Matrix4f striking = view().mul(CombatBodyLayer.rightHand(player, pose, held, slim));
            Vector3f fist = view().mul(pose.weapon(slim)).getTranslation(new Vector3f());
            place = between(resting, striking, blow);
            Vector3f rested = new Vector3f(hand);
            hand.lerp(fist, blow);
            if (grip.along() != 0) {
                keepInFist(place, hand, onWeapon(resting, rested).lerp(onWeapon(striking, fist), blow));
                shaft = place.transformDirection(resting.invert(new Matrix4f()).transformDirection(new Vector3f(blade))).normalize();
            }
            blade.lerp(view().mul(pose.weapon(slim)).transformDirection(new Vector3f(0, 1, 0)).normalize(), blow);
            elbow.lerp(view().transformPosition(pose.elbowAt(RIGHT, slim)).lerp(SHOULDER, UNSEEN), blow);
        }
        see(hand, blade, false);
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        if (gripped) {
            WeaponClient.raise(stack, player, partialTick);
            work(stack, event.getSwingProgress(), event.getEquipProgress(), 1 - amount);
        }
        if (!player.isInvisible()) {
            CombatBodyLayer.drawArm(stack, event.getMultiBufferSource(), event.getPackedLight(), player, RIGHT, elbow, hand, blade, seen.arms());
            // a long weapon keeps both hands; a sword only takes the other one on guard
            float guard = grip.apart() != 0 ? amount : gripped ? amount * CombatAnimator.guard(player, partialTick) : 0;
            if (blow > 0 || guard > 0) {
                Vector3f from = new Vector3f(-SHOULDER.x, SHOULDER.y, SHOULDER.z);
                Vector3f other = new Vector3f(grip.blade()).normalize(grip.apart() != 0 ? grip.apart() * seen.size() : SUPPORT).add(grip.hand()).add(0, -BELOW * (1 - guard), grip.apart() != 0 ? 0 : PALM);
                if (blow > 0) {
                    Vector3f fist = view().transformPosition(pose.fistAt(LEFT, slim));
                    // it is only seen while it holds the weapon: open wide, it would float at the side of the screen
                    float holds = 1 - (float) Mth.smoothstep(Mth.clamp((fromWeapon(fist, hand, blade, CombatAnimator.ready(player) == Grip.READY || grip.apart() > 0 ? BLADE_END : HANDLE_ONLY) - TOGETHER) / TOGETHER, 0, 1));
                    float under = AWAY * (1 - holds);
                    from.lerp(view().transformPosition(pose.elbowAt(LEFT, slim)).lerp(from, UNSEEN).sub(0, under, 0), blow);
                    other.lerp(fist.sub(0, under, 0), blow);
                    if (shaft != null) {
                        other.lerp(nearest(other, hand, shaft), holds * Math.min(1, (1 - blow) * LETS_GO));
                    }
                }
                CombatBodyLayer.drawArm(stack, event.getMultiBufferSource(), event.getPackedLight(), player, LEFT, from, other, blade, seen.arms());
            }
        }
        if (!(held.getItem() instanceof SpiritWeaponItem)) {
            TemperFire.held(new Matrix4f(stack.last().pose()).translate(hand).rotate(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), blade)));
        }
        if (ThrownWeapon.isAway(player)) {
            stack.popPose();
            return;
        }
        // en garde and in a blow, it has its true length
        float fights = Math.max(blow, amount * (1 - CombatAnimator.guard(player, partialTick)));
        float longer = Mth.lerp(fights, seen.blade(), 1);
        if (Scabbard.has(held)) {
            Scabbard.seen(stack.last().pose(), WeaponHold.drawn(place, player, held), held, longer, pose == null ? 0 : pose.sheath(), pose != null && pose.draws(), event.getPackedLight());
        }
        stack.mulPose(place);
        float deep = pose == null ? 0 : pose.sheath();
        Scabbard.holding(held, deep, longer, () -> Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, held,
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, stack, event.getMultiBufferSource(), event.getPackedLight()));
        stack.popPose();
        burn(event, player);
    }

    /** The flame on what has just been drawn; all of it must be there already, or it would be drawn over the flame. */
    private static void burn(RenderHandEvent event, LocalPlayer player) {
        if (WeaponTemper.on(player) != null && event.getMultiBufferSource() instanceof MultiBufferSource.BufferSource buffers) {
            buffers.endBatch();
        }
        TemperFire.burnInHands(player, event.getPartialTick());
    }

    /** Where a point before the eyes is on the weapon that is drawn there. */
    private static Vector3f onWeapon(Matrix4f place, Vector3f point) {
        return place.invert(new Matrix4f()).transformPosition(new Vector3f(point));
    }

    /** Held far behind its middle, a weapon that turns from a pose to another would leave the hand on the way: brings it back. @param held where it is held */
    private static void keepInFist(Matrix4f place, Vector3f hand, Vector3f held) {
        place.translateLocal(new Vector3f(hand).sub(place.transformPosition(new Vector3f(held))));
    }

    /** The nearest point of a straight line. @param way of length 1 */
    private static Vector3f nearest(Vector3f point, Vector3f from, Vector3f way) {
        return new Vector3f(way).mul(new Vector3f(point).sub(from).dot(way)).add(from);
    }

    /** How far a point is from the weapon, up to this far from the hand. */
    private static float fromWeapon(Vector3f point, Vector3f hand, Vector3f blade, float end) {
        Vector3f way = new Vector3f(blade).normalize();
        float along = Mth.clamp(new Vector3f(point).sub(hand).dot(way), HANDLE_END, end);
        return way.mul(along).add(hand).distance(point);
    }

    /** The usual gestures of a hand, as the game makes them: it comes up with a new item, and swings to dig. */
    private static void work(PoseStack stack, float swing, float equip, float amount) {
        float strike = Mth.sin(Mth.sqrt(swing) * Mth.PI) * amount;
        stack.translate(0, -BELOW * equip * amount, 0);
        stack.translate(IDLE.x, IDLE.y, IDLE.z);
        stack.mulPose(Axis.ZP.rotationDegrees(strike * 12));
        stack.mulPose(Axis.XP.rotationDegrees(strike * -45));
        stack.translate(-IDLE.x, -IDLE.y, -IDLE.z);
    }

    static Matrix4f between(Matrix4f from, Matrix4f to, float amount) {
        Quaternionf turn = from.getNormalizedRotation(new Quaternionf()).slerp(to.getNormalizedRotation(new Quaternionf()), amount);
        return new Matrix4f().translation(from.getTranslation(new Vector3f()).lerp(to.getTranslation(new Vector3f()), amount)).rotate(turn)
                .scale(from.getScale(new Vector3f()).lerp(to.getScale(new Vector3f()), amount));
    }
}
