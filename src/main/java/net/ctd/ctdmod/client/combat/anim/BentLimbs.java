package net.ctd.ctdmod.client.combat.anim;

import java.util.function.Predicate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.client.vfx.BrasPlies;
import net.ctd.ctdmod.client.vfx.JambesPliees;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelPart;

/** The arms and legs of a body that fights, with elbows and knees, and the clothes over them. */
public final class BentLimbs {
    private final BrasPlies arms;
    private final BrasPlies sleeves;
    private final JambesPliees legs;
    private final JambesPliees pants = JambesPliees.pantalon();

    public BentLimbs(boolean slim) {
        legs = JambesPliees.peau();
        arms = BrasPlies.peau(slim);
        sleeves = BrasPlies.manches(slim);
    }

    /** Something that covers the limbs. @param thick how far it is from them, in pixels */
    public BentLimbs(boolean slim, float thick) {
        legs = JambesPliees.coque(thick);
        arms = BrasPlies.coque(slim, thick);
        sleeves = BrasPlies.manches(slim);
    }

    /** The limbs of someone who meditates. @param sits how far they are seated, 0 to 1 */
    public void seated(HumanoidModel<?> model, float sits, PoseStack stack, VertexConsumer out) {
        legs.placer(model, sits).renderToBuffer(stack, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        arms.placer(model, sits).renderToBuffer(stack, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
    }

    public void skin(HumanoidModel<?> model, BodyPose pose, PoseStack stack, VertexConsumer out, int light, int overlay) {
        skin(model, pose, stack, out, light, overlay, -1);
    }

    void skin(HumanoidModel<?> model, BodyPose pose, PoseStack stack, VertexConsumer out, int light, int overlay, int color) {
        bend(legs, model, pose).renderToBuffer(stack, out, light, overlay, color);
        bend(arms, model, pose).renderToBuffer(stack, out, light, overlay, color);
    }

    /** @param worn whether a piece is shown */
    public void clothes(HumanoidModel<?> model, BodyPose pose, PoseStack stack, VertexConsumer out, int light, int overlay, Predicate<PlayerModelPart> worn) {
        sleeves.montrer(worn.test(PlayerModelPart.RIGHT_SLEEVE), worn.test(PlayerModelPart.LEFT_SLEEVE));
        bend(sleeves, model, pose).renderToBuffer(stack, out, light, overlay, -1);
        pants.montrer(worn.test(PlayerModelPart.RIGHT_PANTS_LEG), worn.test(PlayerModelPart.LEFT_PANTS_LEG));
        bend(pants, model, pose).renderToBuffer(stack, out, light, overlay, -1);
    }

    static BrasPlies bend(BrasPlies arms, HumanoidModel<?> model, BodyPose pose) {
        return arms.plier(model, pose.turn(Bone.FORE_R), pose.turn(Bone.FORE_L));
    }

    static JambesPliees bend(JambesPliees legs, HumanoidModel<?> model, BodyPose pose) {
        return legs.plier(model, pose.turn(Bone.SHIN_R), pose.turn(Bone.SHIN_L));
    }
}
