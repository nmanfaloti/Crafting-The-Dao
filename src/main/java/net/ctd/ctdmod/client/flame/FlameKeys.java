package net.ctd.ctdmod.client.flame;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.network.FlameAttackPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** The keys of the flames: throwing the active one, and going to the {@link InnerWorld} to choose it. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class FlameKeys {
    private static final String CATEGORY = "key.categories.ctdmod";
    static final KeyMapping ATTACK = new KeyMapping("key.ctdmod.flame_attack", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_R, CATEGORY);
    static final KeyMapping INNER_WORLD = new KeyMapping("key.ctdmod.inner_world", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_G, CATEGORY);

    private static boolean held;

    private FlameKeys() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(ATTACK);
        event.register(INNER_WORLD);
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) {
            held = false;
            return;
        }
        boolean down = ATTACK.isDown() && !InnerWorld.isOpen();
        if (down != held) {
            held = down;
            PacketDistributor.sendToServer(new FlameAttackPayload(down));
        }
        while (INNER_WORLD.consumeClick()) {
            InnerWorld.toggle();
        }
    }
}
