package net.ctd.ctdmod.client.season.seal;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.ctd.ctdmod.season.seal.SealSettings;
import net.ctd.ctdmod.season.seal.SealState;
import net.ctd.ctdmod.season.seal.SeasonsSealItem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** The four beasts beside the hotbar while one holds the seal: the one it would call is framed, those that rest are covered. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SealOverlay {
    private static final int SLOT = 18;
    private static final int GAP = 2;
    /** From the middle of the screen: past the hotbar and the bar of the attack. */
    private static final int ASIDE = 120;
    private static final int BACK = 0x90101418;
    private static final int REST = 0xB0080A10;

    private SealOverlay() {
    }

    @SubscribeEvent
    static void onLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "seasons_seal"), SealOverlay::render);
    }

    @SubscribeEvent
    static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(CTDDivineBeasts.SEASONS_SEAL.get(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "beast"),
                (stack, level, holder, seed) -> SeasonsSealItem.state(stack).chosen() / 4f));
    }

    private static ItemStack held(LocalPlayer player) {
        return player.getMainHandItem().getItem() instanceof SeasonsSealItem ? player.getMainHandItem()
                : player.getOffhandItem().getItem() instanceof SeasonsSealItem ? player.getOffhandItem() : ItemStack.EMPTY;
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator() || held(player).isEmpty()) {
            return;
        }
        SealState state = SeasonsSealItem.state(held(player));
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        float used = player.isUsingItem() && player.getUseItem().getItem() instanceof SeasonsSealItem ? player.getTicksUsingItem() + partialTick : 0;
        float turning = Mth.clamp((used - SealSettings.TAP) / (SealSettings.TURNS - SealSettings.TAP), 0, 1);
        int top = graphics.guiHeight() - SLOT - 2;
        int left = Math.min(graphics.guiWidth() / 2 + ASIDE, graphics.guiWidth() - 4 * (SLOT + GAP));
        for (DivineKind kind : DivineKind.values()) {
            int x = left + kind.ordinal() * (SLOT + GAP);
            boolean isChosen = kind == state.kind();
            int color = 0xFF000000 | SealSettings.color(kind);
            graphics.fill(x, top, x + SLOT, top + SLOT, BACK);
            PoseStack pose = graphics.pose();
            pose.pushPose();
            pose.translate(x + 1, top + 1, 0);
            graphics.renderFakeItem(CTDDivineBeasts.essence(kind).stack(1), 0, 0);
            pose.popPose();
            pose.pushPose();
            pose.translate(0, 0, 200);                                      // over the item
            int covered = Mth.ceil(state.rest(kind, player.level().getGameTime() + partialTick) * SLOT);
            graphics.fill(x, top + SLOT - covered, x + SLOT, top + SLOT, REST);
            if (isChosen) {
                graphics.renderOutline(x - 1, top - 1, SLOT + 2, SLOT + 2, color);
                graphics.renderOutline(x - 2, top - 2, SLOT + 4, SLOT + 4, 0xC0000000);
                if (turning > 0) {                                          // the season comes
                    graphics.fill(x - 1, top - 5, x + 1 + SLOT, top - 3, BACK);
                    graphics.fill(x - 1, top - 5, x - 1 + Math.round((SLOT + 2) * turning), top - 3, color);
                }
            }
            pose.popPose();
        }
    }
}
