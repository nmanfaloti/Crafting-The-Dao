package net.ctd.ctdmod.minigame;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * A kind of mini-game, registered in {@link CTDRegistries#MINIGAME_TYPES} (see {@link MiniGameTypes}).
 * It says how the game's state travels to the client; the client opens the screen registered for it.
 *
 * @param <S> the state record of the game
 */
public final class MiniGameType<S> {
    private final StreamCodec<? super RegistryFriendlyByteBuf, S> stateCodec;

    public MiniGameType(StreamCodec<? super RegistryFriendlyByteBuf, S> stateCodec) {
        this.stateCodec = stateCodec;
    }

    public StreamCodec<? super RegistryFriendlyByteBuf, S> stateCodec() {
        return stateCodec;
    }

    /** Registry id of this type, e.g. {@code ctdmod:alchemy_refining}. */
    public ResourceLocation id() {
        return CTDRegistries.MINIGAME_TYPES.getKey(this);
    }

    @Override
    public String toString() {
        return "MiniGameType[" + id() + "]";
    }
}
