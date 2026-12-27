package net.ctd.ctdmod.client.combat.anim;

import java.util.EnumMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.WeaponClient;
import net.ctd.ctdmod.client.forge.weapon.WeaponHold;
import net.ctd.ctdmod.client.skill.DiamondShell;
import net.ctd.ctdmod.client.sect.OutfitClient;
import net.ctd.ctdmod.client.vfx.BrasPlies;
import net.ctd.ctdmod.client.vfx.JambesPliees;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** What the model of the game lacks to fight: elbows and knees, for the skin, the clothes and the armour, and a hand that turns. */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CombatBodyLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** How the items of the game that are held by a handle lean in the fist, in degrees; the others stand straight in it. */
    private static final float HANDLE_LEAN = -10;
    /** From the shoulder to the middle of the fist, in pixels. */
    private static final float TO_FIST = 9;
    /** Under this sine, a weapon goes on along the arm and tells nothing of how the fist is turned. */
    private static final float ALONG = 0.05f;
    private static final float LEGGINGS = 0.4f;
    private static final float BOOTS = 0.9f;

    private static final Map<PlayerSkin.Model, CombatBodyLayer> LAYERS = new EnumMap<>(PlayerSkin.Model.class);
    private static BrasPlies chestplate;
    private static JambesPliees leggings;
    private static JambesPliees boots;

    private final boolean slim;
    private final BentLimbs limbs;

    private CombatBodyLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, boolean slim) {
        super(parent);
        this.slim = slim;
        limbs = new BentLimbs(slim);
    }

    @SubscribeEvent
    static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model shape : event.getSkins()) {
            if (event.getSkin(shape) instanceof PlayerRenderer renderer) {
                CombatBodyLayer layer = new CombatBodyLayer(renderer, shape == PlayerSkin.Model.SLIM);
                LAYERS.put(shape, layer);
                renderer.addLayer(layer);
            }
        }
    }

    /** Puts a model back as it was made: the game leaves the places it never changes as they are, and would keep some of our pose. */
    public static void reset(PlayerModel<?> model) {
        for (ModelPart part : new ModelPart[] {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg}) {
            part.resetPose();
        }
        dress(model, true);
    }

    static void dress(PlayerModel<?> model) {
        dress(model, false);
    }

    /** The clothes follow the body; the limbs of the model make way for those that bend. */
    private static void dress(PlayerModel<?> model, boolean limbs) {
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightArm.visible = limbs;
        model.leftArm.visible = limbs;
        model.rightSleeve.visible = limbs;
        model.leftSleeve.visible = limbs;
        model.rightLeg.visible = limbs;
        model.leftLeg.visible = limbs;
        model.rightPants.visible = limbs;
        model.leftPants.visible = limbs;
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
            float partialTick, float age, float headYaw, float headPitch) {
        BodyPose pose = CombatAnimator.shown(player);
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        if (MeditationClient.assise(player) <= 0.5f) {
            otherGlove(stack, buffers, light, player, model, pose, slim);
        }
        if (pose == null || player.isInvisible()) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        limbs.skin(model, pose, stack, out, light, overlay);
        limbs.clothes(model, pose, stack, out, light, overlay, part -> OutfitClient.shows(player, part));
    }

    /** Gauntlets are one item, but a pair: the left hand wears the same as the right one. */
    public static void otherGlove(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity player, PlayerModel<?> model, @Nullable BodyPose pose, boolean slim) {
        ItemStack gloves = player.getMainHandItem();
        if (WeaponHold.isPaired(gloves)) {
            HeldPair.left(stack, buffers, light, player, gloves, model, pose, slim);
            return;
        }
        if (!WeaponHold.isWorn(gloves) || player.getMainArm() != HumanoidArm.RIGHT) {
            return;
        }
        stack.pushPose();
        if (pose != null) {
            stack.mulPose(pose.hand(FirstPersonFight.LEFT, slim));
        } else {
            model.translateToHand(HumanoidArm.LEFT, stack);
            stack.translate(1 / 16f, TO_FIST / 16, 0);
            stack.mulPose(BodyPose.wornAtFist());
        }
        FirstPersonGloves.draw(stack, buffers, light, player, gloves, FirstPersonFight.LEFT);
        stack.popPose();
    }

    /** The same piece of armour, with elbows and knees. */
    public static Model armour(EquipmentSlot slot, HumanoidModel<?> model, BodyPose pose) {
        if (chestplate == null) {
            chestplate = BrasPlies.armure();
            leggings = JambesPliees.armure(LEGGINGS);
            boots = JambesPliees.armure(BOOTS);
        }
        return switch (slot) {
            case CHEST -> BentLimbs.bend(chestplate.couvrir(model), model, pose);
            case LEGS -> BentLimbs.bend(leggings.couvrir(model), model, pose);
            case FEET -> BentLimbs.bend(boots.couvrir(model), model, pose);
            default -> model;
        };
    }

    /** Goes from the body to where the game is about to draw what a hand holds. */
    public static void hold(PoseStack stack, LivingEntity entity, BodyPose pose, HumanoidArm arm, ItemStack held) {
        boolean slimArms = entity instanceof AbstractClientPlayer player && player.getSkin().model() == PlayerSkin.Model.SLIM;
        if (WeaponHold.isWorn(held) && arm == HumanoidArm.RIGHT) {
            stack.mulPose(pose.hand(FirstPersonFight.RIGHT, slimArms));
            return;
        }
        if (arm == HumanoidArm.LEFT) {
            stack.mulPose(pose.hand(FirstPersonFight.LEFT, slimArms));
            return;
        }
        BowString.show(pose.string());
        stack.mulPose(rightHand(entity, pose, held, slimArms));
    }

    /** Where the game is to draw what the right hand holds, in the frame of the model. */
    static Matrix4f rightHand(LivingEntity entity, BodyPose pose, ItemStack held, boolean slimArms) {
        return pose.held(slimArms).mul(fromFist(entity, held));
    }

    /** From where the game draws what a right hand holds to the weapon itself, its blade along y. */
    public static Matrix4f fromFist(LivingEntity entity, ItemStack held) {
        return new Matrix4f().translation(0, -0.11f, 0.08f).rotateX(lean(entity, held) * ((float) Math.PI / 180)).rotateY((float) Math.PI / 2).invert();
    }

    /**
     * An arm alone, for the eyes of the player: straight, from a shoulder that they do not see to their hand.
     *
     * @param side     -1 for the right one, 1 for the left one
     * @param shoulder before the eyes, in blocks, as {@code hand}
     * @param blade    where the weapon goes from the fist, that turns with it
     */
    static void drawArm(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player, int side, Vector3f shoulder, Vector3f hand, Vector3f blade) {
        drawArm(stack, buffers, light, player, side, shoulder, hand, blade, 1);
    }

    /** @param thick 1 for the arm of the model: two of them near the eyes would hide what they do */
    static void drawArm(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player, int side, Vector3f shoulder, Vector3f hand, Vector3f blade, float thick) {
        CombatBodyLayer layer = LAYERS.get(player.getSkin().model());
        if (layer == null) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = layer.getParentModel();
        reset(model);
        stack.pushPose();
        toHand(stack, shoulder, hand, blade);
        stack.scale(thick, Math.max(1, hand.distance(shoulder) * 16 / TO_FIST), thick);
        stack.translate(-side * (layer.slim ? 0.5f : 1) / 16, -TO_FIST / 16, 0);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        ModelPart arm = side < 0 ? model.rightArm : model.leftArm;
        PlayerModelPart sleeve = side < 0 ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE;
        for (ModelPart part : new ModelPart[] {arm, side < 0 ? model.rightSleeve : model.leftSleeve}) {
            part.setPos(0, 0, 0);
            if (part == arm || player.isModelPartShown(sleeve)) {
                part.render(stack, out, light, OverlayTexture.NO_OVERLAY);
            }
        }
        DiamondShell.onArm(stack, buffers, player, arm, side < 0 ? HumanoidArm.RIGHT : HumanoidArm.LEFT);
        stack.popPose();
        reset(model);
    }

    /** To the middle of a fist at the end of a straight arm, that goes along y; it holds things ahead, at -z. */
    static void toHand(PoseStack stack, Vector3f shoulder, Vector3f hand, Vector3f blade) {
        Vector3f way = new Vector3f(hand).sub(shoulder).normalize();
        stack.translate(hand.x, hand.y, hand.z);
        // the fist of the model holds things ahead of it, at -z
        Vector3f back = new Vector3f(way).mul(blade.dot(way)).sub(blade);
        if (back.lengthSquared() < ALONG * ALONG * blade.lengthSquared()) {
            stack.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way));
        } else {
            back.normalize();
            stack.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(way).cross(back), way, back)));
        }
    }

    public static float lean(LivingEntity entity, ItemStack held) {
        if (held.getItem() instanceof SpiritWeaponItem) {
            return -WeaponClient.wrist();
        }
        ItemTransform transform = Minecraft.getInstance().getItemRenderer().getModel(held, entity.level(), entity, 0).getTransforms()
                .getTransform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
        return transform == ItemTransform.NO_TRANSFORM ? 0 : HANDLE_LEAN;
    }
}
