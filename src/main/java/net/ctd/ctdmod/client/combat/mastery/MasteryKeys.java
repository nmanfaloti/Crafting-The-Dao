package net.ctd.ctdmod.client.combat.mastery;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** The key of the page of the styles. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class MasteryKeys {
    static final KeyMapping PAGE = new KeyMapping("key.ctdmod.mastery", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_N, "key.categories.ctdmod");

    private MasteryKeys() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(PAGE);
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new MasteryScreen(Minecraft.getInstance().player));
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (PAGE.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                open();
            }
        }
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        MasteryNews.forget();
    }
}
