package net.ctd.ctdmod.network;

import java.util.UUID;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.minigame.MiniGame;
import net.ctd.ctdmod.minigame.MiniGameEndReason;
import net.ctd.ctdmod.minigame.MiniGameType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: the state of the player's mini-game, sent every tick while it runs, then once
 * more with {@code reason} set when it ends. The state is encoded with its type's codec, so this
 * one payload serves every mini-game.
 *
 * @param sessionId identifies the game, echoed back in {@link MiniGameInputPayload}
 * @param gameType  the kind of game ({@code null} only when ended)
 * @param state     the game's state record ({@code null} when ended)
 * @param reason    {@code null} while running, why it ended otherwise
 */
public record MiniGameStatePayload(int sessionId, @Nullable MiniGameType<?> gameType, @Nullable Object state,
        @Nullable MiniGameEndReason reason) implements CustomPacketPayload {

    public static final Type<MiniGameStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "minigame_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MiniGameStatePayload> STREAM_CODEC =
            StreamCodec.of(MiniGameStatePayload::encode, MiniGameStatePayload::decode);

    private static final StreamCodec<RegistryFriendlyByteBuf, MiniGameType<?>> TYPE_CODEC =
            ByteBufCodecs.registry(CTDRegistries.MINIGAME_TYPE_KEY);

    /** The state of the game as {@code viewer} sees it. */
    public static MiniGameStatePayload running(int sessionId, MiniGame<?> game, UUID viewer) {
        return new MiniGameStatePayload(sessionId, game.type(), game.stateFor(viewer), null);
    }

    public static MiniGameStatePayload ended(int sessionId, MiniGameEndReason reason) {
        return new MiniGameStatePayload(sessionId, null, null, reason);
    }

    public boolean isEnded() {
        return reason != null;
    }

    private static void encode(RegistryFriendlyByteBuf buf, MiniGameStatePayload payload) {
        buf.writeVarInt(payload.sessionId());
        buf.writeBoolean(payload.isEnded());
        if (payload.isEnded()) {
            MiniGameEndReason.STREAM_CODEC.encode(buf, payload.reason());
        } else {
            TYPE_CODEC.encode(buf, payload.gameType());
            encodeState(buf, payload.gameType(), payload.state());
        }
    }

    @SuppressWarnings("unchecked")
    private static <S> void encodeState(RegistryFriendlyByteBuf buf, MiniGameType<S> type, Object state) {
        type.stateCodec().encode(buf, (S) state);
    }

    private static MiniGameStatePayload decode(RegistryFriendlyByteBuf buf) {
        int sessionId = buf.readVarInt();
        if (buf.readBoolean()) {
            return ended(sessionId, MiniGameEndReason.STREAM_CODEC.decode(buf));
        }
        MiniGameType<?> type = TYPE_CODEC.decode(buf);
        return new MiniGameStatePayload(sessionId, type, type.stateCodec().decode(buf), null);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
