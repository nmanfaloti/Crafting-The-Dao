package net.ctd.ctdmod.village.murim.talk;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** How the server and the players tell each other what is said. */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD)
final class TalkNetwork {
    private static final String VERSION = "1";

    private TalkNetwork() {
    }

    @SubscribeEvent
    static void onRegister(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToClient(SpeechPayload.TYPE, SpeechPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> net.ctd.ctdmod.client.village.ClientTalk.hear(payload)))
                .playToClient(TalkEndPayload.TYPE, TalkEndPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(net.ctd.ctdmod.client.village.ClientTalk::end))
                .playToClient(SalutePayload.TYPE, SalutePayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> net.ctd.ctdmod.client.village.Salutes.begin(payload.entity())))
                .playToServer(AnswerPayload.TYPE, AnswerPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        Talks.answer(player, payload.page(), payload.number());
                    }
                }));
    }
}
