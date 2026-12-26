package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodConstants;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Life and hunger as two bars in place of the hearts and the food, once the player has more life than a mortal: hearts would pile up. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class BodyBars {
    /** The life the game gives to everyone. */
    private static final float MORTAL = 20;
    /** As wide as the ten hearts, and as far from the middle. */
    private static final int WIDTH = 81;
    private static final int FAR = 91;
    private static final int HEIGHT = 9;
    /** Height the game gives to a row of icons. */
    private static final int ROW = 10;
    private static final UiBlade.Look FED = new UiBlade.Look(0xFFC48030, 0xFFFFD48C);
    private static final UiBlade.Look SICK = new UiBlade.Look(0xFF7D8432, 0xFFC9CF72);

    private static final UiBlade HUNGER = new UiBlade();

    private BodyBars() {
    }

    /** What already hides these layers, such as the interface of a fight, comes before. */
    @SubscribeEvent
    static void onLayer(RenderGuiLayerEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (event.isCanceled() || player == null || minecraft.getCameraEntity() != player || minecraft.options.hideGui || !minecraft.gameMode.canHurtPlayer()
                || !ClientConfig.BODY_BARS.get() || player.getMaxHealth() <= MORTAL) {
            return;
        }
        ResourceLocation layer = event.getName();
        if (layer.equals(VanillaGuiLayers.PLAYER_HEALTH)) {
            event.setCanceled(true);
            life(event.getGuiGraphics(), minecraft.gui, player);
        } else if (layer.equals(VanillaGuiLayers.FOOD_LEVEL) && !(player.getVehicle() instanceof LivingEntity)) {
            // On a mount the game shows its life there instead
            event.setCanceled(true);
            hunger(event.getGuiGraphics(), minecraft.gui, player);
        }
    }

    private static void life(GuiGraphics graphics, Gui gui, LocalPlayer player) {
        LifeBar.draw(graphics, player, new UiBlade.Place(graphics.guiWidth() / 2f - FAR, graphics.guiHeight() - gui.leftHeight, WIDTH, HEIGHT, false), 1);
        gui.leftHeight += ROW;
    }

    private static void hunger(GuiGraphics graphics, Gui gui, LocalPlayer player) {
        UiBlade.Place place = new UiBlade.Place(graphics.guiWidth() / 2f + FAR - WIDTH, graphics.guiHeight() - gui.rightHeight, WIDTH, HEIGHT, true);
        int food = player.getFoodData().getFoodLevel();
        HUNGER.draw(graphics, place, (float) food / FoodConstants.MAX_FOOD, player.hasEffect(MobEffects.HUNGER) ? SICK : FED, 1);
        BladeText.write(graphics, place, food + " / " + FoodConstants.MAX_FOOD, UiTheme.HIGHLIGHT, 1);
        gui.rightHeight += ROW;
    }
}
