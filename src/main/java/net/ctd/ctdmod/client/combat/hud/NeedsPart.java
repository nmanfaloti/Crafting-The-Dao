package net.ctd.ctdmod.client.combat.hud;

import com.mojang.blaze3d.systems.RenderSystem;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** What the hidden bars of the game told: hunger, air under water, the life of a mount. */
final class NeedsPart implements HudPart {
    private static final ResourceLocation FOOD = ResourceLocation.withDefaultNamespace("hud/food_full");
    private static final ResourceLocation SICK_FOOD = ResourceLocation.withDefaultNamespace("hud/food_full_hunger");
    private static final ResourceLocation AIR = ResourceLocation.withDefaultNamespace("hud/air");
    private static final ResourceLocation MOUNT = ResourceLocation.withDefaultNamespace("hud/heart/vehicle_full");
    /** From where the player can no longer run. */
    private static final int HUNGRY = 6;
    private static final int BUBBLES = 10;
    private static final int ICON = 9;
    private static final int WIDTH = 24;

    @Override
    public void draw(Frame frame) {
        LocalPlayer player = frame.player();
        // Over the bar of Qi, or over the one of life where the techniques took that place
        int x = frame.middle() + (frame.narrow() ? -Frame.SIDE_FAR : Frame.SIDE_NEAR + ICON);
        if (player.canBeSeenAsEnemy()) {
            int food = player.getFoodData().getFoodLevel();
            x = draw(frame, player.hasEffect(MobEffects.HUNGER) ? SICK_FOOD : FOOD, food, x, food <= HUNGRY ? UiTheme.DANGER_TEXT : UiTheme.TEXT);
        }
        if (player.getAirSupply() < player.getMaxAirSupply()) {
            x = draw(frame, AIR, Mth.ceil((float) BUBBLES * Math.max(0, player.getAirSupply()) / player.getMaxAirSupply()), x, UiTheme.TEXT);
        }
        if (player.getVehicle() instanceof LivingEntity mount) {
            draw(frame, MOUNT, Mth.ceil(mount.getHealth()), x, UiTheme.TEXT);
        }
    }

    /** Whether there is more to tell than the hunger. */
    static boolean isCrowded(LocalPlayer player) {
        return player.getAirSupply() < player.getMaxAirSupply() || player.getVehicle() instanceof LivingEntity;
    }

    private static int draw(Frame frame, ResourceLocation icon, int left, int x, int color) {
        int y = frame.bottom() - Frame.LINE_TOP;
        RenderSystem.enableBlend();
        frame.graphics().setColor(1, 1, 1, frame.alpha());
        frame.graphics().blitSprite(icon, x, y, ICON, ICON);
        frame.graphics().setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        frame.write(UiSkin.texte(Component.literal(Integer.toString(left))), x + ICON + 2, y, color);
        return x + WIDTH;
    }
}
