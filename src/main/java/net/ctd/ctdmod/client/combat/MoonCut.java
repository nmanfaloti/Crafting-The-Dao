package net.ctd.ctdmod.client.combat;

import net.ctd.ctdmod.CTDMod;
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

/** The instant the moon is cut, for those who are near: the world goes dark, and only the light of the cut is seen. As strong as the setting of the screen effects allows. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class MoonCut {
    private static final float SECONDS = 0.32f;
    private static final float DARK = 0.82f;
    /** The share of the time after which it starts to go. */
    private static final float GOES = 0.55f;

    /** In blocks. */
    private static final double NEAR = 12;

    private static long start = -1;

    private MoonCut() {
    }

    /** Someone cuts the moon: for those who are near. */
    public static void seen(LivingEntity body) {
        Player player = Minecraft.getInstance().player;
        if (player != null && player.distanceTo(body) <= NEAR) {
            start = Util.getMillis();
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
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), Math.round(255 * DARK * left) << 24 | 0x04060C);
    }
}
