package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The same sleeve through the eyes of its owner. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class SleeveHand {
    /** The arm of the model, as the game draws it before the eyes: its shoulder, its elbow and its fist. In blocks. */
    private static final Vector3f SHOULDER = new Vector3f(-5 / 16f, 2 / 16f, 0);
    private static final float ELBOW = 4 / 16f;
    private static final float FIST = 9 / 16f;
    private static final float MIDDLE = -1 / 16f;
    private static final float SLIM_MIDDLE = -0.5f / 16;
    /** From the directions of a {@link SleeveShape} to those of the view. */
    private static final Matrix4f TO_VIEW = new Matrix4f(1, 0, 0, 0, 0, 0, -1, 0, 0, 1, 0, 0, 0, 0, 0, 1);
    /** The mouth is smaller there: more of the sky has to be in it. */
    private static final float ZOOM = 1.7f;

    private SleeveHand() {
    }

    /** Draws it, if it is open: it hides the arm. @param stack before the eyes */
    public static boolean drawOpen(Player player, PoseStack stack, MultiBufferSource buffers, int light, float partialTick) {
        SleeveOpening opening = SleeveOpening.of(player);
        if (opening == null || !opening.isSeen(partialTick)) {
            return false;
        }
        opening.draw(opening.beforeEyes(partialTick), new Matrix4f(stack.last().pose()).mul(TO_VIEW), buffers, light, ZOOM, partialTick);
        return true;
    }

    /** What is around the wrist while it is full. @param stack at the middle of the right fist, the arm along y */
    public static void drawCuff(Player player, PoseStack stack, MultiBufferSource buffers, int light, float partialTick) {
        if (player.hasData(CTDAttachments.SLEEVE_FULL)) {
            SleeveLayer.cuff(new Matrix4f(stack.last().pose()), buffers, light, new Vector3f(0, ELBOW - FIST, 0), new Vector3f(), player.tickCount + partialTick);
        }
    }

    /** A bare arm that does nothing. */
    @SubscribeEvent
    static void onArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        if (event.getArm() != HumanoidArm.RIGHT || !player.hasData(CTDAttachments.SLEEVE_FULL)) {
            return;
        }
        float middle = player.getSkin().model() == PlayerSkin.Model.SLIM ? SLIM_MIDDLE : MIDDLE;
        Vector3f elbow = new Vector3f(SHOULDER).add(middle, ELBOW, 0);
        Vector3f fist = new Vector3f(SHOULDER).add(middle, FIST, 0);
        SleeveLayer.cuff(new Matrix4f(event.getPoseStack().last().pose()), event.getMultiBufferSource(), event.getPackedLight(), elbow, fist,
                player.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
    }
}
