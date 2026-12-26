package net.ctd.ctdmod.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.RiposteAction;
import net.ctd.ctdmod.combat.action.StillnessAction;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** The instant of a riposte, for the two it concerns: the world goes dark and a white line crosses it. As strong as the setting of the screen effects allows. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class MoonCut {
    private static final float SECONDS = 0.32f;
    private static final float DARK = 0.82f;
    /** Shares of the time: for the line to cross the view, and when it all starts to go. */
    private static final float CROSSED = 0.25f;
    private static final float GOES = 0.55f;
    private static final float SLANT = -24;

    private static long start = -1;

    private MoonCut() {
    }

    /** What the server tells: the one who waited does not know yet that they were struck. */
    public static void answer(Player player, int still, int attacker) {
        if (player.getId() != still && player.getId() != attacker) {
            return;
        }
        start = Util.getMillis();
        Fighter fighter = Fighter.of(player);
        if (player.getId() == still && fighter != null && fighter.action() instanceof StillnessAction waiting && player.level().getEntity(attacker) instanceof LivingEntity striker) {
            fighter.begin(new RiposteAction(waiting.stillness().riposte(), striker));
        }
    }

    @SubscribeEvent
    static void onGui(RenderGuiEvent.Pre event) {
        float time = start < 0 ? 1 : (Util.getMillis() - start) / 1000f / SECONDS;
        float strength = Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        if (time >= 1 || strength <= 0) {
            return;
        }
        float left = strength * (1 - (float) Mth.smoothstep(Mth.clamp((time - GOES) / (1 - GOES), 0, 1)));
        GuiGraphics graphics = event.getGuiGraphics();
        int wide = graphics.guiWidth();
        int high = graphics.guiHeight();
        graphics.fill(0, 0, wide, high, Math.round(255 * DARK * left) << 24 | 0x04060C);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(wide / 2f, high / 2f, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(SLANT));
        int reach = wide;
        int head = Math.round(Mth.lerp(Math.min(1, time / CROSSED), -reach, reach));
        // a hair, and a faint light on both sides of it
        pose.scale(1, 0.5f, 1);
        graphics.fill(-reach, -3, head, 4, Math.round(60 * left) << 24 | 0xDCE8FF);
        graphics.fill(-reach, -1, head, 1, Math.round(255 * left) << 24 | 0xFFFFFF);
        pose.popPose();
    }
}
