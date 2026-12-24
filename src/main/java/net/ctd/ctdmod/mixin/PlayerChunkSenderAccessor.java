package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.chunk.LevelChunk;

/** Sends a chunk again at once to a player who already has it. */
@Mixin(PlayerChunkSender.class)
public interface PlayerChunkSenderAccessor {
    @Invoker("sendChunk")
    static void ctdmod$sendChunk(ServerGamePacketListenerImpl connection, ServerLevel level, LevelChunk chunk) {
        throw new AssertionError();
    }
}
