package net.ctd.ctdmod.client.combat.hud;

import java.util.Set;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Hides the bars of the game while those of the mod stand in their place. Asked at each frame: they always come back. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class VanillaBars {
    private static final Set<ResourceLocation> HIDDEN = Set.of(VanillaGuiLayers.PLAYER_HEALTH, VanillaGuiLayers.ARMOR_LEVEL, VanillaGuiLayers.FOOD_LEVEL,
            VanillaGuiLayers.AIR_LEVEL, VanillaGuiLayers.VEHICLE_HEALTH, VanillaGuiLayers.EXPERIENCE_LEVEL);
    /** Room the interface takes from the bottom of the screen: the game writes the name of the item in hand over it. */
    private static final int ROOM = 72;
    /** The game writes it lower for those it draws no heart for. */
    private static final int LOWER = 14;
    /** Room of the hotbar alone. */
    private static final int HOTBAR = 29;
    /** Height of the next row up to which nothing touches the bar of Qi. */
    private static final int USUAL = 55;

    /** Room the bars of the game took over the hotbar at the last frame. */
    private static int kept;

    private VanillaBars() {
    }

    /** Before what would draw something else in their place. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onLayer(RenderGuiLayerEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!CombatHud.isShown()) {
            return;
        }
        if (!ClientConfig.KEEP_VANILLA_BARS.get() && (HIDDEN.contains(event.getName()) || CombatHud.showsFight() && isPlaceOfPosture(minecraft, event.getName()))) {
            event.setCanceled(true);
        } else if (event.getName().equals(VanillaGuiLayers.SELECTED_ITEM_NAME)) {
            int hearts = minecraft.gameMode != null && minecraft.gameMode.canHurtPlayer() ? 0 : LOWER;
            minecraft.gui.leftHeight = ROOM + hearts + lift();
        }
    }

    private static boolean isPlaceOfPosture(Minecraft minecraft, ResourceLocation layer) {
        return layer.equals(VanillaGuiLayers.EXPERIENCE_BAR) || isJumpAtRest(minecraft, layer);
    }

    /** The jump of a mount is only shown while it gathers: the posture has its place the rest of the time. */
    private static boolean isJumpAtRest(Minecraft minecraft, ResourceLocation layer) {
        return layer.equals(VanillaGuiLayers.JUMP_METER) && (minecraft.player == null || minecraft.player.getJumpRidingScale() <= 0);
    }

    /** How much higher the interface goes when these bars are kept. */
    static int lift() {
        return ClientConfig.KEEP_VANILLA_BARS.get() ? kept : 0;
    }

    /** How much higher than usual the bars of the game go: with armour, for instance. */
    static int over() {
        var gui = Minecraft.getInstance().gui;
        return Math.max(0, Math.max(gui.leftHeight, gui.rightHeight) - USUAL);
    }

    /** Once they are all drawn, their height is known. */
    @SubscribeEvent
    static void onKept(RenderGuiLayerEvent.Post event) {
        if (event.getName().equals(VanillaGuiLayers.AIR_LEVEL)) {
            var gui = Minecraft.getInstance().gui;
            kept = Math.max(0, Math.max(gui.leftHeight, gui.rightHeight) - HOTBAR);
        }
    }
}
