package net.ctd.ctdmod.client.forge;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.forge.weapon.ForgeScene;
import net.ctd.ctdmod.client.forge.weapon.WeaponClient;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.minigame.MiniGameScreens;
import net.ctd.ctdmod.forge.Forge;
import net.ctd.ctdmod.forge.ForgeFxPayload;
import net.ctd.ctdmod.forge.ForgingGame;
import net.ctd.ctdmod.forge.ForgingRecipe;
import net.ctd.ctdmod.forge.SpiritAnvilEntity;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** What the client registers for the forge, and its effects. */
public final class ForgeClient {
    private static final float LOOK_MILLIS = 500;
    /** Degrees between the work and the middle of the screen. */
    private static final float LOOK_UNDER = 20;

    private static float look;
    private static long lookedAt;
    @Nullable
    private static Vec3 work;

    private ForgeClient() {
    }

    public static void register(IEventBus modEventBus) {
        WeaponClient.register(modEventBus);
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Forge.SPIRIT_ANVIL_ENTITY.get(), SpiritAnvilRenderer::new));
        modEventBus.addListener((FMLClientSetupEvent event) ->
                event.enqueueWork(() -> MiniGameScreens.register(Forge.FORGING, ForgingScreen::new)));
        NeoForge.EVENT_BUS.addListener(ForgeClient::onTooltip);
        NeoForge.EVENT_BUS.addListener(ForgeClient::onCamera);
        NeoForge.EVENT_BUS.addListener((RenderHandEvent event) -> event.setCanceled(event.isCanceled() || isForging()));
    }

    private static boolean isForging() {
        return Minecraft.getInstance().screen instanceof ForgingScreen;
    }

    /** The smith looks a little under the work, so that it stays visible above the board. */
    private static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        long now = Util.getMillis();
        float step = Math.min(1, (now - lookedAt) / LOOK_MILLIS);
        lookedAt = now;
        look = Mth.clamp(look + (isForging() ? step : -step), 0, 1);
        Vec3 eye = event.getCamera().getPosition();
        if (look == 0) {
            work = null;
            return;
        }
        Vec3 seen = ForgeScene.nearest(eye);
        if (seen != null) {
            work = work == null ? seen : work.lerp(seen, step);
        }
        if (work != null) {
            Vec3 way = work.subtract(eye);
            float ease = look * look * (3 - 2 * look);
            event.setYaw(Mth.rotLerp(ease, event.getYaw(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90));
            event.setPitch(Mth.lerp(ease, event.getPitch(), (float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG) + LOOK_UNDER));
        }
    }

    /** A weapon says what it is forged from. */
    private static void onTooltip(ItemTooltipEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(event.getItemStack().getItem() instanceof SpiritWeaponItem weapon) || minecraft.level == null) {
            return;
        }
        if (!Screen.hasShiftDown()) {
            event.getToolTip().add(Component.translatable("forge.ctdmod.weapon.recipe_hint").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        ForgingRecipe.all(minecraft.level).stream().filter(recipe -> recipe.weapon() == weapon).findFirst().ifPresent(recipe -> {
            event.getToolTip().add(Component.translatable("forge.ctdmod.weapon.recipe").withStyle(ChatFormatting.GRAY));
            recipe.materials().forEach(material -> event.getToolTip().add(Component.literal(" ").append(material.displayName(material.count())).withStyle(ChatFormatting.GOLD)));
        });
    }

    public static void onFx(ForgeFxPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        ForgeScene.onFx(payload);
        if (minecraft.level != null && minecraft.level.getBlockEntity(payload.pos()) instanceof SpiritAnvilEntity anvil
                && payload.stage() == ForgingGame.Stage.SHAPING && payload.event() != ForgingGame.Event.DONE) {
            anvil.onStruck(payload.danger());
        }
        WorldEffects.add(payload.event() == ForgingGame.Event.FUSE ? new ForgeExplosionFx(payload) : new StrikeFx(payload));
    }
}
