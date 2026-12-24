package net.ctd.ctdmod.mixin;

import java.util.List;
import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;

/** Gives access to those who get the messages about an entity. */
@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public interface TrackedEntityAccessor {
    @Accessor("seenBy")
    Set<ServerPlayerConnection> ctdmod$listeners();

    @Accessor("serverEntity")
    ServerEntity ctdmod$messages();

    /** Decides again whether a player knows the entity. */
    @Invoker("updatePlayer")
    void ctdmod$updatePlayer(ServerPlayer player);

    @Invoker("updatePlayers")
    void ctdmod$updatePlayers(List<ServerPlayer> players);
}
