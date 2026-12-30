package net.ctd.ctdmod.cultivation.flight;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.cultivation.CultivationGains;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** From a high realm on, one flies without anything, as in creative: see {@link CultivationGains.Flight}. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class RealmFlight {
    /** One reason to fly, among those of the game and of other mods: taking it back leaves them alone. */
    private static final AttributeModifier FLIGHT = new AttributeModifier(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "realm_flight"), 1, AttributeModifier.Operation.ADD_VALUE);

    private RealmFlight() {
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive()) {
            update(player);
        }
    }

    public static void update(ServerPlayer player) {
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        boolean flies = above(player) >= 0 && !FlightBan.holds(player);
        if (flight == null || flight.hasModifier(FLIGHT.id()) == flies) {
            return;
        }
        if (flies) {
            flight.addTransientModifier(FLIGHT);
            return;
        }
        flight.removeModifier(FLIGHT);
        // whoever has no other reason to be in the air comes down
        if (player.getAbilities().flying && !player.mayFly()) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            SafeLanding.begin(player, true);
        }
    }

    /** Realms above the one that opens it, less than 0 before. */
    private static int above(Player player) {
        return CultivationTier.getTierIndexFromSublevel(player.getData(CTDAttachments.CULTIVATION).level()) - CultivationGains.of(player.registryAccess()).flight().realm();
    }

    /**
     * How fast one flies. The client moves its player, so both sides know it.
     *
     * @param usual what the game gives, already faster for someone who sprints
     */
    public static float speed(Player player, float usual) {
        if (!player.getAbilities().flying || player.isPassenger() || player.hasInfiniteMaterials() || player.isSpectator()) {
            return usual;
        }
        return usual * (1 + CultivationGains.of(player.registryAccess()).flight().eachRealm() * Math.max(0, above(player)));
    }
}
