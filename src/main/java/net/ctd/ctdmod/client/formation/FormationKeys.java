package net.ctd.ctdmod.client.formation;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.QiGift;
import net.ctd.ctdmod.network.FormationMaskPayload;
import net.ctd.ctdmod.network.FormationQiPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** The keys that mask what the formations draw, all of them with Shift, and that feed one with Qi while held. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class FormationKeys {
    public static final KeyMapping MASK = new KeyMapping("key.ctdmod.formation_mask", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_J, "key.categories.ctdmod");

    public static final KeyMapping GIVE_QI = new KeyMapping(QiGift.KEY, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_K, "key.categories.ctdmod");

    /** Ticks before the next gift of Qi. */
    private static int giftDelay;

    private FormationKeys() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(MASK);
        event.register(GIVE_QI);
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        while (MASK.consumeClick() && Minecraft.getInstance().player != null) {
            PacketDistributor.sendToServer(new FormationMaskPayload(Screen.hasShiftDown()));
        }
        giftDelay = Math.max(0, giftDelay - 1);
        Player player = Minecraft.getInstance().player;
        if (giftDelay == 0 && player != null && GIVE_QI.isDown()
                && FormationCenter.lookedAtBy(player).isPresent()) {
            giftDelay = QiGift.INTERVAL_TICKS;
            PacketDistributor.sendToServer(new FormationQiPayload());
        }
    }
}
