package net.ctd.ctdmod.client.guide;

import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** The last page of the guide that was read, forgotten when the player leaves the world. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class GuideBookmark {
    @Nullable
    private static ResourceLocation page;

    private GuideBookmark() {
    }

    static Optional<ResourceLocation> page() {
        return Optional.ofNullable(page);
    }

    static void set(ResourceLocation newPage) {
        page = newPage;
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        page = null;
    }
}
