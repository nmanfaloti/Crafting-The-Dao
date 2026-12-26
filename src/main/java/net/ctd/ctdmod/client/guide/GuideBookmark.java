package net.ctd.ctdmod.client.guide;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** The last page of the guide that was read and its folded chapters, forgotten when the player leaves the world. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class GuideBookmark {
    @Nullable
    private static ResourceLocation page;
    private static final Set<String> FOLDED = new HashSet<>();

    private GuideBookmark() {
    }

    static Optional<ResourceLocation> page() {
        return Optional.ofNullable(page);
    }

    static void set(ResourceLocation newPage) {
        page = newPage;
    }

    static boolean isFolded(GuideContents.Chapter chapter) {
        return FOLDED.contains(chapter.name());
    }

    static void setFolded(GuideContents.Chapter chapter, boolean folded) {
        if (folded) {
            FOLDED.add(chapter.name());
        } else {
            FOLDED.remove(chapter.name());
        }
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        page = null;
        FOLDED.clear();
    }
}
