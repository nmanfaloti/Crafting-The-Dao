package net.ctd.ctdmod.cultivation;

import java.util.Map;

import com.google.common.collect.MapMaker;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Gives the bodies of the players what their cultivation is worth, see {@link CultivationGains}. A step may change in many ways: it is
 * compared with the one the body has, and nothing more is done as long as it stays the same.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class BodyGains {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "cultivation");

    /** The step each body has the gains of. By identity: whoever comes back from death is equal to the one who died, but has another body. */
    private static final Map<ServerPlayer, Integer> GIVEN = new MapMaker().weakKeys().makeMap();

    private BodyGains() {
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive()) {
            update(player);
        }
    }

    /** Back from the End, the player is another one, whose life was cut down to that of a mortal. */
    @SubscribeEvent(priority = EventPriority.LOW)
    static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath() && event.getEntity() instanceof ServerPlayer player) {
            update(player);
            player.setHealth(event.getOriginal().getHealth());
        }
    }

    /** To call after a change that cannot wait for the next tick. */
    public static void update(ServerPlayer player) {
        int step = player.getData(CTDAttachments.CULTIVATION).level();
        Integer before = GIVEN.get(player);
        if (before != null && before == step) {
            return;
        }
        GIVEN.put(player, step);
        give(player, step);
        if (before != null && before < step) {
            GainsNews.tell(player, before, step);
        }
    }

    private static void give(ServerPlayer player, int step) {
        float life = player.getMaxHealth();
        for (CultivationGains.Gain gain : CultivationGains.of(player.registryAccess()).gains()) {
            AttributeInstance attribute = player.getAttribute(gain.attribute());
            if (attribute == null) {
                continue;
            }
            double amount = gain.at(step);
            if (amount == 0) {
                attribute.removeModifier(ID);
            } else {
                // saved with the player: their life is read right after, and must not be cut down to that of a mortal
                attribute.addOrReplacePermanentModifier(new AttributeModifier(ID, amount, gain.operation()));
            }
        }
        float more = player.getMaxHealth() - life;
        player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + Math.max(0, more)));
    }
}
