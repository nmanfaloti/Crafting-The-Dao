package net.ctd.ctdmod.skill;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.PlayerFlame;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.cultivation.flight.ArtifactFlight;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.CombatInputPayload;
import net.ctd.ctdmod.network.FlameAttackPayload;
import net.ctd.ctdmod.network.FlameChargePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** What a sealed player asks of their weapon or of their flame is refused before anything is paid. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class SealedInputs {
    /** How far a flame that is gathered is seen from, in blocks. */
    private static final double SEEN = 48;
    /** Those whose flame went out as they gathered it: letting go of the key does nothing. */
    private static final Set<UUID> PUT_OUT = new HashSet<>();

    private SealedInputs() {
    }

    public static void combat(CombatInputPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || allows(player, payload.input())) {
            CombatInputPayload.Handler.handle(payload, context);
        }
    }

    public static void flame(FlameAttackPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || allowsFlame(player, payload.held())) {
            FlameAttackPayload.Handler.handle(payload, context);
        }
    }

    public static boolean allows(ServerPlayer player, CombatInput input) {
        boolean special = switch (input) {
            case TECHNIQUE, SECRET, ART, TEMPER -> true;
            default -> false;
        };
        return !special || !ArtifactFlight.refusesFight(player) && !refuse(player);
    }

    /** @param held whether the key is pressed, or let go */
    public static boolean allowsFlame(ServerPlayer player, boolean held) {
        if (held) {
            if (ArtifactFlight.refusesFight(player) || refuse(player)) {
                return false;
            }
            PUT_OUT.remove(player.getUUID());
            return true;
        }
        return !PUT_OUT.remove(player.getUUID());
    }

    /** The flame they may be gathering goes out. */
    public static void putOut(ServerPlayer player) {
        PUT_OUT.add(player.getUUID());
        PlayerFlame.of(player).ifPresent(flame -> CTDNetworking.sendNear(player.serverLevel(), player.position(), SEEN,
                new FlameChargePayload(player.getId(), flame.key().location(), 0, 1)));
    }

    private static boolean refuse(ServerPlayer player) {
        if (!Seal.isSealed(player)) {
            return false;
        }
        player.displayClientMessage(Component.translatable("message.ctdmod.skill.sealed"), true);
        return true;
    }

    @SubscribeEvent
    static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        PUT_OUT.remove(event.getEntity().getUUID());
    }
}
