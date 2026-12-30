package net.ctd.ctdmod.client.cultivation.flight;

import java.util.List;
import java.util.Locale;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.cultivation.flight.ArtifactFlight;
import net.ctd.ctdmod.cultivation.flight.FlyingArtifact;
import net.ctd.ctdmod.data.CultivationTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** What a flying artifact is worth for the one who reads: its speed depends on their realm. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class FlyingArtifactTooltip {
    private FlyingArtifactTooltip() {
    }

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        Player reader = event.getEntity();
        if (reader == null) {
            return;
        }
        FlyingArtifact.of(reader.registryAccess(), event.getItemStack()).ifPresent(artifact -> event.getToolTip().addAll(1, List.of(
                line("speed", String.format(Locale.ROOT, "%.1f", artifact.speed(event.getItemStack(), reader))),
                line("qi", artifact.qi()),
                line("realm", CultivationTier.getFromLevel(artifact.realm()).getName()),
                line("use", ""),
                line("key", Component.keybind(ArtifactFlight.KEY)))));
    }

    private static Component line(String text, Object what) {
        return Component.translatable("tooltip.ctdmod.flying_artifact." + text, what).withStyle(ChatFormatting.GRAY);
    }
}
