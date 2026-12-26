package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Life as a bar with the armour over it, and hunger as notches, in place of the icons of the game: these would pile up as the player gains life. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class BodyBars {
    /** As wide as the ten hearts, and as far from the middle. */
    private static final int WIDTH = 81;
    private static final int FAR = 91;
    private static final int HEIGHT = 3;
    /** The bars are this much under the top of the icons they replace, their numbers being over them. */
    private static final int UNDER = 5;
    /** Room they take. */
    private static final int ROOM = 13;
    /** From the notches up to the middle of the toxicity, level with the number and the icon of the hunger. */
    private static final float TOXICITY_UP = 6.5f;
    private static final int VEIL_X = 14;
    private static final int VEIL_UP = 17;
    private static final int VEIL_HEIGHT = 28;
    private static final float VEIL = 0.8f;

    private BodyBars() {
    }

    /** What already hides these layers, such as the interface of a fight, comes before. */
    @SubscribeEvent
    static void onLayer(RenderGuiLayerEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (event.isCanceled() || player == null || minecraft.getCameraEntity() != player || minecraft.options.hideGui || !minecraft.gameMode.canHurtPlayer()
                || !ClientConfig.BODY_BARS.get()) {
            return;
        }
        ResourceLocation layer = event.getName();
        if (layer.equals(VanillaGuiLayers.PLAYER_HEALTH)) {
            event.setCanceled(true);
            life(event.getGuiGraphics(), minecraft.gui, player);
        } else if (layer.equals(VanillaGuiLayers.ARMOR_LEVEL)) {
            // Drawn with the life
            event.setCanceled(true);
        } else if (layer.equals(VanillaGuiLayers.FOOD_LEVEL) && !(player.getVehicle() instanceof LivingEntity)) {
            // On a mount the game shows its life there instead
            event.setCanceled(true);
            hunger(event.getGuiGraphics(), minecraft.gui, player);
        }
    }

    private static void life(GuiGraphics graphics, Gui gui, LocalPlayer player) {
        UiBlade.Place place = new UiBlade.Place(graphics.guiWidth() / 2 - FAR, graphics.guiHeight() - gui.leftHeight + UNDER, WIDTH, HEIGHT, false);
        veil(graphics, place.x(), place.y());
        LifeBar.draw(graphics, player, place, 1);
        BladeText.Numbers numbers = LifeBar.numbers(player);
        BladeText.above(graphics, place, numbers, 1);
        ArmorSign.draw(graphics, player, place, numbers);
        gui.leftHeight += ROOM;
    }

    private static void hunger(GuiGraphics graphics, Gui gui, LocalPlayer player) {
        float x = graphics.guiWidth() / 2 + FAR - WIDTH;
        float y = graphics.guiHeight() - gui.rightHeight + UNDER;
        veil(graphics, x, y);
        float free = HungerNotches.draw(graphics, player, x, y, WIDTH, HEIGHT);
        ToxicityHud.drawOverHunger(graphics, x, free, y - TOXICITY_UP);
        gui.rightHeight += ROOM;
    }

    /** Keeps them readable over anything. */
    private static void veil(GuiGraphics graphics, float x, float y) {
        UiSkin.voile(graphics, Math.round(x) - VEIL_X, Math.round(y) - VEIL_UP, WIDTH + 2 * VEIL_X, VEIL_HEIGHT, VEIL);
    }
}
