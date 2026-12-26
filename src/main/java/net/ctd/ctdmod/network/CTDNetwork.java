package net.ctd.ctdmod.network;

import net.ctd.ctdmod.minigame.MiniGameManager;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers the mod's network messages.
 * <p>
 * Client handlers live in client-only classes and are only referenced inside lambda bodies, so a
 * dedicated server never loads them.
 */
public final class CTDNetwork {
    private static final String VERSION = "1";

    private CTDNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);

        registrar.playToServer(MiniGameInputPayload.TYPE, MiniGameInputPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        MiniGameManager.handleInput(player, payload.sessionId(), payload.input());
                    }
                }));

        registrar.playToClient(MiniGameStatePayload.TYPE, MiniGameStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> net.ctd.ctdmod.client.minigame.ClientMiniGames.onState(payload)));

        registrar.playToServer(StorageActionPayload.TYPE, StorageActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(FormationActionPayload.TYPE, FormationActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(FormationGuestPayload.TYPE, FormationGuestPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(GuestRightPayload.TYPE, GuestRightPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(DestinationActionPayload.TYPE, DestinationActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToClient(DestinationsPayload.TYPE, DestinationsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(RoomActionPayload.TYPE, RoomActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToClient(SecretRoomsPayload.TYPE, SecretRoomsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(SectRequestPayload.TYPE, SectRequestPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(SectActionPayload.TYPE, SectActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(SectEditPayload.TYPE, SectEditPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToClient(SectPayload.TYPE, SectPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> net.ctd.ctdmod.client.formation.sect.SectScreen.handle(payload)));

        registrar.playToServer(SectGuestsRequestPayload.TYPE, SectGuestsRequestPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(SectGuestEditPayload.TYPE, SectGuestEditPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToClient(SectGuestsPayload.TYPE, SectGuestsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> net.ctd.ctdmod.client.formation.sect.SectScreen.handle(payload)));

        registrar.playToClient(SectDetailPayload.TYPE, SectDetailPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> net.ctd.ctdmod.client.formation.sect.SectScreen.handle(payload)));

        registrar.playToClient(FormationStatusPayload.TYPE, FormationStatusPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(FormationMaskPayload.TYPE, FormationMaskPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(PhantomBlockPayload.TYPE, PhantomBlockPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToServer(FormationQiPayload.TYPE, FormationQiPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToClient(StorageContentsPayload.TYPE, StorageContentsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToClient(SwordStrikePayload.TYPE, SwordStrikePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToClient(FormationWarningPayload.TYPE, FormationWarningPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToClient(BoltPayload.TYPE, BoltPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> net.ctd.ctdmod.client.render.formation.BoltRenderer.handle(payload,
                                context.player().level())));

        registrar.playToClient(FusionScenePayload.TYPE, FusionScenePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> net.ctd.ctdmod.client.render.formation.fusion.FusionScenes.handle(payload,
                                context.player().level())));

        registrar.playToServer(FusionUsePayload.TYPE, FusionUsePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player())));

        registrar.playToClient(SightPayload.TYPE, SightPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> net.ctd.ctdmod.client.formation.SpiritualSight.handle(payload,
                                context.player().level())));

        registrar.playToClient(MistPayload.TYPE, MistPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> net.ctd.ctdmod.client.formation.MistSight.handle(payload, context.player().level())));
        registrar.playToClient(RiftPayload.TYPE, RiftPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> net.ctd.ctdmod.client.render.formation.rift.ClientRifts.handle(payload)));

        registrar.playToClient(RiftBlocksPayload.TYPE, RiftBlocksPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> net.ctd.ctdmod.client.render.formation.rift.ClientRifts.handle(payload)));

        registrar.playToClient(RiftEntityPayload.TYPE, RiftEntityPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> net.ctd.ctdmod.client.render.formation.rift.ClientRifts.handle(payload)));
    }
}
